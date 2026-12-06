# Production NFR Remediation Implementation Plan

**Goal:** Meet and demonstrate the acceptance gates recorded in the production NFR specification.
**Spec:** ../specs/2026-12-04-production-nfr.md
**Execution:** Continue implementation directly in this session. No commits, subagents, unapproved dependency installations, cloud resources, real DB connections or production migrations. User explicitly approved starting Docker Desktop/pulling postgres:16 for disposable loopback tests, npm/OSV metadata audits, and the concrete dependency upgrades in 2026-12-04-dependency-remediation.md.

## Current constraints

No hosting/domain/operational DB exists. Earlier Supabase startup log failed with EAUTHQUERY; do not assume it has recovered. Local tests use mocks and cannot prove availability, restoration or performance targets. Initial baseline: 106 frontend and 100 selected database-independent backend tests.

## Phase 1 — verified security and diagnostic gaps

- [x] Add generic failed-login behavior and password verification for absent users, preserving successful login/JWT response.
- [x] Add server-generated request IDs and bounded safe request diagnostics; clean MDC after each request and ignore untrusted IDs.
- [x] Correct standard HTTP error status handling and test that internal error text does not reach clients/logs.
- [x] Run relevant tests, then the selected backend regression suite; record actual evidence.

## Phase 2 — operational artifacts

- [x] Prepare health checks and provider-independent staging configuration.
- [x] Prepare isolated PostgreSQL integration/concurrency/rollback tests and local backup restoration drill; guard against real DB targets.
- [x] Prepare repeatable load-test workload/reporting with explicit staging-only targets and fixture requirements.
- [ ] Review secrets, headers, abuse controls, deployments and rollback boundaries against the chosen infrastructure.

## Phase 3 — remaining application risks

- [ ] Bound chat history while preserving navigation/history semantics and test stale/concurrent-message behavior.
- [ ] Validate upload content/limits and exercise third-party failure paths; keep external tests isolated.
- [ ] Address privacy, retention and third-party location processing with actual operator information; no fabricated legal policies.
- [x] Run approved dependency audits and local browser checks; resolve high/critical dependency findings and the discovered login rendering error. Moderate findings and broader browser coverage remain follow-ups.

## Phase 4 — acceptance, requiring an environment

- [ ] Configure real staging environment, HTTPS, secrets and isolated fixtures.
- [ ] Critical E2E and cross-user authorization tests, real DB concurrency/rollback, upload and dependency failures.
- [ ] 100-user/15-minute workload: p95 ≤ 2 seconds and error rate < 1%, with upload/external paths separately reported.
- [ ] Timed backup/restore drill demonstrating RPO ≤ 24h and RTO ≤ 4h; rollback drill.
- [ ] High/critical security findings resolved and verified; deploy only after concrete result approval.
- [ ] Monthly monitoring demonstrates uptime ≥ 99.5%; until then the gate remains unverified.

Never label the whole objective complete based only on unit tests or the existence of configuration files. Record each gate's scope, command/environment, result and remaining limitations.

## Current evidence

See ../../audits/2026-12-04-production-nfr-progress.md. Approved Boot 4 migration passed all 122 backend tests on temporary PostgreSQL; frontend passed 107 unit tests and 10 isolated Edge desktop/mobile cases. Python tool tests: 11 passed. npm: 0 high/critical, 10 moderate; packaged runtime: zero OSV advisories across 87/87 verified libraries. Local 100-user/900-second workload: 87,588 requests, zero errors, p95 78 ms. Local restore/API drill: 8.03 seconds with six-table fingerprints matching. These local results do not close staging/production, Java 21 runtime, external-service, privacy, operational backup or uptime gates.
