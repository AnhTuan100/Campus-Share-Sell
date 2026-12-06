# Browser acceptance preparation

Production CORR-01 and responsive checks require a real browser; mocked Angular tests do not establish them.

Proposed tool: add dev-only `@playwright/test` 1.65.2 (current registry release at review), with npm lifecycle scripts disabled. Use installed Microsoft Edge via `channel: msedge`, with fresh isolated test contexts; never use the user's existing browser profile or logged-in tabs. No browser binary or global plugin installation.

Tests will target the local disposable fixture environment and an SSR/API loopback proxy, with only synthetic accounts. Verify registration/login/logout, product paging/navigation, ownership rejection, chat sending and cross-user rejection, keyboard/mobile navigation and basic overflow. External image upload, location-provider behavior and screen-reader/WCAG certification remain separate checks.

Collect reports/screenshots in ignored build output. Run browser tests outside the 100-user load measurement window to avoid distorting measurements. Re-run dependency audit and app tests after adding the tool. Ask for approval before installing this new dependency; earlier approvals covered only the named security upgrades.

Official browser support: https://playwright.dev/docs/browsers .

## Approved execution and results

User explicitly approved installation and isolated browser testing. Installed exact devDependency 1.65.2 with lifecycle scripts disabled; used preinstalled Edge 158.0.4370.45, fresh contexts, loopback SSR/API and disposable PostgreSQL fixtures. No real account/profile, remote business API or browser download was used. Only public font/stylesheet requests to the app's known CDNs were allowed; remote image/geolocation requests were blocked.

First run: 8 passed / 2 failed. Both viewports exposed the same real failed-login rendering bug: API returned 401, but plain component field updates did not notify Angular zoneless change detection. Added a unit regression that failed before the fix, then scheduled change detection in login response callbacks. The Windows wrapper also now decodes Playwright output explicitly as UTF-8.

Final run: **10/10 passed**, zero skipped/retries, desktop 1366×768 and mobile 390×844. Registration/login/logout, generic failed-login messages, product pagination/search/detail, chat sending and cross-buyer denial, horizontal overflow and mobile Escape/focus checks passed. Screenshots were inspected; fixture images are intentionally blocked, so this does not validate real media loading. Unit tests: **107/107**, application/unit/E2E typechecks, CI formatting and production build passed. npm audit after installation: **0 high/critical, 10 moderate**.

Reports: `frontend/.angular/nfr-e2e-report.json`, `frontend/.angular/nfr-{desktop,mobile}-edge.png`, `backend/target/nfr-local-acceptance/browser-run.log`. Container/network and owned application listeners were absent after cleanup. Existing profile.css size warning remains. Full accessibility certification, other browser engines, upload/location failures, admin/purchase/profile journeys, unhandled-runtime-error monitoring and real production HTTPS remain outside this browser suite.
