"""Closed-loop staging API load probe; standard library only, no redirects or response logging."""
import argparse
import collections
import concurrent.futures
import json
import math
import os
from pathlib import Path
import re
import threading
import time
import urllib.error
import urllib.parse
import urllib.request


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


def validate_target(value, allow_remote=False, allowed_host=None):
    target = urllib.parse.urlsplit(value)
    if target.scheme not in ("http", "https") or not target.hostname or target.username or target.password:
        raise ValueError("Use an HTTP(S) staging origin without credentials")
    if target.path not in ("", "/") or target.query or target.fragment:
        raise ValueError("Base URL must be an origin, without path, query or fragment")
    local = target.hostname in ("localhost", "127.0.0.1", "::1")
    if not local and not (allow_remote and target.scheme == "https" and target.hostname == allowed_host):
        raise ValueError("Remote targets require HTTPS and an explicitly allowed staging hostname")
    return value.rstrip("/")


def validate_scenario(scenario):
    routes = scenario.get("routes", [])
    if not routes or len(routes) > 30:
        raise ValueError("Define 1–30 routes")
    names = set()
    for route in routes:
        name = route.get("name", "")
        if not re.fullmatch(r"[a-z0-9_-]{1,64}", name) or name in names:
            raise ValueError("Route names must be unique safe labels, not URLs or personal data")
        names.add(name)
        path = route.get("path", "")
        if not path.startswith("/api/") or path.startswith("//") or "#" in path:
            raise ValueError("Scenario paths must stay within /api/")
        if route.get("method", "GET") not in ("GET", "POST", "PUT", "DELETE"):
            raise ValueError("Unsupported scenario method")
        if route.get("measurement", "normal") not in ("normal", "external"):
            raise ValueError("Measurement must be normal or external")
        if type(route.get("weight", 1)) is not int or not 1 <= route.get("weight", 1) <= 20:
            raise ValueError("Each route weight must be 1–20")
        if route.get("expected_status", [200]) not in ([200], [201], [200, 201], [204]):
            raise ValueError("Only successful response statuses can be expected")
        placeholders = set(re.findall(r"\{([^{}]+)\}", json.dumps(route.get("body", {})) + path))
        if not placeholders.issubset({"room_id", "product_id"}):
            raise ValueError("Only numeric fixture room_id/product_id placeholders are supported")
    return routes


def expand(value, context):
    if isinstance(value, dict):
        return {key: expand(item, context) for key, item in value.items()}
    if isinstance(value, list):
        return [expand(item, context) for item in value]
    if not isinstance(value, str):
        return value
    for name in re.findall(r"\{([^{}]+)\}", value):
        if type(context.get(name)) is not int or context[name] <= 0:
            raise ValueError("Fixture IDs must be positive integers")
    if re.fullmatch(r"\{(?:room_id|product_id)\}", value):
        return context[value[1:-1]]
    return value.format_map(context)


def percentile(values, fraction):
    if not values:
        return None
    ordered = sorted(values)
    return ordered[max(0, math.ceil(len(ordered) * fraction) - 1)]


def summarize(samples, users, duration, scenario):
    routes = {}
    for name, group, status, elapsed, failed in samples:
        bucket = routes.setdefault(name, {"measurement": group, "latencies": [], "errors": 0, "statuses": collections.Counter()})
        bucket["latencies"].append(elapsed)
        bucket["errors"] += failed
        bucket["statuses"][str(status)] += 1
    result = {}
    for name, bucket in routes.items():
        count = len(bucket["latencies"])
        result[name] = {"measurement": bucket["measurement"], "requests": count,
                        "errors": bucket["errors"], "error_rate": bucket["errors"] / count,
                        "p95_ms": percentile(bucket["latencies"], .95),
                        "p99_ms": percentile(bucket["latencies"], .99), "statuses": dict(bucket["statuses"])}
    normal = [sample for sample in samples if sample[1] == "normal"]
    p95 = percentile([sample[3] for sample in normal], .95)
    error_rate = sum(sample[4] for sample in normal) / len(normal) if normal else None
    covered = set(result) == {route["name"] for route in scenario["routes"]}
    measured_pass = bool(normal and covered and p95 <= 2000 and error_rate < .01
                         and all(item["p95_ms"] <= 2000 and item["error_rate"] < .01
                                 for item in result.values() if item["measurement"] == "normal"))
    return {"users": users, "duration_seconds": duration, "requests": len(samples), "routes": result,
            "normal_p95_ms": p95, "normal_error_rate": error_rate, "all_routes_sampled": covered,
            "measured_api_thresholds_pass": measured_pass,
            "required_load_shape_met": users == 100 and duration >= 900,
            "production_acceptance": "NOT_CERTIFIED: verify fixture size, hardware, identity mix, browser flows and operations separately",
            "model": "closed loop, one request per virtual user at a time; urllib opens a connection per request"}


def run_probe(base, scenario, users, duration, contexts, timeout=10, think_time=1, progress=None):
    routes = validate_scenario(scenario)
    if not 1 <= users <= 100 or not 0 < duration <= 900:
        raise ValueError("Probe supports 1–100 users and at most 900 seconds")
    if len(contexts) != users:
        raise ValueError("Provide one synthetic staging context per user")
    if any(route.get("authenticated") for route in routes):
        tokens = [context.get("token") for context in contexts]
        if any(not isinstance(token, dict) or not isinstance(token.get('cookies'), str) or not token['cookies']
               or not isinstance(token.get('csrf'), str) or not token['csrf'] for token in tokens):
            raise ValueError("Authenticated load requires a cookie/CSRF context for each virtual user")
        session_ids = []
        for token in tokens:
            if any(char in token['cookies'] + token['csrf'] for char in '\r\n'):
                raise ValueError("Invalid cookie/CSRF context")
            match = re.search(r'(?:^|;\s*)CAMPUS_SESSION=([A-Za-z0-9_-]{43})(?:;|$)', token['cookies'])
            if not match:
                raise ValueError("Missing staging session cookie")
            session_ids.append(match.group(1))
        if len(set(session_ids)) != users:
            raise ValueError("Authenticated load requires distinct staging sessions")
    for route in routes:
        for context in contexts:
            expand(route["path"], context)
            expand(route.get("body", {}), context)
    weighted = [route for route in routes for _ in range(route.get("weight", 1))]
    clock = {}
    counters = {"requests": 0, "errors": 0}
    counter_lock = threading.Lock()
    stop = threading.Event()
    def begin_measurement():
        clock["start"] = time.monotonic()
        clock["end"] = clock["start"] + duration
    barrier = threading.Barrier(users + 1, action=begin_measurement)

    def worker(index):
        opener = urllib.request.build_opener(urllib.request.ProxyHandler({}), NoRedirect())
        context = contexts[index]
        results = []
        barrier.wait(timeout=15)
        cursor = index
        while not stop.is_set() and time.monotonic() < clock["end"]:
            route = weighted[cursor % len(weighted)]
            cursor += 1
            body = json.dumps(expand(route["body"], context)).encode() if "body" in route else None
            headers = {"Content-Type": "application/json"} if body else {}
            if route.get("authenticated"):
                headers["Cookie"] = context["token"]["cookies"]
                if route.get("method", "GET") not in ("GET", "HEAD", "OPTIONS"):
                    headers["X-XSRF-TOKEN"] = context["token"]["csrf"]
            request = urllib.request.Request(base + expand(route["path"], context), data=body,
                                             headers=headers, method=route.get("method", "GET"))
            started = time.monotonic()
            status, failed = 0, True
            try:
                with opener.open(request, timeout=timeout) as response:
                    status = response.status
                    received = 0
                    while chunk := response.read(65536):
                        received += len(chunk)
                        if received > 10 * 1024 * 1024:
                            raise ValueError("Oversized response")
                    failed = status not in route.get("expected_status", [200])
            except urllib.error.HTTPError as error:
                status = error.code
                error.close()
            except (OSError, urllib.error.URLError, TimeoutError, ValueError):
                pass
            elapsed = (time.monotonic() - started) * 1000
            results.append((route["name"], route.get("measurement", "normal"), status, elapsed, failed))
            with counter_lock:
                counters["requests"] += 1
                counters["errors"] += failed
            time.sleep(min(max(0, clock["end"] - time.monotonic()), think_time))
        return results

    with concurrent.futures.ThreadPoolExecutor(max_workers=users) as pool:
        futures = [pool.submit(worker, index) for index in range(users)]
        try:
            barrier.wait(timeout=15)
            if progress is not None:
                while time.monotonic() < clock["end"]:
                    time.sleep(min(30, max(0, clock["end"] - time.monotonic())))
                    with counter_lock:
                        snapshot = dict(counters)
                    progress(time.monotonic() - clock["start"], snapshot)
            samples = [sample for future in futures for sample in future.result()]
        finally:
            stop.set()
    report = summarize(samples, users, duration, scenario)
    report["actual_elapsed_seconds"] = time.monotonic() - clock["start"]
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", required=True)
    parser.add_argument("--scenario", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--users", type=int, default=100)
    parser.add_argument("--duration", type=float, default=900)
    parser.add_argument("--allow-remote-staging", action="store_true")
    parser.add_argument("--allowed-staging-host")
    parser.add_argument("--acknowledge-staging", action="store_true", required=True)
    args = parser.parse_args()
    try:
        base = validate_target(args.base_url, args.allow_remote_staging, args.allowed_staging_host)
        scenario = json.loads(args.scenario.read_text(encoding="utf-8"))
        contexts = json.loads(os.environ.get("NFR_USER_CONTEXTS", "[]"))
        if not contexts and not any(route.get("authenticated") for route in scenario["routes"]):
            contexts = [{} for _ in range(args.users)]
        report = run_probe(base, scenario, args.users, args.duration, contexts)
        args.output.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
        print("Load report written; no URLs, tokens, request bodies or response bodies are recorded.")
        return 0 if report["measured_api_thresholds_pass"] else 1
    except (ValueError, KeyError, TypeError):
        print("Invalid staging target, scenario or synthetic user contexts; no sensitive values are printed.")
        return 2


if __name__ == "__main__":
    raise SystemExit(main())
