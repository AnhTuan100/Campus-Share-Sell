# Production configuration, part 1

User authorized implementing deployment preparation in successive parts. Preserve existing SSR. Browser production API uses same-origin /api through a reverse proxy; development retains localhost:8080. SSR obtains its absolute internal API URL from API_INTERNAL_URL (loopback default for a single host), never from a request Host header. No provider, domain or cloud account is chosen.

Backend default development profile imports the existing ignored local properties file from the backend working directory. Production does not import it, uses external environment secrets, binds PORT, validates schema without auto-updating it and exposes only explicitly configured CORS origins (empty by default). Local secrets must be excluded from the packaged JAR, including stale target/classes resources. Invalid/wildcard CORS origins fail configuration.

No dependencies installed, external database contacted, migrations executed, deployment, commit or push. Tests must cover API URL selection and override, SSR URL validation, CORS allow/deny preflight and invalid origin configuration. Verify app/test types, frontend tests and build, selected database-independent backend tests, packaged secret exclusion. Real proxy/HTTPS/database checks remain for staging.
