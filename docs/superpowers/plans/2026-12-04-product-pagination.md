# Product DTO and pagination plan

Goal: bound the product list loaded by the frontend while preserving legacy API contracts and existing ownership rules.

Design: add `GET /api/san-pham/page?page=0&size=12&keyword=...` and authenticated `GET /api/san-pham/my-posts/page?page=0&size=12`. Responses contain `{items,page,size,totalItems,totalPages}`, ordered by descending unique product ID. Page numbers start at zero; size is 1–100; keyword is trimmed and capped at 255 characters. An empty keyword means no search filter.

Use explicit request/response DTOs at the product controller boundary. Legacy endpoints retain their JSON fields and list shape. Paged cards expose only seller ID/name, omitting account/contact/role/password fields. Fetch page relations using an entity graph, avoiding per-card lazy loading. No schema changes or dependencies.

Frontend: use 12-item pages for public and personal lists, previous/next controls, accessible loading/empty/error feedback, page-zero reset for new searches, cancellation of stale reads, and last-valid-page recovery after deletion. Preserve the user's existing product-list template edits.

- [x] Add request, legacy response and paginated summary DTOs with compatibility/privacy tests.
- [x] Add bounded repository/service queries and endpoint mappings.
- [x] Protect the personal-page path before the public GET rule; test actual Spring Security filters.
- [x] Connect list UI/service contracts and update relevant fixtures.
- [x] Test search/page/delete transitions, stale responses and errors; run full frontend and selected offline backend checks.
- [x] Document actual verification and remaining database/real-browser limitations.

Completion requires DTO compatibility and privacy tests, pageable validation/ownership tests, HTTP security checks, frontend interaction tests, typecheck, production build and backend packaging. Tests use mocks/local Spring MVC only; do not connect to Supabase/Cloudinary or install dependencies.

## Actual results — 2026-12-04

- Selected offline backend suite: 81 tests passed, no failures/errors/skips, Maven verify/JAR packaging passed. Command: `.\mvnw.cmd -o "-Dtest=*ServiceTest,*RepositoryTest,*ImageUpdateTest,*ValidationTest,*PerformanceTest,ApiErrorHandlingTest,SanPhamPageSecurityTest" verify`.
- DTO tests compare legacy JSON trees, verify seller-field minimization, ignore client-injected product/owner/category fields, and exercise actual MVC JSON/multipart creation with a recording image stub.
- Security tests exercise the real SecurityConfig/JwtFilter: public pages allow guests, personal pages deny guests, a valid USER token succeeds. Test-only configuration/controllers are marked with Boot test annotations to exclude them from application component scanning.
- Frontend: 80/80 tests passed across 15 files. Includes page controls, keyword preservation/reset, personal-page selection, stale-read cancellation, error retry, empty/last-page recovery and duplicate-delete prevention.
- Duplicate-delete regression reproduced two calls before the guard; one call afterward.
- Application/test typecheck and optimized CI build passed. Initial browser bundles: 356.80 kB raw / 97.20 kB estimated transfer. Existing profile.css warning remains (6.56 kB; 4 kB warning, 8 kB error budgets unchanged).
- Scoped diff checks passed; the user's existing queryParams template edit/whitespace was preserved.
- Not verified: actual PostgreSQL pagination/count queries or execution plans, database-connected context test, browser viewport/screen-reader behavior, and GitHub CI execution. Repository mocks establish pageable arguments and behavior, not measured SQL latency.
- No dependencies installed, production schema modified, external data uploaded, commit, push or deployment.

Remaining review work: atomic chat-room uniqueness and session-expiry handling; deployment/database/browser verification remains separate.
