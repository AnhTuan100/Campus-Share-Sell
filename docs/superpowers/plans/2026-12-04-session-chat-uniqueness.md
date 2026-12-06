# Session expiry and chat room creation

Scope: preserve the current bearer API contract, distinguish missing authentication (401) from forbidden access (403), and serialize room creation for the same product.

Implementation:
- AuthService checks JWT exp for local UX only; the server still verifies signatures. Clear all session fields on expiry, restore the expiry timer on startup, cancel timers on logout/relogin/destruction, and notify Angular through a signal. SSR does not touch browser storage.
- HttpService captures the Authorization header for each request and only expires the current session on a matching 401. A stale 401 cannot remove a different current token; 403 keeps the session. Expiry redirects to login with an explanatory message.
- Room creation validates product IDs and uses the existing pessimistic product lock within a READ_COMMITTED transaction before checking or inserting a room. All application instances must use this path. This serializes same-product creation and preserves existing messages.
- Prepared read-only SQL preflight and a one-time unique constraint migration in backend/db. Migration blocks concurrent writes and aborts on null keys or duplicate rooms; no automatic deletion or merging. No entity unique annotation was added, avoiding implicit schema updates on startup.

Validation: frontend 90/90 tests across 16 files, app/test typecheck, optimized build and backend 85/85 selected database-independent tests plus offline Maven verify/JAR all passed. Targeted git diff whitespace check passed. Existing profile.css budget warning remains (6.56 kB vs 4 kB warning). Skills applied: security-and-hardening (primary), API/interface design and Java/TypeScript guidance; existing approved implementation workflow was continued. PostgreSQL concurrent requests, migration execution, and interactive browser verification are not verified. No database or external account was contacted, no dependencies installed, and no commit/push/deploy performed.

Remaining: test concurrent creation against a disposable PostgreSQL instance, review duplicates and reconcile messages if needed, then explicitly authorize migration of the intended database. Existing localStorage bearer storage remains a separate migration consideration; this change does not introduce cookies or refresh tokens.
