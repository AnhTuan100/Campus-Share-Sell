# Backend hardening implementation plan

**Goal:** Complete the first part of the repository review: authorize product image updates before upload and reject invalid chat messages before persistence.

**Architecture:** Keep Spring Boot services and existing REST payloads. Share the product authorization and update paths between JSON and multipart requests. Validate conditional text/location message rules in the service, following the existing product validation pattern.

**Tech stack:** Java 21, Spring Boot, JUnit 5, Mockito. No new dependencies or external calls during verification.

## Scope and decisions

- The user authorized implementation in priority order after the six-skill review.
- Keep endpoints, response shapes, and USER/ADMIN permissions.
- Check the product exists and the caller owns it or is admin before uploading an update image.
- Reject invalid product payloads before uploading; keep the existing image when no replacement is supplied.
- Chat room IDs must be positive. Default an omitted message type to TEXT for compatibility.
- TEXT requires nonblank content. Content is capped at 5,000 Java string characters for both types (implementation choice).
- LOCATION requires finite latitude in [-90, 90] and longitude in [-180, 180]; its description remains optional.
- Persist coordinates only for LOCATION messages.
- Invalid requests return HTTP 400 using the existing exception handler.
- CI, DTO/pagination redesign, session redesign, UI and measured performance work remain separate parts.

## Task 1: Product image update authorization

Files: `SanPhamService.java`, `SanPhamImageUpdateTest.java` (existing `SanPhamServiceTest.java` retained).

- [x] Add tests for unauthorized, missing and invalid products: no upload and no save.
- [x] Add valid owner/admin update and no-replacement-image cases.
- [x] Run the new tests against the old implementation and record the failures.
- [x] Share authorization and update logic; perform authorization and validation before upload.
- [x] Run product tests and check existing creation behavior.

## Task 2: Message validation

Files: `TinNhanService.java`, `TinNhanValidationTest.java` (existing `TinNhanServiceTest.java` retained).

- [x] Cover absent/nonpositive room IDs, blank/oversized text, missing/out-of-range/nonfinite coordinates, valid boundary coordinates and optional location descriptions.
- [x] Verify invalid requests never reach message persistence, and TEXT does not retain injected coordinates.
- [x] Run tests against the old implementation and record failures.
- [x] Add service validation while preserving omitted-type TEXT behavior and existing room authorization.
- [x] Run all offline service/repository unit tests.

## Review focus

- Valid owner and admin updates still save the Cloudinary URL.
- Missing/empty replacement files preserve the original URL.
- Denied and invalid image updates do not consume upload quota.
- Zero coordinates and inclusive geographic boundaries remain valid.
- NaN/infinity and malformed IDs fail before persistence.

## Verification

Run from `backend`: `.\mvnw.cmd -o "-Dtest=*ServiceTest,SanPhamRepositoryTest,SanPhamImageUpdateTest,TinNhanValidationTest" test`.
Do not run the database-connected application context test or contact Cloudinary.
Do not commit or modify existing user changes.

## Actual results — 2026-12-04

- New regression suite before fixes: 37 cases, 27 failures, 0 errors after correcting the Java 25 test fixture compatibility issue.
- Full selected suite after fixes: 51 tests, 0 failures, 0 errors, 0 skipped.
- Tests use repository mocks and a recording Cloudinary stub; no real database or Cloudinary calls.
- README documents the input contract, including the exact UTF-16 length limit.
- Production integration and HTTP end-to-end behavior remain unverified.
