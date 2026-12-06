# UI and accessibility repair plan

Goal: address the concrete interface defects found in the six-skill repository review.

Approach: preserve the existing Bootstrap appearance and repair controls in place. Use explicit label/control associations, contextual inline error references, live success/error semantics and native autocomplete. Replace the missing Bootstrap JavaScript menu behavior with a small Angular state binding. Use a role-neutral chat heading because the chat screen cannot reliably determine buyer/seller from its existing API.

Scope: login, register, product creation/editing, chat, navigation and existing feedback messages. Keep existing user edits in the product list intact. No new dependencies, authentication redesign, API changes or large layout redesign.

- [x] Add regression tests for mobile menu interaction, chat message limits and form accessibility.
- [x] Fix menu state, Escape dismissal and the location button's foreground/background colors.
- [x] Label form fields, connect inline errors, add autocomplete and feedback roles.
- [x] Match the backend's 5,000 UTF-16-unit text limit in the chat input and send handler.
- [x] Run relevant/full frontend tests, typecheck and production CI build.
- [x] Attempt browser connection and record automated vs. unverified visual/screen-reader checks.

Design decisions: keep current palette/type/layout. Dark text on a white location button replaces the white-on-light conflict. Form fields retain their visible labels. Status updates use polite announcements; errors use alerts. Do not make every chat polling refresh announce the full history.

## Actual results — 2026-12-04

- Before fixes: focused navigation/chat regression suite had 2 failures and 24 passing cases (menu did not open, oversized text was sent).
- Full frontend suite: 55 tests passed across 13 files.
- After the final keyboard-focus adjustment: all 28 navigation/chat/login tests passed again.
- Application/test typecheck passed; final optimized CI build passed with existing profile.css size warning (6.56 kB; warning 4 kB, error 8 kB). No budget changes.
- Parsed seven Angular templates and verified all 25 input/select/textarea controls have accessible names; all 24 visible labels match a control.
- Local JSDOM computed-style contrast for the user's location link is 17.85:1. This checks local CSS; it is not a real-browser rendering audit.
- Browser connection failed with `privileged native pipe bridge is not available; browser-client is not trusted`. Visual viewport, real keyboard and screen-reader verification remain unverified.
- Scoped diff checks passed. The user's pre-existing product-list edit and its whitespace remain intact.
- Skills applied: ui-ux-pro-max, frontend-design and typescript, with browser skill used for the attempted visual verification. No new dependencies, commits, pushes or deployments.
