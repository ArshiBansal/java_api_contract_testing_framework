# Configuration and security

## Test client configuration

`TestConfig.fromSystem()` loads these values:

| Purpose | System property | Environment variable | Default |
|---|---|---|---|
| Environment label | `test.environment` | — | `local` |
| API base URL | `api.baseUrl` | `API_BASE_URL` | `http://localhost:8089` |
| Maximum total GET attempts | `api.getMaxAttempts` | `API_GET_MAX_ATTEMPTS` | `3` |
| Connect/read timeout (milliseconds) | `api.requestTimeoutMillis` | `API_REQUEST_TIMEOUT_MILLIS` | `2000` |
| Initial GET retry backoff (milliseconds) | `api.getRetryInitialBackoffMillis` | `API_GET_RETRY_INITIAL_BACKOFF_MILLIS` | `100` |
| Maximum GET retry backoff (milliseconds) | `api.getRetryMaxBackoffMillis` | `API_GET_RETRY_MAX_BACKOFF_MILLIS` | `1000` |

Each system property takes precedence over its corresponding environment variable. The API base URL must be an absolute URL with a host. GET attempts must be an integer from 1 through 5, inclusive; the attempt count includes the initial request. Request timeout must be greater than zero. Backoff values must be non-negative and the maximum must be at least the initial delay. Invalid values fail configuration instead of silently falling back.

PowerShell example:

```powershell
$env:API_BASE_URL = "https://api.example.test"
$env:API_GET_MAX_ATTEMPTS = "2"
$env:API_REQUEST_TIMEOUT_MILLIS = "1500"
$env:API_GET_RETRY_INITIAL_BACKOFF_MILLIS = "100"
$env:API_GET_RETRY_MAX_BACKOFF_MILLIS = "500"
mvn test -Dtest.environment=staging
```

Equivalent Maven system-property example:

```powershell
mvn test -Dtest.environment=staging -Dapi.baseUrl=https://api.example.test `
  -Dapi.getMaxAttempts=2 -Dapi.requestTimeoutMillis=1500 `
  -Dapi.getRetryInitialBackoffMillis=100 -Dapi.getRetryMaxBackoffMillis=500
```

`ApiTestSupport` intentionally overrides the configured base URL with WireMock's ephemeral local URL. The behavior tests stay isolated and deterministic even if `API_BASE_URL` is set.

## Retry behavior

`OrdersApiClient.getOrder` retries responses with status `500`, `502`, `503`, or `504`, up to the configured total number of attempts. A successful response or any other status (including `400`, `401`, `403`, and `404`) is returned immediately. The cap is five attempts, including the first call. Before each retry, the client waits using exponential backoff, starting at the configured initial delay and capped at the configured maximum.

The request timeout configures both connection establishment and socket-read timeout. A timeout or other transport exception is not retried. Only GET uses the status retry loop. `createOrder` sends one POST and returns its response without retry, avoiding duplicate side effects.

## Application configuration

The API reads its PostgreSQL connection from Spring's standard `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` environment variables. The defaults in `application.properties` and `docker-compose.yml` are synthetic local development values. The demo tokens can be overridden with `ORDERS_READER_TOKEN` and `ORDERS_ADMIN_TOKEN`; these simple static tokens are for the learning example only.

## Secrets and safe use

- `demo-reader-token`, `demo-admin-token`, and the Compose database credentials are public synthetic values. They are not credentials and must not be used for a real service.
- Never commit real tokens, passwords, private keys, or sensitive test data.
- For a separately configured environment, inject secrets through an approved secret store or local environment variables. Do not place secret values in `pom.xml`, committed test resources, command history, or test output.
- Treat the URL passed to `api.baseUrl`/`API_BASE_URL` as a deliberate network target. The checked-in behavior tests override it with WireMock and do not call a third-party API.
- Keep integration environments authorized, isolated, and non-production unless explicitly approved for testing.

This project demonstrates API testing patterns; it does not provide production-grade token storage, TLS policy, secret rotation, or identity management.
