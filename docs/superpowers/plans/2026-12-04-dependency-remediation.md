# Dependency security remediation proposal

Scope: remediation of the user-approved production SEC-01 gate. Audits were explicitly authorized; package installation/update requires separate approval under the user's AGENTS instructions.

## Current evidence

- npm audit of the current lockfile: 48 reported findings (4 critical, 23 high, 19 moderate, 2 low), including dev tooling and transitive dependencies. This is an advisory inventory, not proof every issue is exploitable in this application.
- OSV query of 70 Maven runtime library coordinates (verified by matching packaged JAR SHA-256 to local Maven artifacts): 102 unique advisory IDs (12 critical, 36 high, 39 moderate, 15 low). One embedded spring-boot-jarmode-tools library is not yet matched to a standalone Maven artifact; do not claim complete backend coverage.
- Full JSON evidence is in ignored frontend/.angular/nfr-npm-audit.json and backend/target/nfr-osv-*.json.
- npm audit fix dry-run proposed 7 additions, 4 removals and 92 changes. Its audit summary describes the existing state, so it is not evidence the resulting tree is clean; Angular framework packages need an explicit coordinated patch update.

## Concrete proposed changes

1. Spring Boot parent 3.4.1 → 3.5.16. Keep Java release 21. Let the matching BOM update Spring Framework/Security/Data, Tomcat, Jackson, logging and other managed libraries together; do not individually override them without a remaining advisory requiring it. Official Boot 3.5.16 supports Java 17–25 and uses Spring Framework 6.2.19+.
2. Explicit PostgreSQL JDBC driver 42.7.11 → 42.7.15. OSV includes a fix starting at 42.7.12; 42.7.15 is the latest 42.7 patch in Maven Central at review time.
3. Angular framework/compiler-cli packages → 21.2.27; Angular build/CLI/SSR → 21.2.31. These are current patch releases in the existing 21.2 line, confirmed from npm registry metadata. Keep the existing Node and TypeScript major versions.
4. Vitest → 4.1.12 and compatible transitive fixes within existing declared ranges. Refresh package-lock and installed dependencies with lifecycle scripts disabled. Do not use npm audit fix --force or migrate to a new Angular/Spring Boot major automatically.

No new application feature libraries, no database migrations, no external DB or production change. Downloads are from the official npm registry/Maven Central. If a cached/configured tool requires another repository or script execution, inspect it before proceeding.

## Verification after approval

- Regenerate the lockfile and install its exact tree with scripts disabled; audit the actual resulting lockfile, not the dry-run estimate.
- Frontend typecheck, full unit suite, production build, SSR loopback smoke and configuration formatting.
- Backend selected regression tests, actual disposable PostgreSQL concurrency/rollback tests, package inspection and updated OSV audit.
- Investigate remaining advisories with their exact affected/fixed ranges; never downgrade severity, suppress a finding or claim the production gate is met without evidence.
- Record compatibility changes and actual findings count. Original dependency audit JSON is retained in ignored build artifacts as baseline evidence.

References: https://docs.spring.io/spring-boot/3.5/system-requirements.html ; https://docs.npmjs.com/cli/v11/commands/npm-audit/ ; https://google.github.io/osv.dev/api/ .

## Follow-up finding: a major-version decision is required

The user approved the concrete initial upgrades. They were installed with npm lifecycle scripts disabled and no --force/legacy-peer-deps. Angular peer conflicts required generating a consistent lockfile in an isolated temporary directory before npm ci.

- Frontend after upgrade: 106/106 tests and typecheck passed; npm audit now reports 0 critical, 1 high (tar), 10 moderate. tar 7.5.24 is affected; fixing all currently reported high findings needs tar >= 8.0.2, a transitive major override not covered by the initial compatible patch plan.
- Backend Boot 3.5.16: 114/114 selected regression tests and JAR build passed. OSV coverage now includes all 72 packaged runtime JARs (embedded jarmode tools also SHA-verified against Maven Central): 26 unique advisory IDs remain.
- Spring Framework 6.2.19 is the latest publicly published 6.2 patch observed in Central. Critical spring-webmvc advisories GHSA-j9f9-w8pj-32f8 and GHSA-pc63-qcmh-9cmg include the 6.2 line; the publicly fixed Spring 7 line starts at 7.0.9. The app has no observed SSE fragments/XsltView usage, but this is not used to suppress package findings or claim a clean audit.

### Proposed second change, requiring explicit approval

1. Boot parent 3.5.16 → 4.0.10, its Spring 7.0.11/Tomcat 11.0.27 baseline, retaining Java release 21. Migrate matching web/test starters and any removed API/test imports according to the official Boot 4 migration guide. Preserve API JSON/authorization contracts and re-run regression/DB tests.
2. Update remaining managed HTTP components and Jackson patch versions only where the follow-up audit requires it, using a matching BOM and compatible library families. Boot 4 manages both Jackson 3 and the legacy Jackson 2 used by jjwt-jackson; audit both sets after packaging. Do not force Spring 7 into Boot 3.
3. Scope the frontend tar override to >=8.0.2, verify package consumers/build/SSR and audit again. Do not migrate Angular to a new major or bypass peer checks.
4. If any compatibility issue or remaining advisory cannot be resolved, record it honestly; never assert SEC-01 based on a lower advisory count.

This decision is larger than the previous approved patch upgrade, so installation waits for the user's response. Primary migration guide: https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide .

User explicitly approved the second major migration and verification on 04/12/2026. Install and test it within that approved scope; no further confirmation is needed for the described versions and compatibility fixes.
