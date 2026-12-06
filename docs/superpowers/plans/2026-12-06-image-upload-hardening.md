# Image upload hardening implementation plan

**Goal:** Continue the approved production remediation with real image validation and bounded, safely handled provider failures. Use security-and-hardening as the primary skill, writing-plans and language guidance for execution; risk-based TDD per WORKFLOW section 10. No new dependency, live Cloudinary call, real DB, commit or deploy.

**Design:** Existing authenticated product create/update and ownership checks remain before upload. Accept only decoded JPEG/PNG (actual content, not filename/MIME), at most 5 MiB bytes, 8192 px per side and 16,000,000 pixels. Read bytes with a hard cap and use JDK ImageIO in memory; inspect dimensions before decoding, reject decoding failures/warnings and release readers/images. Preserve original image bytes and EXIF/orientation; this is not a metadata scrubber, malware scanner or proof against every polyglot. GIF/SVG/WebP/HEIC are unsupported without additional reviewed tooling.

At most two validation/upload operations run per backend instance, using nonblocking admission and finally release. Reuse one SDK uploader and bounded HTTP connection manager, close the owned manager at shutdown. Cached cloudinary-http5 2.4.0 source confirms config.timeout is in seconds and sets response, connection acquisition and connect timeouts; default 15 seconds per stage, configurable 1..60. This is not an end-to-end deadline. Use explicit image resource_type, jpg/png allowlist and a canonical filename; never send the user's filename/path. Do not retry an ambiguous upload automatically at our layer. Map timeout to 504, upstream/malformed response to 502, missing config/busy to 503, invalid image to 400/415, excess bytes/dimensions to 413. Existing generic 5xx handler hides SDK messages; no source credentials/provider body logging.

Validate returned secure_url as the default Cloudinary HTTPS image CDN, with no userinfo/fragment and bounded length. Upload success followed by product DB failure can still orphan a provider asset; no automatic deletion/reconciliation is added without a reviewed lifecycle design. Live quotas, actual CDN delivery and production network failures remain staging gates.

**Files:** ImageUploadValidator; CloudinaryUploadClient; CloudinaryService orchestration; focused validator/provider/service tests and existing product persistence regressions; update both frontend file pickers, user hints and file selection tests; property/env/deployment/evidence docs.

- [x] Write failing regressions for content/PNG integrity/unsafe URL and frontend selection; provider tests use mocked SDK/client without network.
- [x] Implement validation/provider/service changes without new dependencies; 171 backend tests passed including real HTTP multipart and unchanged persistence/ownership.
- [x] Align frontend pickers/hints and reject oversized/unsupported selections before requests; allow explicit keep-current-image after invalid replacement; 114 frontend tests passed.
- [x] Run full backend/PostgreSQL verify (171), frontend typecheck/unit (114)/build, E2E typecheck and Edge regressions (12); no real provider calls. Runtime audit: 82/82, no advisories.
- [x] Review diff and document evidence, limitations, cleanup and next work in ../../audits/2026-12-06-image-upload.md.
