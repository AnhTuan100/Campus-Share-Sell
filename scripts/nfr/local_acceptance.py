"""Disposable localhost workload and restore drill; never connects to Supabase or a remote target."""
import argparse
import concurrent.futures
import hashlib
import json
import os
from pathlib import Path
import secrets
import shutil
import subprocess
import time
import urllib.error
import urllib.request
import http.cookiejar

from load_test import NoRedirect, run_probe

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "backend/target/nfr-local-acceptance"
COMPOSE = ROOT / "deploy/compose.integration.yml"
DATABASE = "campus_share_ci"
RESTORE = "campus_share_restore_ci"
TABLES = ("nguoi_dung", "danh_muc", "san_pham", "phong_chat", "tin_nhan", "giao_dich", "auth_session")


def command(args, env, text=None, capture=False):
    result = subprocess.run(args, env=env, input=text, text=True, capture_output=True, timeout=120)
    if result.returncode:
        raise RuntimeError("Local acceptance command failed: " + args[0])
    return (result.stdout or result.stderr).strip() if capture else None


def api(port, path, body=None, token=None, client=None):
    data = json.dumps(body).encode() if body is not None else None
    headers = {"Content-Type": "application/json"} if data else {}
    if token:
        headers["Cookie"] = token["cookies"]
        if data: headers["X-XSRF-TOKEN"] = token["csrf"]
    request = urllib.request.Request(f"http://127.0.0.1:{port}" + path, data=data, headers=headers)
    opener = client or urllib.request.build_opener(urllib.request.ProxyHandler({}), NoRedirect())
    if data and not token:
        csrf = api(port, "/api/auth/csrf", client=opener)["token"]
        request.add_header("Cookie", "XSRF-TOKEN=" + csrf)
        request.add_header("X-XSRF-TOKEN", csrf)
    with opener.open(request, timeout=15) as response:
        return json.load(response)


def wait_ready(process, port):
    until = time.monotonic() + 90
    while time.monotonic() < until:
        if process.poll() is not None:
            raise RuntimeError("Local application exited; inspect its ignored diagnostic log")
        try:
            if api(port, "/api/health/ready").get("status") == "UP":
                return
        except (OSError, urllib.error.URLError):
            pass
        time.sleep(1)
    raise RuntimeError("Local application readiness timeout")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--duration", type=int, default=900)
    parser.add_argument("--browser-only", action="store_true")
    parser.add_argument("--acknowledge-disposable-local", action="store_true", required=True)
    args = parser.parse_args()
    if not 1 <= args.duration <= 900:
        raise ValueError("Duration must be 1–900 seconds")
    OUT.mkdir(parents=True, exist_ok=True)
    env = dict(os.environ)
    password = secrets.token_hex(24)
    env.update(POSTGRES_TEST_PASSWORD=password, SPRING_DATASOURCE_PASSWORD=password,
               JWT_SECRET=secrets.token_hex(32), SPRING_APPLICATION_JSON="", SPRING_CONFIG_IMPORT="",
               CLOUDINARY_CLOUD_NAME="", CLOUDINARY_API_KEY="", CLOUDINARY_API_SECRET="",
               CORS_ALLOWED_ORIGINS="http://127.0.0.1:14200")
    compose = ["docker", "compose", "-f", str(COMPOSE)]
    command(["docker", "info", "--format", "{{.ServerVersion}}"], env)
    command(["docker", "image", "inspect", "postgres:16"], env)
    existing = command(["docker", "ps", "--all", "--filter", "label=com.docker.compose.project=campus-share-integration",
                        "--format", "{{.ID}}"], env, capture=True)
    if existing:
        raise RuntimeError("Another disposable integration container exists; refusing to reuse or remove it")
    jar = ROOT / "backend/target/backend-0.0.1-SNAPSHOT.jar"
    snapshot = OUT / "backend.jar"
    shutil.copyfile(jar, snapshot)
    processes, logs = [], []
    started = False
    try:
        started = True
        command(compose + ["up", "--detach", "--wait", "--pull", "never"], env)
        container = command(compose + ["ps", "--quiet", "database"], env, capture=True)
        def sql(query, database=DATABASE):
            return command(["docker", "exec", "-i", container, "psql", "-X", "-qAt", "-v", "ON_ERROR_STOP=1",
                            "-U", DATABASE, "-d", database], env, text=query, capture=True)
        def start_application(port, database, ddl):
            log = (OUT / f"backend-{port}.log").open("w", encoding="utf-8")
            logs.append(log)
            process = subprocess.Popen(["java", "-Duser.timezone=Asia/Ho_Chi_Minh", "-jar", str(snapshot),
                    "--spring.profiles.active=default", "--spring.config.import=",
                    f"--spring.datasource.url=jdbc:postgresql://127.0.0.1:5432/{database}",
                    "--spring.datasource.username=" + DATABASE, "--spring.jpa.hibernate.ddl-auto=" + ddl,
                    # Fixture provisioning creates 101 identities through one loopback peer.
                    # Keep throttling active with a recorded synthetic-only provisioning budget.
                    "--app.auth.rate-limit.login-requests=1000", "--app.auth.rate-limit.register-requests=1000",
                    "--server.address=127.0.0.1", f"--server.port={port}"],
                    cwd=ROOT / "backend", env=env, stdout=log, stderr=subprocess.STDOUT,
                    creationflags=subprocess.CREATE_NO_WINDOW if os.name == "nt" else 0)
            processes.append(process)
            wait_ready(process, port)
        start_application(18080, DATABASE, "create-drop")
        def account(index):
            jar = http.cookiejar.CookieJar()
            client = urllib.request.build_opener(urllib.request.ProxyHandler({}), NoRedirect(), urllib.request.HTTPCookieProcessor(jar))
            name = f"nfr_user_{index}"
            body = {"taiKhoan": name, "matKhau": "Synthetic-local-only-password-789", "tenNguoiDung": "Synthetic user",
                    "sdt": "0900000000", "email": f"nfr{index}@example.invalid"}
            api(18080, "/api/auth/register", body, client=client)
            result = api(18080, "/api/auth/login", {key: body[key] for key in ("taiKhoan", "matKhau")}, client=client)
            values = {cookie.name: cookie.value for cookie in jar}
            result["token"] = {"cookies": "; ".join(name + "=" + values[name] for name in ("CAMPUS_SESSION", "XSRF-TOKEN")),
                               "csrf": values["XSRF-TOKEN"]}
            return result
        seller = account(0)
        sql("INSERT INTO danh_muc (ten_danh_muc) VALUES ('Synthetic load category');")
        sql("INSERT INTO san_pham (tieu_de,mo_ta,gia,loai,trang_thai,nguoi_dung_id,danh_muc_id,hinh_anh) "
            "SELECT 'Synthetic product ' || n, 'Synthetic fixture description', 100000, 'SALE', 'AVAILABLE', "
            + str(int(seller["id"])) + ", (SELECT min(id) FROM danh_muc), 'https://example.invalid/image.png' "
            "FROM generate_series(1,10000) AS n;")
        products = [int(line) for line in sql("SELECT id FROM san_pham ORDER BY id LIMIT 100;").splitlines()]
        with concurrent.futures.ThreadPoolExecutor(max_workers=4) as pool:
            buyers = list(pool.map(account, range(1, 101)))
        contexts = []
        for buyer, product in zip(buyers, products):
            room = api(18080, "/api/phong-chat", {"sanPhamId": product}, buyer["token"])
            contexts.append({"token": buyer["token"], "room_id": int(room["id"]), "product_id": product})
        sql((ROOT / "backend/db/2026-12-04-phong-chat-unique.sql").read_text(encoding="utf-8"))
        sql((ROOT / "backend/db/2026-12-06-chat-history-index.sql").read_text(encoding="utf-8"))
        sql("INSERT INTO tin_nhan (phong_chat_id,nguoi_gui_id,loai_tin_nhan,noi_dung,thoi_gian_gui) "
            "SELECT p.id,p.nguoi_mua_id,'TEXT','Synthetic historical message',"
            "CURRENT_TIMESTAMP - (1000 - n) * interval '1 second' "
            "FROM phong_chat p CROSS JOIN generate_series(1,1000) AS n;")
        initial_counts = {table: int(sql(f"SELECT count(*) FROM {table};")) for table in TABLES}
        sql("ANALYZE tin_nhan;")
        chat_plan = sql("EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON) SELECT * FROM tin_nhan WHERE phong_chat_id = "
                        + str(contexts[0]["room_id"]) + " ORDER BY id DESC LIMIT 51;")
        (OUT / "chat-query-plan.json").write_text(chat_plan + "\n", encoding="utf-8")
        print("Synthetic fixtures ready:", initial_counts, flush=True)
        if args.browser_only:
            env["NFR_E2E_ALLOW_LOCAL"] = "true"
            log = (OUT / "frontend-browser-proxy.log").open("w", encoding="utf-8")
            logs.append(log)
            frontend = subprocess.Popen(["node", "e2e/server.mjs"], cwd=ROOT / "frontend", env=env,
                    stdout=log, stderr=subprocess.STDOUT,
                    creationflags=subprocess.CREATE_NO_WINDOW if os.name == "nt" else 0)
            processes.append(frontend)
            wait_ready(frontend, 14200)
            result = subprocess.run(["node", "node_modules/@playwright/test/cli.js", "test", "--config", "playwright.config.ts"],
                    cwd=ROOT / "frontend", env=env, capture_output=True, text=True,
                    encoding="utf-8", errors="replace", timeout=300)
            (OUT / "browser-run.log").write_text(result.stdout + result.stderr, encoding="utf-8")
            print("Browser test exit code:", result.returncode, flush=True)
            if result.returncode:
                raise RuntimeError("Browser checks failed; inspect the ignored browser-run.log")
            return 0
        scenario = json.loads((ROOT / "scripts/nfr/scenario.example.json").read_text(encoding="utf-8"))
        def progress(elapsed, counters):
            print(f"Load progress: {elapsed:.0f}s; requests={counters['requests']}; errors={counters['errors']}", flush=True)
        report = run_probe("http://127.0.0.1:18080", scenario, 100, args.duration, contexts, progress=progress)
        report["fixture_counts_before_load"] = initial_counts
        report["artifact_sha256"] = hashlib.sha256(snapshot.read_bytes()).hexdigest()
        report["runtime"] = command(["java", "-version"], env, capture=True)
        report["environment"] = "Disposable loopback PostgreSQL and Java backend; no HTTPS proxy/browser/cloud services"
        report["docker_resources"] = command(["docker", "info", "--format", "CPUs={{.NCPU}} MemoryBytes={{.MemTotal}}"], env, capture=True)
        (OUT / "load-report.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
        print("Load thresholds pass:", report["measured_api_thresholds_pass"], flush=True)

        def fingerprints(database):
            return {table: sql(f"SELECT count(*), md5(COALESCE(string_agg(row_to_json(t)::text, '' ORDER BY "
                               f"{'token_hash' if table == 'auth_session' else 'id'}), '')) "
                               f"FROM {table} t;", database) for table in TABLES}
        source = fingerprints(DATABASE)
        command(["docker", "exec", container, "pg_dump", "-U", DATABASE, "-d", DATABASE,
                 "--format=custom", "--file=/tmp/nfr-backup.dump"], env)
        restore_started = time.monotonic()
        command(["docker", "exec", container, "createdb", "-U", DATABASE, RESTORE], env)
        command(["docker", "exec", container, "pg_restore", "-U", DATABASE, "-d", RESTORE,
                 "--exit-on-error", "/tmp/nfr-backup.dump"], env)
        restored = fingerprints(RESTORE)
        if restored != source:
            raise RuntimeError("Restored row counts/checksums differ")
        sql("DELETE FROM auth_session;", RESTORE)
        start_application(18081, RESTORE, "validate")
        private_path = "/api/san-pham/my-posts/page?page=0&size=12"
        try:
            api(18081, private_path, token=contexts[0]["token"])
        except urllib.error.HTTPError as error:
            if error.code != 401:
                raise
        else:
            raise RuntimeError("A restored session was accepted")
        client = urllib.request.build_opener(urllib.request.ProxyHandler({}), NoRedirect(),
                                             urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
        api(18081, "/api/auth/login", {"taiKhoan": "nfr_user_1",
            "matKhau": "Synthetic-local-only-password-789"}, client=client)
        if api(18081, private_path, client=client).get("page") != 0:
            raise RuntimeError("Restored application authorization/API check failed")
        recovery = {"restore_and_api_check_seconds": time.monotonic() - restore_started,
                    "fingerprints_match": True, "restored_sessions_revoked": True, "tables": list(TABLES),
                    "scope": "Synthetic local data only; scheduled backups, cloud failover and production RPO/RTO remain unverified"}
        (OUT / "restore-report.json").write_text(json.dumps(recovery, indent=2) + "\n", encoding="utf-8")
        print("Local restore/API drill seconds:", round(recovery["restore_and_api_check_seconds"], 2), flush=True)
        return 0 if report["measured_api_thresholds_pass"] else 1
    finally:
        for process in reversed(processes):
            if process.poll() is None:
                process.terminate()
                try:
                    process.wait(timeout=20)
                except subprocess.TimeoutExpired:
                    process.kill(); process.wait(timeout=10)
        for log in logs:
            log.close()
        if started:
            command(compose + ["down"], env)


if __name__ == "__main__":
    raise SystemExit(main())
