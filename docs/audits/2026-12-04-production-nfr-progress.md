# Production NFR implementation evidence

Date: 04/12/2026, Asia/Saigon. This is progress evidence, **not a production acceptance certificate**.

Follow-up: [06/12 authentication rate limiting](2026-12-06-auth-rate-limit.md) adds a first per-peer abuse-control layer and records new test results. Historical measurements below retain their original date/scope.

Further follow-up: [06/12 PostgreSQL cookie sessions](2026-12-06-database-sessions.md) replaces JWT/localStorage with revocable HttpOnly sessions and CSRF, updates test evidence and explicitly requires new staging capacity measurement after the auth change.

Upload follow-up: [06/12 image upload hardening](2026-12-06-image-upload.md) verifies image content/limits, bounds provider concurrency/timeouts and records 171 backend, 114 frontend and 12 Edge test results. Live Cloudinary/CDN checks remain unverified.

## Scope and approvals

Chat follow-up: [06/12 bounded chat history](2026-12-06-chat-pagination.md) records 178 backend, 124 frontend and 14 Edge passes, concurrent sender ordering and indexed page reads. The previous load figures below remain historical; this artifact still needs a representative staging load run.

User selected public production with real data, reported no hosting/domain/operational DB, and approved the target specification at `docs/superpowers/specs/2026-12-04-production-nfr.md`. Accepted targets: 100 concurrent users for 15 minutes; normal API p95 ≤ 2s and error rate < 1%; monthly uptime 99.5%; RPO 24h; RTO 4h; no unresolved high/critical vulnerabilities; all critical journeys and authorization checks pass.

Separate explicit approvals covered: disposable loopback PostgreSQL 16; npm/OSV metadata audits; dependency remediation including Boot 4.0.10/Spring 7, JDBC 42.7.15 and tar 8; and dev-only Playwright 1.65.2 using installed Edge with isolated test contexts. Dependency lifecycle scripts were disabled. No browser binary was downloaded and no existing browser profile was accessed.

## Implemented and verified

- Failed login for absent user and incorrect password returns the same 401 JSON. Both paths perform PasswordEncoder verification; a dummy hash match cannot authenticate a missing user. Successful login still produces a signed JWT and stored account role. This reduces enumeration signals; it does not claim constant-time authentication or solve brute-force/rate limiting.
- Server generates a fresh X-Request-ID, ignores caller-provided IDs, binds the ID to MDC and cleans/restores context after each request. Access diagnostics use handler route templates and status/duration, not raw URL/query/header/body. New error logging records exception classifications without messages or stack traces that may contain sensitive data. This is not a claim that every third-party log has been audited for PII.
- Standard 405/413/415/404 handlers preserve HTTP semantics; 405 includes Allow. Generic and explicit 5xx responses hide internal reasons while recording safe classifications.
- GET `/api/health/live` does not access DB. `/api/health/ready` validates and closes a DB connection, returns 503/DOWN without connection details on failure, and both responses are no-store. Production Hikari connection acquisition timeout is configurable, default 3s; the JDBC validity check has a 2s timeout. Readiness may take approximately both timeouts, so infrastructure probe settings must account for this. It checks DB connectivity, not Cloudinary or complete business readiness.
- Backend full suite on Boot 4.0.10: **122/122 passed, zero skipped**, with an isolated PostgreSQL 16 instance, and JAR built. Local runtime was Java 25 with Java 21 compilation target; production Java 21 execution remains to be verified. JDBC interface tests use proxy-only mocks.
- Disposable PostgreSQL 16 test container: **6/6 integration tests passed**, including two concurrent room creations returning one room, two competing purchases creating one transaction, DB-triggered rollback preserving product availability, actual HTTP health/login/401/403, cross-buyer chat isolation, and non-owner product-update rejection. The reviewed room unique SQL was applied only to the disposable schema. No Supabase/real data was used.
- Initial DB test exposed PostgreSQL rejecting JVM timezone Asia/Saigon. Runner uses canonical Asia/Ho_Chi_Minh and the tests passed. This does not establish the earlier Supabase EAUTHQUERY problem has been repaired.
- Compose uses tmpfs and 127.0.0.1:5432 only; script requires a cached image, uses --pull never, creates a random temporary password, restores environment variables and cleans container/network. Cleanup was verified. Docker Desktop itself remains running; it was explicitly authorized to start.
- Frontend type checks and optimized production build passed; **107/107 tests across 17 files passed** on Vitest 4.1.12, including the asynchronous failed-login rendering regression discovered in Edge. The response callback now schedules change detection. No --force or --legacy-peer-deps was used. Existing profile.css size warning (6.56 kB versus 4 kB warning / 8 kB error) remains.
- Standard-library load and runtime-audit tools: **11/11 tests passed**, including real loopback HTTP failure/redirect accounting and mocked audit networks. Tools reject unapproved remote targets, redirects, unsafe fixture placeholders and unmatched runtime artifacts.

## Local load and recovery evidence

The closed-loop workload completed **100 users / 900 seconds**, one outstanding request per user and one-second think time: **87,588 requests, zero errors, aggregate p95 78 ms**. Per-route p95: products 47 ms, search 63 ms, categories 47 ms, personal posts 78 ms, chat read 109 ms, chat write 78 ms. All measured normal routes passed the accepted numerical latency/error thresholds.

Fixtures: 101 synthetic accounts (100 distinct authenticated buyers), 10,000 products, 100 rooms and 100,000 initial messages. Docker VM: 8 CPUs / 8,241,401,856 bytes RAM; PostgreSQL 16; local Java 25. No compilation or browser test ran during measurement. Login/fixture setup was outside the steady measurement; purchase, upload and external services were not part of this traffic mix. Requests used direct loopback HTTP with a new urllib connection per request, without TLS/reverse-proxy/network distance. This is a local baseline; it does not certify capacity on future production hardware.

A pg_dump/pg_restore drill into a separate disposable database, Java application startup with schema validation and authenticated API checks completed in **8.03 seconds**. Counts and row fingerprints matched across all six tables. This verifies local backup readability/restoration only; scheduled backups, encryption, off-site storage, backup age and production RPO/RTO remain unverified.

Repeatable evidence is in ignored `backend/target/nfr-local-acceptance/load-report.json` and `restore-report.json`. The helper cleans its own application processes and tmpfs containers in finally blocks.

## Dependency audit after approved major migration

| Scope | Baseline | Final audited result |
| --- | --- | --- |
| npm lockfile, including Playwright/dev tools | 4 critical, 23 high, 19 moderate, 2 low | **0 critical, 0 high**, 10 moderate |
| Packaged Maven runtime advisories | 102 unique IDs across 70/71 initially matched libraries | **0 advisories across 87/87 SHA-verified runtime libraries** |

Boot 4.0.10 uses Spring 7 with the corresponding MVC/test starters, rather than forcing Spring 7 into Boot 3. Explicit compatible patches cover Jackson 2, HttpClient/Core and Log4j2 advisories; tar is overridden to >=8.0.2. These are point-in-time dependency results, not a penetration test or proof that build plugins, application logic and infrastructure have no vulnerabilities. Moderate npm findings remain visible and need triage.

Baseline/follow-up audit JSON and logs live in ignored `frontend/.angular/nfr-*` and `backend/target/nfr-*`; no raw source/config/secrets were sent to audit services. Maven runtime coordinates were matched by SHA-256 against local artifacts, and the embedded jarmode-tools JAR against its official Central artifact.

## Browser evidence

Playwright 1.65.2 ran installed Edge 158.0.4370.45 in fresh isolated contexts against loopback SSR/API and disposable synthetic PostgreSQL data. **10/10 cases passed**, no retries/skips: registration/login/logout; matching wrong-password/unknown-account messages; product pagination/search/detail; chat sending and cross-buyer access denial; viewport overflow and mobile keyboard Escape/focus. Desktop 1366×768 and mobile 390×844 screenshots were inspected. Public stylesheet/font CDN requests were allowed; remote media/location calls were blocked, so actual media delivery is not verified.

The first run's two failures exposed missing Angular zoneless change detection after asynchronous login errors; a unit regression reproduced it before the fix. Playwright output decoding on Windows was also corrected to UTF-8. Final production build, app/unit/E2E typechecks and CI formatting passed. Test reports/screenshots are in ignored `frontend/.angular/nfr-e2e-*` and `nfr-{desktop,mobile}-edge.png`. Browser run log: `backend/target/nfr-local-acceptance/browser-run.log`. Cleanup left no owned test listener/container. This suite does not certify WCAG, other browser engines, unhandled runtime error monitoring, admin/purchase/profile journeys or external-service failures.

## Remaining acceptance gates

- Moderate npm findings, ongoing dependency scanning and application/infrastructure security assessment.
- Authentication abuse limits and token-storage strategy, bounded chat history, upload content validation, privacy/retention and external location-service handling.
- Broader browser journey/accessibility/engine testing and production Java 21 runtime verification.
- Chosen staging/production infrastructure, HTTPS/private networking/host rules, backups/restore/rollback, monitoring/alerting and secret management.
- Repeat the 100-user/15-minute workload on representative staging infrastructure, including agreed production traffic and external-service scenarios.
- Scheduled/off-site backups and production restore/rollback drills, plus a complete monitoring month for the uptime criterion.

No production services/resources were created, no real database connected, no production migration, commit, push or deploy. The objective remains unfinished.
