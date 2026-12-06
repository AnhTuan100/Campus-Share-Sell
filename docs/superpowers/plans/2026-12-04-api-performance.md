# API and performance implementation plan

Goal: reduce demonstrated repeated work without breaking current endpoint/response contracts.

Approach: batch buyer lookup for chat-room listings using the existing JPA `findAllById`; keep list ordering and missing-buyer errors. Cancel superseded message loads, allow only one polling read in flight, and pause automatic polling in hidden tabs. Keep full-history responses for compatibility. Load non-home screens on demand. Classify malformed HTTP input as HTTP 400 with the existing `{message}` shape.

Main skills: performance-optimization and api-and-interface-design; Java/TypeScript guidance for implementation.

## Constraints

- Preserve paths, DTO shapes and authentication/ownership checks.
- No new dependencies, external data transfer, database connection, schema/index changes or caching.
- Keep the five-second polling interval. Manual refresh/send-triggered refresh may replace an in-flight request.
- Cancel old-room reads on navigation and on component destruction so stale responses cannot overwrite the current conversation.
- Do not add an ID-only incremental cursor without a contract for concurrent transaction commit ordering.
- Pagination, public product DTO changes and atomic chat-room uniqueness remain separate work requiring database-backed validation.

## Tasks and checks

- [x] Record baseline buyer lookup count for 100 rooms and initial production bundle size.
- [x] Reproduce malformed-input 500s and overlapping/hidden-tab polling in tests.
- [x] Batch buyer lookups, preserving response order, permissions and missing-user behavior.
- [x] Correct HTTP 400 mapping for malformed bodies, path/query parameters and missing multipart parts.
- [x] Prevent overlapping polling, skip hidden-tab automatic requests, cancel superseded requests and preserve message DOM nodes by ID.
- [x] Lazy-load secondary routes and compare initial bundles using the same build command.
- [x] Run offline backend tests, frontend tests/typecheck/production build; record limits of the measurements.

Measurements are local repository-call counts, mocked request counts, DOM node retention and production bundle bytes. SQL execution plans, API p95 and Core Web Vitals remain unverified.

## Measurement ledger — 2026-12-04

| Change | Baseline | Result | Verdict |
| --- | --- | --- | --- |
| Batch buyer reads for 100 rooms | 100 buyer repository calls | 1 buyer repository call | Keep; order/missing-buyer/permission assertions pass |
| Suppress overlapping message polling | 4 requests over 15 seconds with a pending response | 1 request under the same mocked conditions | Keep; cancellation and error-retry tests pass |
| Skip hidden-tab automatic message polling | 12 automatic reads in 60 seconds | 0; next read after showing the tab and advancing 5 seconds | Keep; initial/manual reads remain allowed |
| Reuse message rows by ID | 0 of 50 nodes retained after identical-message polling | 50 of 50 nodes retained | Keep; history content is unchanged |
| Lazy secondary routes | 427,814 initial browser bytes | 353,550 bytes after route-only change (-74,264 bytes / -17.36%) | Keep; six direct-route render tests pass |
| Classify malformed HTTP input | 7 binding cases returned 500 | All 7 return 400 with nonempty message | Correctness fix |

Bundle comparison uses `npm run build:ci -- --stats-json` before/after, the same installed dependencies/configuration and all static imports reachable from the browser main entry plus global styles. Dynamic imports and server bundles are excluded. The route-only measurement was taken before polling code changes to isolate its effect. Build duration is not treated as a speed metric.

Backend local verification: `.\mvnw.cmd -o "-Dtest=*ServiceTest,*RepositoryTest,*ImageUpdateTest,*ValidationTest,*PerformanceTest,ApiErrorHandlingTest" verify` passed 62 tests and packaged the JAR. The database-connected `BackendApplicationTests` is outside this local selection; CI still runs it.

Frontend tests use mocked HTTP/fake clocks and local DOMs. They do not measure production network latency. Baseline new suites: backend 8 failures / 3 passes; chat 6 failures / 23 passes. No dependency installation, schema changes, index/cache changes, external service calls, commit, push or deployment.

Final frontend verification: 68/68 tests passed across 14 files, application/test typecheck passed and optimized build passed. Final initial browser output remains exactly 353,550 bytes after polling changes. Existing profile.css warning remains 6.56 kB against the unchanged 4 kB warning / 8 kB error budget. Scoped diff checks passed.

Remaining from the original review: product pagination/DTO boundaries, atomic room uniqueness, session-expiry handling and database/real-browser/CI integration verification. Full-history chat pagination or incremental synchronization needs a separately tested ordering contract; this phase does not silently drop older messages or change API shapes.
