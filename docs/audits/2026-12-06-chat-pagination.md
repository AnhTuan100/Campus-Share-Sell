# Chat pagination verification — 2026-12-06

Implemented bounded chat reads and browser history as the next production NFR phase. Main skill: performance-optimization; supporting guidance: writing-plans, API/interface design, Java, TypeScript and UI accessibility. No new dependencies or real database/provider access were required.

## Resulting behavior

- `GET /api/tin-nhan/phong-chat/{id}/page?size=50` returns the latest page. `beforeId` loads older messages; `afterId` loads newer messages, including `afterId=0` for an empty room. Size must be 1..100 and cursors are exclusive and mutually exclusive. Items always ascend by ID. Response fields are `items`, `hasMore`, `oldestId`, `newestId`; empty bounds are null. Queries fetch at most size+1 rows without a count query. Each request checks room membership before querying messages and returns no-store.
- Compatibility change: the existing array endpoint now returns only the newest 50 messages, with `X-Chat-History-Limit: 50` and an alternate Link. Consumers requiring complete history must follow the new page contract.
- The browser initially loads 50, polls for newer IDs and merges by ID. Send acknowledgements do not advance the read cursor, preventing acknowledgement order from hiding messages from other senders. Catch-up is bounded to three pages per cycle. A maximum of 500 messages, including pending sends, remains rendered.
- Viewing older history pauses polling and sending, with an explicit return-to-latest action that preserves the draft. Route changes cancel pending work; stale responses and location callbacks are ignored. Permission loss clears private messages and cancels pending work.
- Sends hold a pessimistic room-row lock from before message insertion through transaction commit under READ_COMMITTED. All writers must follow this protocol to make forward ID cursors safe across concurrent transactions.

## Verification evidence

| Check | Actual result |
| --- | --- |
| Backend full verify with disposable PostgreSQL 16 | 178 passed, zero failures/skips; JAR built |
| Frontend unit suite | 124 passed across 17 files |
| Frontend application/unit/E2E type checks and optimized build | Passed; existing profile.css size warning remains |
| Installed Edge, isolated desktop and mobile contexts | 14 passed in 54.7 seconds |
| Standard-library NFR tool tests | 13 passed; Python compilation passed |
| Packaged runtime dependency OSV audit | 82 libraries, zero returned advisories |

The PostgreSQL integration suite checks page boundaries, equal timestamps, invalid parameters, nonmember denial and the legacy limit. A concurrent transaction test observes `pg_blocking_pids`: the second sender waits for the first sender to commit, then forward pagination returns both messages in ID order. The reviewed concurrent index migration was exercised only on the disposable database and its validity checked.

Browser fixtures contained 101 synthetic accounts, 10,000 products, 100 rooms and 100,000 messages (1,000 per room). Both viewports exercised ten older-page loads, the 500-message cap, paused history, a peer send, return to latest and draft preservation. Existing authentication, authorization, upload and product journeys also passed.

On that local fixture, `EXPLAIN (ANALYZE, BUFFERS)` used a backward scan of `ix_tin_nhan_room_id` under a Limit, returning 51 rows; total execution time was 0.327 ms. This is a single warm local SQL observation, not API p95 or a capacity benchmark.

Ignored evidence: `backend/target/nfr-chat-postgres.log`, `frontend/.angular/nfr-chat-tests.log`, `frontend/.angular/nfr-chat-build.log`, `backend/target/nfr-local-acceptance/browser-run.log`, `backend/target/nfr-local-acceptance/chat-query-plan.json`, and `backend/target/nfr-chat-osv.json`. The audited JAR SHA-256 matches the tested artifact: `22c97fdd08cc81ec4ee278bf661d56073cf1f063822ce04902f280a5d6f5500a`.

After the runners completed, Docker listed no running containers and no listeners remained on 5432, 18080 or 14200. Docker Desktop remains running as authorized.

## Remaining production gates

Apply and verify the reviewed index on staging before release; do not run CREATE INDEX CONCURRENTLY inside a transaction. Drain old application writers during rollout and coordinate SQL/import writers with the same room locking protocol. Mixed writer versions can violate the cursor ordering assumption. The UI cap does not delete messages or implement a retention policy.

No new 100-user/15-minute load run was performed in this phase. The 04/12 measurements predate session and chat changes and do not certify this artifact. Java 21 runtime, representative HTTPS staging capacity, operational backups/restore and rollback, monthly uptime, privacy/retention and live storage behavior still require verification before production with real data.
