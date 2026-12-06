# Authentication request limiting implementation plan

**Goal:** Bound authentication work before password hashing and database access, as the first part of the approved production hardening work.

**Architecture / short design:** A security-chain filter applies separate sliding 60-second budgets to POST login and registration requests by servlet remote address. Defaults: 30 login requests, 5 registration requests per IP; at most 10,000 IP/operation entries in memory. Requests count regardless of outcome, avoiding account-existence signals. No account lockout or credential/body inspection. Reject with generic UTF-8 JSON, HTTP 429, Retry-After and no-store, without logging identities. Use monotonic time, synchronized admission, bounded state and expiry cleanup. Do not evict live entries when full (would permit bypass); reject new identities until capacity expires. Preserve CORS and request diagnostics.

**Scope:** Existing user authorization covers proceeding through the proposed security improvements. No new dependencies, network services, real DB, commits or deployment. Continue directly with the existing project workflow and risk-based TDD; no delegated workflow.

**Limitations:** Per-process memory resets on restart and is not shared across replicas. Shared NAT users share budgets. Forwarded headers are untrusted; keep container forwarding disabled until a trusted ingress is configured, and enforce distributed/edge abuse protection before public production. Per-IP throttling alone does not stop distributed credential attacks. Token storage/revocation is a separate next part.

**Files:** New AuthRateLimitFilter and focused config tests; wire SecurityConfig; application/env example settings; deployment/progress documentation. Existing AuthService/controller contracts remain unchanged.

- [x] Write tests for actual 429 response/bypass resistance/concurrent admission/expiry/capacity and unchanged security+CORS.
- [x] Run tests to establish failure before implementation: six behavioral tests failed against a pass-through filter; the register async-error regression also failed before the fix.
- [x] Implement the filter and configuration with no new dependency.
- [x] Run focused tests, full offline backend verify against temporary PostgreSQL (131 passed / zero skipped), frontend typecheck, 108 unit tests and production build. Python helper: compilation and 11 existing regressions passed.
- [x] Re-run Edge regression (10/10 passed); verify cleanup, review diff and document evidence, limitations and next work.
