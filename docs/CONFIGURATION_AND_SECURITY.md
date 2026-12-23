# Configuration and Security

> [!CAUTION]
> The tokens and database credentials in this repository are public **synthetic examples**. Never reuse them in a real environment.

## Test client settings

`TestConfig.fromSystem()` loads and validates the following values:

| Purpose | System property | Environment variable | Default |
|---|---|---|---|
| Environment label | `test.environment` | — | `local` |
| API base URL | `api.baseUrl` | `API_BASE_URL` | `http://localhost:8089` |
| Maximum total GET attempts | `api.getMaxAttempts` | `API_GET_MAX_ATTEMPTS` | `3` |
| Connect/read timeout in milliseconds | `api.requestTimeoutMillis` | `API_REQUEST_TIMEOUT_MILLIS` | `2000` |
| Initial GET retry backoff in milliseconds | `api.getRetryInitialBackoffMillis` | `API_GET_RETRY_INITIAL_BACKOFF_MILLIS` | `100` |
| Maximum GET retry backoff in milliseconds | `api.getRetryMaxBackoffMillis` | `API_GET_RETRY_MAX_BACKOFF_MILLIS` | `1000` |

Each system property takes precedence over its corresponding environment variable.

| Setting | Validation |
|---|---|
| Base URL | Must be an absolute URL with a host. |
| GET attempts | Integer from `1` through `5`, inclusive; includes the initial request. |
| Request timeout | Greater than zero; applies to connection and socket-read timeouts. |
| Backoff values | Non-negative; maximum must be at least the initial delay. |

Invalid values fail configuration instead of silently falling back.

### Configure with PowerShell

```powershell
$env:API_BASE_URL = "https://api.example.test"
$env:API_GET_MAX_ATTEMPTS = "2"
$env:API_REQUEST_TIMEOUT_MILLIS = "1500"
$env:API_GET_RETRY_INITIAL_BACKOFF_MILLIS = "100"
$env:API_GET_RETRY_MAX_BACKOFF_MILLIS = "500"
mvn test -Dtest.environment=staging
```

### Configure with Maven properties

```powershell
mvn test -Dtest.environment=staging -Dapi.baseUrl=https://api.example.test `
  -Dapi.getMaxAttempts=2 -Dapi.requestTimeoutMillis=1500 `
  -Dapi.getRetryInitialBackoffMillis=100 -Dapi.getRetryMaxBackoffMillis=500
```

`ApiTestSupport` intentionally overrides the configured base URL with WireMock's ephemeral local URL. Behavior tests therefore remain isolated and deterministic even if `API_BASE_URL` is set.

## Retry behavior

| Request outcome | Client behavior |
|---|---|
| GET returns `500`, `502`, `503`, or `504` | Retry up to the configured total-attempt limit, with bounded exponential backoff. |
| GET succeeds or returns another status | Return the response immediately, including `400`, `401`, `403`, and `404`. |
| GET times out or has another transport exception | Propagate the exception; do not retry. |
| `createOrder` sends a POST | Send once and return the response. |

The attempt cap is five, including the first call. The delay starts at the configured initial backoff, doubles for each retry, and never exceeds the configured maximum.

> [!IMPORTANT]
> **Do not retry POST requests.** Retrying can duplicate side effects. The client retries only the listed transient GET responses; it does not retry transport exceptions.

## Secrets and safe use

- `demo-reader-token`, `demo-admin-token`, and the Compose database credentials are public synthetic values. They are **not credentials** and must not be used for a real service.
- Never commit real tokens, passwords, private keys, or sensitive test data.
- For a separately configured environment, inject secrets through an approved secret store or local environment variables. Do not place secret values in `pom.xml`, committed test resources, command history, or test output.
- Treat the URL passed to `api.baseUrl` or `API_BASE_URL` as a deliberate network target. The checked-in behavior tests override it with WireMock and do not call a third-party API.
- Keep integration environments authorized, isolated, and non-production unless explicitly approved for testing.

<ins>Safe-use boundary:</ins> this project demonstrates API-testing patterns; it does not provide production-grade token storage, TLS policy, secret rotation, or identity management.
