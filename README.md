# Customer Login Monitoring

A small React/Spring Boot application for authorized staff to monitor matching customer login events.

## Status

The LDAP integration, session security, API, React screen, and placeholder event adapter are implemented. **No real LDAP or external event query is configured.** The external source intentionally returns no data until its query/schema details are supplied.

## Online Banking MySQL connector

Set `APP_SOURCE_MODE=mysql` and provide the read-only account and network details:

- `APP_SOURCE_HOST`
- `APP_SOURCE_PORT` (default `3306`)
- `APP_SOURCE_SCHEMA=dbxlogs`
- `APP_SOURCE_USERNAME`
- `APP_SOURCE_PASSWORD`
- `APP_SOURCE_USE_SSL=true`
- `APP_SOURCE_VERIFY_SERVER_CERTIFICATE=true`

The connector uses only the fixed `dbxlogs.auditactivity` query with parameterized time range and pagination. It maps `createdts`, `Customer_Id`, `UserName`, `EventType`, `EventSubType`, `Status_Id`, `Producer`, device fields, and IP fields to the existing API.

The account must be read-only. The application calls `setReadOnly(true)`, but database privileges must also enforce `SELECT`-only access.

## Required details before real connection

Please provide:

1. **LDAP**
   - LDAPS URL and CA/trust-chain details.
   - Search base.
   - Either bind DN + bind password, or user DN template with username substitution.
   - User search filter and its LDAP attribute mappings.
   - Group attribute and exact group DN/name-to-role mapping.
   - Whether LDAP service account binding is required.

2. **External event source**
   - Database/protocol and read-only account connection details.
   - Exact table/view names and SQL dialect.
   - Exact required parameterized query, with time range, pagination, and ordering.
   - Result columns: timestamp, customer identifier, action, status/result, and source/channel.
   - Primary key or stable event identifier.
   - Row-level retention and maximum query range.

3. **Matching rules**
   - Exact fields to inspect and boolean/matching expression.
   - Whether matching is regex, exact values, deny/allow lists, or SQL-side filtering.
   - Case sensitivity and tokenization rules.

## Configuration

Environment variables use Spring relaxed binding. Start from `.env.example`. Important settings:

- `APP_LDAP_ENABLED=true`
- `APP_LDAP_URL=ldaps://host:636`
- `APP_LDAP_SEARCH_BASE=...`
- `APP_LDAP_USER_SEARCH_FILTER=(uid={0})`
- `APP_LDAP_USER_DN_TEMPLATE` (optional; mutually alternate to search)
- `APP_LDAP_TRUST_STORE_PATH` and password
- `APP_SOURCE_MODE=placeholder` until a real adapter is supplied
- `APP_SOURCE_*` placeholders for future JDBC configuration
- `APP_MATCHING_PATTERN=...`
- `VITE_MONITOR_POLL_INTERVAL_MS=30000`
- `VITE_MONITOR_PAGE_SIZE=25`

The browser does not access LDAP or source credentials. Sessions use `HttpOnly`, `Secure`, and `SameSite` cookie settings. Set `Secure` to true behind HTTPS; local HTTP requires false only for development.

For production, enable LDAPS certificate verification, use a least-privilege read-only source account, and store secrets in a secrets manager or protected environment variables. Spring profile support can set cookie secure mode.

## Run locally

Prerequisites: JDK 17+, Maven or use IDE Maven integration, Node.js 20+.

```powers
cd C:\Users\ahmed
./mvnw? 
mvn spring-boot:run
cd frontend
npm install
npm run dev
```

The repository is empty of Maven wrapper currently. On systems without Maven, install Maven or use an IDE run configuration for `LoginMonitorApplication`. The frontend development server is at `http://127.0.0.1:5173` and proxies `/api` to Spring.

## Security behavior

- `/api/events/**` requires `ROLE_MONITOR`.
- Login, logout, and state changes require CSRF protection.
- LDAP input is filter/DN escaped; LDAP URLs must use `ldaps://`.
- Placeholder adapter intentionally refuses to return invented events.
- API errors do not disclose SQL, credentials, or stack traces.
