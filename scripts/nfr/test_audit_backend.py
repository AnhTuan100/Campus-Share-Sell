import io
import json
from pathlib import Path
import tempfile
import urllib.error
import unittest
from unittest.mock import patch
import zipfile
from audit_backend import audit, download


class RuntimeAuditTest(unittest.TestCase):
    def test_transient_repository_rate_limit_is_retried(self):
        limited = urllib.error.HTTPError("https://repo.maven.apache.org/test", 429, "Too Many Requests", {}, None)
        with patch("audit_backend.urllib.request.urlopen", side_effect=[limited, io.BytesIO(b"jar")]) as request, \
                patch("audit_backend.time.sleep") as sleep:
            self.assertEqual(download("https://repo.maven.apache.org/test"), b"jar")
        self.assertEqual(request.call_count, 2)
        sleep.assert_called_once()

    def test_persistent_rate_limit_does_not_pass_audit(self):
        limited = urllib.error.HTTPError("https://repo.maven.apache.org/test", 429, "Too Many Requests", {}, None)
        with patch("audit_backend.urllib.request.urlopen", side_effect=limited) as request, \
                patch("audit_backend.time.sleep"):
            with self.assertRaises(urllib.error.HTTPError):
                download("https://repo.maven.apache.org/test")
        self.assertEqual(request.call_count, 4)

    def run_fixture(self, severity=None, matched=True):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            jar = root / "application.jar"
            repo = root / "repository"
            library = repo / "org/example/sample/1.0/sample-1.0.jar"
            library.parent.mkdir(parents=True)
            library.write_bytes(b"binary-data-must-not-be-uploaded")
            with zipfile.ZipFile(jar, "w") as app:
                app.writestr("BOOT-INF/lib/sample-1.0.jar",
                             library.read_bytes() if matched else b"unresolved-binary")
            entries = [] if not matched else ([{"vulns": [{"id": "TEST-001"}]}] if severity else [{}])
            def query(request, timeout):
                self.assertEqual(request.full_url, "https://api.osv.dev/v1/querybatch")
                self.assertNotIn(b"binary-data", request.data)
                return io.BytesIO(json.dumps({"results": entries}).encode())
            detail = {} if severity == "UNKNOWN" else {"database_specific": {"severity": severity}}
            with patch("audit_backend.urllib.request.urlopen", side_effect=query), \
                    patch("audit_backend.download", return_value=json.dumps(detail).encode()):
                return audit(jar, repo)

    def test_exact_matched_runtime_coordinates_are_audited(self):
        report = self.run_fixture()
        self.assertEqual(report["libraries"], 1)
        self.assertEqual(report["dependencies"], [{"groupId": "org.example", "artifactId": "sample", "version": "1.0"}])
        self.assertTrue(report["high_critical_gate_pass"])

    def test_unknown_binary_does_not_produce_a_false_clean_audit(self):
        report = self.run_fixture(matched=False)
        self.assertFalse(report["high_critical_gate_pass"])
        self.assertEqual(report["unresolved"], ["sample-1.0.jar"])

    def test_high_critical_and_unknown_severity_fail_the_gate(self):
        for severity in ("HIGH", "CRITICAL", "UNKNOWN"):
            with self.subTest(severity=severity):
                self.assertFalse(self.run_fixture(severity)["high_critical_gate_pass"])

    def test_moderate_findings_are_reported_even_when_high_critical_gate_passes(self):
        report = self.run_fixture("MODERATE")
        self.assertTrue(report["high_critical_gate_pass"])
        self.assertEqual(report["advisory_counts"], {"MODERATE": 1})

    def test_empty_jar_cannot_be_certified(self):
        with tempfile.TemporaryDirectory() as temporary:
            jar = Path(temporary) / "empty.jar"
            with zipfile.ZipFile(jar, "w"):
                pass
            with self.assertRaises(ValueError):
                audit(jar, Path(temporary))


if __name__ == "__main__":
    unittest.main()
