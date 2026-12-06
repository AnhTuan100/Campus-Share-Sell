import http.server
import threading
import unittest
from load_test import validate_target, validate_scenario, expand, summarize, run_probe


class LoadProbeTest(unittest.TestCase):
    def test_distinct_contexts_must_represent_distinct_session_cookies_not_just_distinct_csrf(self):
        scenario = {"routes": [{"name": "read", "path": "/api/read", "authenticated": True}]}
        contexts = [{"token": {"cookies": "CAMPUS_SESSION=" + "a" * 43 + "; XSRF-TOKEN=" + csrf, "csrf": csrf}}
                    for csrf in ("one", "two")]
        with self.assertRaisesRegex(ValueError, "distinct staging sessions"):
            run_probe("http://127.0.0.1:9", scenario, 2, .01, contexts, think_time=0)

    def test_authenticated_cookie_csrf_requests_use_real_loopback_without_leaking_credentials(self):
        session = "a" * 43
        class Handler(http.server.BaseHTTPRequestHandler):
            def do_POST(self):
                valid = (self.headers.get("Cookie") == "CAMPUS_SESSION=" + session + "; XSRF-TOKEN=synthetic-csrf"
                         and self.headers.get("X-XSRF-TOKEN") == "synthetic-csrf"
                         and self.headers.get("Authorization") is None)
                self.rfile.read(int(self.headers.get("Content-Length", "0")))
                self.send_response(200 if valid else 403); self.end_headers(); self.wfile.write(b"{}")
            def log_message(self, *args): pass
        server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Handler)
        thread = threading.Thread(target=server.serve_forever, daemon=True); thread.start()
        try:
            scenario = {"routes": [{"name": "write", "path": "/api/write", "method": "POST", "authenticated": True, "body": {}}]}
            contexts = [{"token": {"cookies": "CAMPUS_SESSION=" + session + "; XSRF-TOKEN=synthetic-csrf", "csrf": "synthetic-csrf"}}]
            result = run_probe(f"http://127.0.0.1:{server.server_port}", scenario, 1, .05, contexts, think_time=.01)
            self.assertGreater(result["requests"], 0); self.assertEqual(result["normal_error_rate"], 0)
            self.assertNotIn(session, str(result)); self.assertNotIn("synthetic-csrf", str(result))
        finally:
            server.shutdown(); server.server_close(); thread.join(timeout=2)

    def test_remote_and_credential_targets_require_explicit_safe_configuration(self):
        for value in ("https://production.example", "http://user:secret@localhost", "http://localhost/api", "file:///tmp"):
            with self.subTest(value=value), self.assertRaises(ValueError):
                validate_target(value)
        self.assertEqual(validate_target("https://staging.example", True, "staging.example"), "https://staging.example")
        with self.assertRaises(ValueError):
            validate_target("http://staging.example", True, "staging.example")

    def test_a_scenario_cannot_hide_server_errors_as_expected_success(self):
        with self.assertRaises(ValueError):
            validate_scenario({"routes": [{"name": "items", "path": "/api/items", "expected_status": [500]}]})

    def test_tokens_cannot_be_substituted_into_paths_or_bodies(self):
        with self.assertRaises(ValueError):
            validate_scenario({"routes": [{"name": "items", "path": "/api/{token}"}]})
        self.assertEqual(expand({"id": "{room_id}"}, {"room_id": 123}), {"id": 123})
        with self.assertRaises(ValueError):
            expand("/api/rooms/{room_id}", {"room_id": "../other"})

    def test_timeouts_count_as_errors_and_missing_routes_prevent_pass(self):
        scenario = {"routes": [{"name": "read"}, {"name": "write"}]}
        result = summarize([("read", "normal", 0, 10000, True)], 100, 900, scenario)
        self.assertEqual(result["normal_error_rate"], 1)
        self.assertFalse(result["all_routes_sampled"])
        self.assertFalse(result["measured_api_thresholds_pass"])

    def test_external_service_latency_is_reported_separately(self):
        scenario = {"routes": [{"name": "read"}, {"name": "upload"}]}
        result = summarize([("read", "normal", 200, 50, False), ("upload", "external", 503, 10000, True)], 1, 1, scenario)
        self.assertEqual(result["normal_p95_ms"], 50)
        self.assertEqual(result["routes"]["upload"]["error_rate"], 1)
        self.assertFalse(result["required_load_shape_met"])
        self.assertIn("NOT_CERTIFIED", result["production_acceptance"])

    def test_actual_loopback_http_failures_and_redirects_are_not_followed_or_logged(self):
        class Handler(http.server.BaseHTTPRequestHandler):
            def do_GET(self):
                self.send_response(302 if self.path.endswith("redirect") else 500)
                self.send_header("Location", "https://must-not-be-contacted.invalid/private-token")
                self.end_headers()
                self.wfile.write(b"private-response-content")
            def log_message(self, *args):
                pass
        server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Handler)
        thread = threading.Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            scenario = {"routes": [{"name": "failure", "path": "/api/failure"}, {"name": "redirect", "path": "/api/redirect"}]}
            result = run_probe(f"http://127.0.0.1:{server.server_port}", scenario, 1, .15, [{}], think_time=.01)
            self.assertEqual(result["normal_error_rate"], 1)
            self.assertGreater(result["requests"], 1)
            self.assertIn("302", result["routes"]["redirect"]["statuses"])
            self.assertNotIn("private", str(result))
        finally:
            server.shutdown(); server.server_close(); thread.join(timeout=2)


if __name__ == "__main__":
    unittest.main()
