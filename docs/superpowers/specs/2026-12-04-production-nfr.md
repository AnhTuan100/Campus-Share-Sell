# Production NFR acceptance specification

User approved on 04/12/2026: public production with real personal data. No hosting, domain or operational database is available yet. There was no pre-existing formal NFR specification; this document records the agreed targets.

| ID | Accepted criterion | Required evidence |
| --- | --- | --- |
| PERF-01 | 100 concurrent users, steady load for 15 minutes | Reproducible staging workload, fixture size, hardware, request mix and pacing recorded; report route-level latency/error results |
| PERF-02 | Normal APIs p95 ≤ 2 seconds; error rate < 1% | Include authentication and representative reads/writes; report upload/external-service paths separately; do not exclude timeouts or failed responses from error counts |
| AVAIL-01 | Monthly uptime target 99.5% | External monitoring over a complete observation month; a short smoke/load test cannot prove this |
| REC-01 | RPO ≤ 24 hours, RTO ≤ 4 hours | Backup frequency and retention plus a timed restoration drill on isolated data; validate integrity after restore |
| SEC-01 | No unresolved high/critical vulnerabilities | Current dependency/security audit with scope and evidence; no ignored or downgraded finding to manufacture a pass |
| CORR-01 | All critical user journeys and authorization checks pass | Staging browser tests and PostgreSQL concurrency/rollback tests; independent users cannot access each other's resources |

Supporting release gates: HTTPS and private DB/backend exposure, controlled schema migration, deployment rollback, safe secrets, request diagnostics without PII, bounded data access, responsive/accessibility checks, documented privacy/data-sharing/retention and support procedures. Numerical coverage or WCAG certification was not agreed; do not invent these as completed targets.

Existing C2C flows and data must be preserved. No migrations or load test against production, no dependency/plugin installation or cloud spending without separate authorization. No real secrets in fixtures, run files, logs or documentation. Existing uncommitted changes belong to the shared workspace and must be preserved.

Approach: close verified code defects first, prepare provider-independent staging/deployment and test artifacts, then execute external/operational acceptance when an environment exists. Cache, WebSocket, method-security annotations and OpenAPI are implementation options or earlier proposals, not substitutes for measuring these outcomes.

Immediate change design: return the same 401 response and perform password verification for missing/incorrect accounts; create server-generated request IDs for all HTTP requests; log safe error classifications without exception messages, query strings, tokens or request bodies; preserve existing API response shapes. Test these locally without contacting Supabase.
