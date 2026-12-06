# Staging load probe

Standard-library Python tool for the accepted 100-user / 900-second API target. It does not install dependencies or certify overall production readiness. Do not run against production, a shared database, real accounts, or third-party services without explicit authorization.

## Prepare first

1. Create an isolated staging application/database and synthetic fixtures. Record exact product/message/account counts, machine resources, commit/artifact, DB version and network conditions with the report. No fixture size was agreed as an acceptance threshold yet; do not imply an empty dataset is representative.
2. `scenario.example.json` includes public product/search/category reads, authenticated personal-page/chat reads and chat writes. Review weights and endpoint coverage against real expected traffic; purchases, upload and external services need separate scenarios. This example does not cover all business operations.
3. Create 100 independent synthetic users and a room accessible to each. Supply `NFR_USER_CONTEXTS` as a JSON array in the process environment. Each entry has numeric `room_id`, optional numeric `product_id`, and `token` as an object with `cookies` (CAMPUS_SESSION and XSRF-TOKEN cookie header) plus `csrf` (header value). The historical `token` key now contains cookie/CSRF context, not a bearer JWT. Distinct session cookies are required, even if CSRF cookies differ. The automatic helper targets development-profile loopback only; public HTTPS staging uses __Host- cookie names and needs an explicitly reviewed scenario update. Never commit cookie secrets or put them in CLI arguments; use different real synthetic user identities, not many sessions for one account.
4. The probe rejects remote targets by default. Only use `--allow-remote-staging --allowed-staging-host <exact-host>` for an explicitly authorized HTTPS staging host. It never follows redirects.

Example command after fixtures and process environment have been prepared:

```text
python scripts/nfr/load_test.py --base-url http://127.0.0.1:18080 --scenario scripts/nfr/scenario.example.json --output backend/target/nfr-load-report.json --users 100 --duration 900 --acknowledge-staging
```

## Measurement model and limits

The chat-read scenario now fetches `/api/tin-nhan/phong-chat/{room_id}/page?size=50`. Each probe reads the latest bounded page; the load runner does not maintain a browser-style incremental cursor. Browser tests cover incremental polling and history navigation separately. Historical measurements from before this change must not be presented as measurements of the updated scenario.

- Closed loop: one outstanding request per user, default one-second think time. All workers synchronize before the measurement deadline starts. `urllib` opens a connection for each request; this is not browser connection pooling, and the protocol must be recorded with results.
- Unexpected statuses, timeouts, redirects and oversize responses count as failures; they are not discarded to improve latency/error results. p95/p99 use nearest-rank quantiles. Normal route metrics and external-service routes are reported separately. Each defined route must receive requests; normal routes must individually meet p95 ≤ 2000 ms and error rate < 1%, as must the normal aggregate.
- Report only records safe route labels, status counts, latency and error statistics. It does not write targets, tokens, request bodies or response bodies.
- `required_load_shape_met` only checks the requested user-count/duration. It does not prove fixture quality, independent authenticated identities, representative hardware or user journeys; `production_acceptance` explicitly stays NOT_CERTIFIED.
- A short loopback test of the tool is not the accepted 15-minute production/staging load test. Uptime, recovery, security and browser criteria are separate gates.
- Account creation/fixture seeding, warm-up policy and the final traffic model must be reviewed before recording an acceptance result. Keep the probe isolated from compiler/build workloads that distort its measurement.

Tool checks, with a synthetic loopback HTTP server only:

```text
python -m unittest discover -s scripts/nfr -p test_load_test.py -v
```

## Disposable local fixture, load and restore runner

After the approved PostgreSQL 16 image is cached, Docker is running and the backend JAR is built:

```text
python scripts/nfr/local_acceptance.py --acknowledge-disposable-local
```

This starts only loopback services with synthetic credentials, creates 101 users / 10,000 products / 100 rooms / 100,000 initial messages, runs the 100-user/900-second workload, dumps/restores into a separate disposable database and checks six-table fingerprints plus restored authenticated API responses. It refuses an existing integration container, never pulls an image and cleans only its own processes/compose project. The JVM timezone is canonical Asia/Ho_Chi_Minh. Do not run alongside another test using port 5432; inspect the helper and compose file before execution. A local restore is not proof of scheduled/off-site production backups or RPO/RTO.

The helper explicitly uses 1,000 authentication requests per operation/window for synthetic provisioning, since 101 accounts share the loopback peer. Throttling remains active but this is not the production default (30 login / 5 registration requests per 60 seconds). Default 429 behavior is verified separately by backend security-chain and actual HTTP integration tests. Load results still exclude fixture creation/login.

Reports live in ignored `backend/target/nfr-local-acceptance/`. `--duration 2` is a short tool smoke test, not load acceptance. The accepted local baseline on 04/12/2026 was 87,588 requests / zero errors / aggregate p95 78 ms; restore/API check 8.03 seconds. Production hardware, HTTPS and external-service tests remain separate.

## Isolated Edge browser suite

Requires approved, installed `@playwright/test` 1.65.2, installed Microsoft Edge and a freshly built frontend (`npm run build:ci` in frontend). No browser installation command is needed:

```text
python scripts/nfr/local_acceptance.py --browser-only --acknowledge-disposable-local
```

The runner prepares the same synthetic database, starts the loopback SSR/API proxy and runs ten desktop/mobile checks with isolated browser contexts. It never accesses existing browser accounts/profiles. Only local requests and known public stylesheet/font CDNs are permitted; remote fixture images and location providers are blocked. It runs separately from the load measurement. Reports/screenshots are in `frontend/.angular/nfr-e2e-*` and `nfr-{desktop,mobile}-edge.png`; wrapper output is `backend/target/nfr-local-acceptance/browser-run.log`. The suite is not a full accessibility or cross-browser certification.

## Packaged runtime dependency audit

`audit_backend.py` matches the executable JAR's libraries to cached Maven artifacts by SHA-256, then queries OSV using dependency coordinates only. The embedded Boot tools artifact is checked against official Maven Central. Network use requires explicit approval and `--allow-network`; no source/config/secrets are sent. Unknown severity or unmatched artifacts fail closed; high/critical advisories fail the gate. Maven build/test plugin dependencies are outside this runtime scan.

Run all tool regressions without external network:

```text
python -m unittest discover -s scripts/nfr -p "test_*.py" -v
```

Thirteen tool tests passed, including actual cookie/CSRF loopback requests and rejection of repeated sessions disguised by distinct CSRF values. Audit results are point-in-time evidence; keep npm/OSV scanning in CI and triage moderate findings rather than hiding them.
