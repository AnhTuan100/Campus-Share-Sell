"""Audit the packaged backend's exact runtime libraries through OSV; uploads coordinates only."""
import argparse
import concurrent.futures
import hashlib
import json
import time
from pathlib import Path
import urllib.error
import urllib.request
import zipfile


def download(url):
    for attempt in range(4):
        try:
            with urllib.request.urlopen(url, timeout=45) as response:
                return response.read()
        except urllib.error.HTTPError as error:
            if error.code not in (429, 502, 503, 504) or attempt == 3:
                raise
            retry_after = error.headers.get("Retry-After") if error.headers else None
            delay = min(15, int(retry_after)) if retry_after and retry_after.isdecimal() else 2 ** attempt
            time.sleep(delay)


def audit(jar_path, repository):
    with zipfile.ZipFile(jar_path) as app:
        libraries = {Path(name).name: app.read(name) for name in app.namelist()
                     if name.startswith("BOOT-INF/lib/") and name.endswith(".jar")}
    if not libraries:
        raise ValueError("No packaged runtime libraries found; cannot certify an empty audit scope")
    candidates = {}
    for path in repository.rglob("*.jar"):
        if path.name in libraries:
            candidates.setdefault(path.name, []).append(path)
    dependencies, unresolved = [], []
    for name, data in libraries.items():
        digest = hashlib.sha256(data).digest()
        matches = set()
        for path in candidates.get(name, []):
            if hashlib.sha256(path.read_bytes()).digest() == digest:
                parts = path.relative_to(repository).parts
                if len(parts) >= 4:
                    matches.add((".".join(parts[:-3]), parts[-3], parts[-2]))
        if not matches and name.startswith("spring-boot-jarmode-tools-"):
            version = name.removeprefix("spring-boot-jarmode-tools-").removesuffix(".jar")
            url = f"https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-jarmode-tools/{version}/{name}"
            if hashlib.sha256(download(url)).digest() == digest:
                matches.add(("org.springframework.boot", "spring-boot-jarmode-tools", version))
        if len(matches) == 1:
            group, artifact, version = matches.pop()
            dependencies.append({"groupId": group, "artifactId": artifact, "version": version})
        else:
            unresolved.append(name)
    queries = [{"package": {"ecosystem": "Maven", "name": item["groupId"] + ":" + item["artifactId"]},
                "version": item["version"]} for item in dependencies]
    request = urllib.request.Request("https://api.osv.dev/v1/querybatch",
                                    data=json.dumps({"queries": queries}).encode(),
                                    headers={"Content-Type": "application/json"}, method="POST")
    with urllib.request.urlopen(request, timeout=45) as response:
        results = json.load(response)
    if len(results.get("results", [])) != len(dependencies):
        raise ValueError("Incomplete OSV batch response")
    identifiers = sorted({v["id"] for result in results["results"] for v in result.get("vulns", [])})
    def advisory(identifier):
        if not identifier or not all(char.isalnum() or char == "-" for char in identifier):
            raise ValueError("Invalid advisory ID")
        return identifier, json.loads(download("https://api.osv.dev/v1/vulns/" + identifier))
    with concurrent.futures.ThreadPoolExecutor(max_workers=5) as pool:
        details = dict(pool.map(advisory, identifiers))
    counts = {}
    unknown = []
    for identifier, detail in details.items():
        severity = detail.get("database_specific", {}).get("severity", "UNKNOWN").upper()
        counts[severity] = counts.get(severity, 0) + 1
        if severity not in ("LOW", "MODERATE", "HIGH", "CRITICAL"):
            unknown.append(identifier)
    return {"scope": "Packaged runtime JARs only, SHA-256 matched to authoritative Maven artifacts",
            "jar_sha256": hashlib.sha256(jar_path.read_bytes()).hexdigest(),
            "libraries": len(libraries), "dependencies": dependencies, "unresolved": unresolved,
            "advisory_counts": counts, "unknown_severity": unknown,
            "response": results, "advisories": details,
            "high_critical_gate_pass": not unresolved and not unknown
            and counts.get("HIGH", 0) == 0 and counts.get("CRITICAL", 0) == 0}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jar", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--maven-repository", type=Path, default=Path.home() / ".m2/repository")
    parser.add_argument("--allow-network", action="store_true", required=True)
    args = parser.parse_args()
    report = audit(args.jar, args.maven_repository)
    args.output.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(f"Runtime coverage: {len(report['dependencies'])}/{report['libraries']}; advisories: {report['advisory_counts']}")
    return 0 if report["high_critical_gate_pass"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
