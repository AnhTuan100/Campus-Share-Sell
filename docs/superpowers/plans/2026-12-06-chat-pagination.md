# Bounded chat history and incremental reads

**Goal:** Continue approved production NFR work: bounded DB reads, incremental polling, accessible old history and bounded client memory. Main skill: performance-optimization; writing-plans, API/interface design and language guidance support their distinct steps. No new dependency, external provider, real DB migration, commit or deployment.

**Evidence/problem:** Current GET returns every room message and the browser replaces the whole array every five seconds. The known synthetic fixture has 1000 initial messages per room. Existing reads are permission checked, but there is no query limit/history index or browser retention cap. This plan targets that demonstrated unbounded work; it does not claim production latency from source inspection.

**Contract:** GET /api/tin-nhan/phong-chat/{id}/page?size=50[&beforeId=N|&afterId=N]. size 1..100; beforeId positive, afterId >=0; mutually exclusive. Absent cursor fetches newest page, before fetches older IDs, after fetches newer IDs. Responses always ascend by ID: items, hasMore (in requested direction), oldestId/newestId (null when empty). Query size+1 without count. Explicit safe DTOs. Existing list endpoint remains the same JSON array shape but now returns only newest 50, with X-Chat-History-Limit and alternate link; consumers need the page endpoint for all history. No deployed production consumers are assumed; document the cap explicitly.

**Correctness:** Authorize room access before data query, including every page. ID allocation alone does not guarantee commit order. Send uses a READ_COMMITTED transaction, verifies membership before acquiring a pessimistic room lock, rechecks membership and holds the lock through insert/commit. All application message writers must use this protocol; direct SQL/import writers must coordinate separately. This serializes sends within a room across replicas, not globally. Add (phong_chat_id,id) index and reviewed concurrent-index SQL for later staging review.

**Browser:** Initially 50 latest; explicit older-history button; five-second visible-tab polling with afterId cursor from successful read pages only, not send acknowledgements. Merge by ID, replace optimistic acknowledgements, keep draft on failure and reject stale room results. One read at a time, bounded catch-up per tick if backlog. Maximum 500 rendered messages including pending messages; latest mode keeps newest, history mode keeps oldest loaded window. History pauses polling/sending and exposes return-to-latest, retaining the draft. Loading older never advances the forward cursor. Room switching/destroy cancels reads/subscriptions and ignores stale geolocation callbacks.

- [x] TDD page authorization/limits/cursor/order and sender transaction ordering.
- [x] Implement DTO/repository/service/controller/index; validate with real temporary PostgreSQL, including commit-order race.
- [x] TDD frontend paging/merge/optimistic send/stale routes/bounded memory/history navigation and preserve existing location behavior.
- [x] Migrate synthetic read workload and add Edge old/new history checks; run appropriate build/types/unit/integration and browser regressions.
- [x] Review diff and record actual results, cleanup and remaining production limitations.
