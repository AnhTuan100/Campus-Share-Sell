# Authentication hardening — part 1

Date: 06/12/2026, Asia/Saigon. Scope: the first item in the approved sequential production-hardening work. This is not overall production acceptance.

## Delivered

- Added a security-chain sliding-window limiter, before JWT/controller/password/DB work. Default per servlet peer: 30 POST login attempts and 5 POST registration attempts in 60 seconds; all outcomes count. Other POST auth paths share the login budget. OPTIONS, health checks and other APIs are not throttled by this filter.
- Rejected requests get generic UTF-8 JSON, HTTP 429, Retry-After rounded upward and no-store. CORS/request ID behavior is preserved. No username, password, body, peer address or token is logged by the limiter.
- Forwarded/X-Forwarded-For headers cannot create fresh budgets. Container forwarding defaults to none; production ingress trust and distributed limits still require configuration.
- State is bounded to 10,000 peer/operation entries by default, with expiry cleanup, no eviction of live budgets, synchronized admission and monotonic time. Downstream work happens outside the lock. Invalid nonpositive configuration prevents startup.
- Fixed registration's asynchronous error rendering in Angular zoneless; a 429/error now updates the alert/loading state without another user event. Existing successful registration remains unchanged.
- Updated environment template, deployment guidance and synthetic-fixture helper. The helper uses 1,000 requests per operation/window solely to provision 101 loopback accounts; it does not demonstrate default production throttling. Default limits are covered separately by security-chain and real HTTP tests.

## Verification

- TDD: six backend behavioral tests failed against the pass-through implementation before the limiter was implemented. Registration rendering regression failed before change detection was scheduled.
- Full offline Maven verify using the approved cached PostgreSQL 16 image, disposable tmpfs and loopback database: **131 tests passed; zero failures/errors/skips**, JAR built. Covers default HTTP 429 behavior before validation, health availability, concurrent admission, spoofed forwarded headers, expiry, bounded capacity, decoded servlet/context paths, CORS and request IDs, plus existing authorization/concurrency/rollback checks.
- Frontend application/unit typecheck, **108 tests in 17 files**, production build: passed. Existing profile.css 6.56 kB warning (4 kB warning / 8 kB error) remains.
- Python helper compilation and **11 existing tool tests**: passed; no external audit network used in this step.
- Installed Edge desktop/mobile regression: **10/10 passed**, zero retries/skips. The helper's synthetic provisioning budget was used; default 429 behavior is proven by backend tests, not this browser run. Container/network and owned application listeners were absent after cleanup.
- Logs: ignored `backend/target/nfr-auth-limit-red.log`, `nfr-auth-limit-green.log`, `nfr-auth-limit-regression.log`, `nfr-auth-limit-postgres.log`; frontend `.angular/nfr-register-throttle-red.log`, `nfr-auth-limit-tests.log`, `nfr-auth-limit-build.log`.

## Remaining gates

Per-IP throttling is a first layer, not a complete defense against distributed credential stuffing. Limits are per process, reset at restart and shared by users behind the same peer/NAT/proxy. A trusted ingress with shared abuse protection must be tested on staging. Token storage remains localStorage and revocation remains a separate task; no session architecture change was made here.

Other outstanding work: upload content validation/provider failure tests; bounded chat history; broader business-journey E2E/accessibility; actual Java 21/staging HTTPS; scheduled off-site backups and production restore/rollback; privacy/retention/operator details; monitoring and uptime evidence. No real DB/cloud account, new dependency, commit, push or deployment was used. Dependency findings from 04/12 are historical; no fresh dependency audit or 15-minute load test is claimed for this change.
