"""Exercise only the isolated CI database and a loopback TLS listener."""
import http.client
import json
import os
from pathlib import Path
import secrets
import ssl
import subprocess
import tempfile
import time


def check(condition, message):
    if not condition:
        raise RuntimeError(message)


def smoke(directory):
    origin = "https://127.0.0.1:18443"
    jar = Path(__file__).resolve().parents[2] / "backend/target/backend-0.0.1-SNAPSHOT.jar"
    env = dict(PATH=os.environ["PATH"], SPRING_DATASOURCE_PASSWORD=os.environ["STAGE_DB_PASSWORD"],
               SPRING_DATASOURCE_USERNAME="campus_app", SPRING_PROFILES_ACTIVE="production",
               SPRING_DATASOURCE_URL="jdbc:postgresql://127.0.0.1:5432/baseline_check",
               SERVER_ADDRESS="127.0.0.1", PORT="18443", CORS_ALLOWED_ORIGINS=origin,
               SERVER_SSL_KEY_STORE="file:./local.p12", SERVER_SSL_KEY_STORE_TYPE="PKCS12",
               SERVER_SSL_KEY_STORE_PASSWORD=secrets.token_hex(24), SERVER_SSL_ENABLED="true")
    key = ["keytool", "-keystore", "local.p12", "-storepass:env", "SERVER_SSL_KEY_STORE_PASSWORD",
           "-alias", "test"]
    subprocess.run(key + ["-genkeypair", "-keyalg", "RSA", "-dname", "CN=localhost",
                          "-validity", "1", "-ext", "SAN=ip:127.0.0.1"], cwd=directory, env=env, check=True)
    subprocess.run(key + ["-exportcert", "-rfc", "-file", "local.pem"], cwd=directory, env=env, check=True)
    context = ssl.create_default_context(cafile=str(directory / "local.pem"))

    def call(path, expected, body=None, headers=None):
        connection = http.client.HTTPSConnection("127.0.0.1", 18443, context=context, timeout=8)
        try:
            connection.request("GET" if body is None else "POST", "/api/" + path,
                               None if body is None else json.dumps(body),
                               {"Content-Type": "application/json", "Origin": origin, **(headers or {})})
            response = connection.getresponse()
            data = response.read()
            check(response.status == expected, f"{path} returned {response.status}, expected {expected}")
            return response.headers, json.loads(data) if data and expected == 200 else {}
        finally:
            connection.close()

    def cookie(headers, name):
        value = next(v for v in headers.get_all("Set-Cookie", []) if v.startswith(name + "="))
        attributes = {s.strip().lower() for s in value.split(";")[1:]}
        check({"secure", "path=/", "samesite=lax"} <= attributes, "Missing secure cookie attributes")
        check(not any(s.startswith("domain=") for s in attributes), "Domain cookie")
        check(("httponly" in attributes) == (name == "__Host-CAMPUS_SESSION"), "Wrong HttpOnly policy")
        return value.split(";", 1)[0]

    process = subprocess.Popen(["java", "-jar", str(jar)], cwd=directory, env=env,
                               stdout=subprocess.DEVNULL, stderr=subprocess.STDOUT)
    try:
        for _ in range(90):
            check(process.poll() is None, "Production profile failed to start")
            try:
                headers, ready = call("health/ready", 200)
                check(ready["status"] == "UP" and headers.get("X-Request-ID"), "Readiness contract failed")
                break
            except ConnectionRefusedError:
                time.sleep(1)
        else:
            raise RuntimeError("TLS readiness timed out")
        call("auth/csrf", 403, headers={"Origin": "https://untrusted.invalid"})
        headers, csrf = call("auth/csrf", 200)
        auth = {"Cookie": cookie(headers, "__Host-XSRF-TOKEN"), "X-XSRF-TOKEN": csrf["token"]}
        identity = {"taiKhoan": "ci_" + secrets.token_hex(5), "matKhau": secrets.token_hex(16)}
        call("auth/register", 200, {**identity, "tenNguoiDung": "Synthetic", "sdt": "0900000000",
                                    "email": identity["taiKhoan"] + "@example.invalid"}, auth)
        headers, user = call("auth/login", 200, identity, auth)
        check("token" not in user, "Session secret in JSON")
        auth["Cookie"] += "; " + cookie(headers, "__Host-CAMPUS_SESSION")
        call("auth/session", 200, headers=auth)
        call("auth/logout", 403, {}, {"Cookie": auth["Cookie"]})
        call("auth/logout", 204, {}, auth)
        call("auth/session", 401, headers=auth)
        print("Production profile TLS, readiness, CORS, cookies, CSRF and revocation passed")
    finally:
        process.terminate()
        try:
            process.wait(timeout=12)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait()


if __name__ == "__main__":
    check(os.environ.get("GITHUB_ACTIONS") == "true", "Requires disposable CI service")
    with tempfile.TemporaryDirectory() as tmp:
        smoke(Path(tmp))
