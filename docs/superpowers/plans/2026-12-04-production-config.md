# Production Configuration Implementation Plan

> Execution: implement directly in this session, continuing the user-authorized staged work. No subagents or commits.

**Goal:** Prepare environment-specific API routing and safe backend production settings.
**Architecture:** Preserve SSR; browser uses same-origin production API, SSR uses an explicit internal URL. Spring profiles separate local settings from production and explicit CORS.
**Tech Stack:** Angular 21, Spring Boot, Java 21, existing Maven/npm dependencies.
**Spec:** ../specs/2026-12-04-production-config.md

## Global Constraints
No dependency installation, external DB, migration execution or deployment. Preserve unrelated working changes.

## Review Focus
SSR must use an absolute configured URL; browser must not contain internal secrets; malformed origins must fail; production must not import local secrets or update schema; stale build resources must not leak into JAR.

## Task 1: API configuration
- [x] Add development/production environment replacement and injectable API token.
- [x] Update AuthService/HttpService to consume token with backward-compatible direct constructor defaults.
- [x] Configure server-only URL factory and test accepted/rejected values, browser defaults and DI overrides.

## Task 2: Backend profile and packaging
- [x] Move local import into default profile; add production schema validation, PORT and safe error settings.
- [x] Exclude local credentials from Maven resources and JAR, including stale classes directory.
- [x] Make CORS exact allowlist configurable; test preflight allow/deny and invalid values.

## Task 3: Verification and handoff
- [x] Run typecheck, frontend tests/build, backend offline selected verify.
- [x] Inspect JAR entry names and production profile without reading secrets or starting DB.
- [x] Document variables, reverse-proxy requirement, remaining staging checks and actual results.

## Actual validation — 04/12/2026

- Frontend app/test typecheck passed; configuration formatting passed.
- Frontend 106/106 tests in 17 files passed; production,ci build passed. Initial browser bundle 357.27 kB, estimated transfer 96.56 kB. Existing profile.css warning remains: 6.56 kB vs 4 kB recommendation (8 kB error threshold).
- Backend offline verify passed: 100/100 selected database-independent tests, JAR packaged. Command: mvnw.cmd -o -Dtest=*ServiceTest,*RepositoryTest,*ImageUpdateTest,*ValidationTest,*PerformanceTest,ApiErrorHandlingTest,SanPhamPageSecurityTest,PhongChatUniquenessTest,ProductionConfigurationTest verify. Actual runtime was local JDK 25; deployment/CI target remains Java 21. No DB contextLoads was run locally.
- Inspected final JAR entry names: production profile included, local/secret credentials excluded; production schema validation present and base profile has no local import.
- Production browser JS checked: no localhost:8080 API URL or server-only API_INTERNAL_URL key.
- Built SSR smoke test passed HTTP 200 and made one request to a loopback mock API using API_INTERNAL_URL. Initial smoke exposed Angular host rejection; inspected installed Angular SSR implementation, set NG_ALLOWED_HOSTS=127.0.0.1 for the test, and documented runtime hostname allowlist for deployment. No wildcard bypass. Mock backend and SSR sockets were closed afterward. No PostgreSQL/Cloudinary used.
- Configuration tests cover SSR malformed URL/credential/query/fragment handling, production browser base, DI override for auth and normal requests, default/production profile settings, exact CORS origins and real preflight allow/deny behavior.

Primary workflow: writing-plans, with Java/TypeScript guidance; systematic-debugging used for the SSR host rejection. User-approved staged implementation was continued directly without extra approval gates.

Not verified: actual HTTPS proxy/domain/forwarded headers, container/network routing, Java 21 runtime smoke, production schema compatibility, Cloudinary upload, real browser E2E, GitHub CI/audit, hosting readiness. Next part: staging infrastructure with reverse proxy, private networking and health checks. No dependency installation, migrations, external DB connections, commit/push or deployment.
