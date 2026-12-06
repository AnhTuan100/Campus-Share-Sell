# Database-backed browser session migration

**Goal / approved design:** User chose HttpOnly cookies with PostgreSQL sessions, retained reload login and CSRF protection. Continue existing SDLC directly; security-and-hardening is primary, writing-plans and language guidance support implementation. No new dependency, cloud account, real DB migration, commit or deploy.

**Architecture:** Replace browser bearer JWT authentication with an opaque 256-bit random cookie. Store only SHA-256 token digests in PostgreSQL, linked to the current account and absolute expiry (24h default, configurable 1..604800 seconds). Production uses host-only `__Host-CAMPUS_SESSION`, path /, HttpOnly, SameSite=Lax, Secure; loopback development uses `CAMPUS_SESSION`, path /api without Secure. Rotate on successful login and revoke the prior presented session; logout bulk-deletes the server record idempotently before clearing the cookie. Legacy bearer tokens no longer authenticate. Cleanup expired DB rows on issuance using a bulk delete and expiry index.

**CSRF:** Spring Security CookieCsrfTokenRepository, readable `__Host-XSRF-TOKEN` in production (`XSRF-TOKEN` locally), raw-token request handler and X-XSRF-TOKEN header for every unsafe request, including login/register/logout. Public no-store GET /api/auth/csrf issues a token; no-store authenticated GET /api/auth/session restores safe session metadata. Cross-origin development uses explicit credentialed CORS only for configured origins; production remains same-origin /api. SSR must not restore or serialize private sessions, and auth endpoints must never enter transfer cache. Login/register budgets do not block logout.

**Frontend:** Session metadata/signals in memory only; remove legacy localStorage fields once in the browser. Restore via browser-only app initializer, use credentials and CSRF header on API mutations, retain expiry and stale-401 protection using a local revision. Logout navigates only after server success; failures remain visible. Passwords/session tokens are never returned in browser JSON or logs.

**Threat boundaries / limits:** Protect session replay after logout, fixation, stolen DB rows, CSRF, legacy bearer bypass, stale 401s, SSR leakage and cross-origin credentials. HttpOnly is not a defense against all XSS; an active XSS can still act as the user. PostgreSQL availability is required. Concurrent requests admitted before revocation may finish. Other existing sessions remain active unless separately revoked. Migration creates a new table; apply only on temporary test DB in this task.

- [x] TDD session issuance/hash/expiry/revocation/rotation and auth+CSRF boundary checks.
- [x] Implement entity/repository/session service/filter/controller/security configuration and reviewed SQL.
- [x] Migrate frontend restore/login/logout/HTTP/expiry tests and profile metadata.
- [x] Migrate synthetic HTTP/load helpers and backend HTTP tests to cookie+CSRF.
- [x] Full backend/PostgreSQL (140), frontend typecheck/unit (110)/build, Python helper tests (13) and real Edge reload/logout/CSRF regressions (10). Short smoke and seven-table restore passed; not a 15-minute capacity test.
- [x] Review changes and document limitations and next work in ../../audits/2026-12-06-database-sessions.md. Cleanup verification recorded there.
