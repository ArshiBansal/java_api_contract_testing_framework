# Test strategy

## Test layers

| Layer | Example | What it checks |
|---|---|---|
| API behavior | `OrderApiTest` / `OrdersApiClientTest` | Success, authentication/authorization, validation, not-found responses, transient GET retries, bounded backoff, exhausted attempts, non-retryable statuses, timeout behavior, and single-attempt POST |
| Schema contract | `OpenApiContractTest` | Successful and relevant error responses conform to the OpenAPI definition |
| Configuration | `TestConfigTest` | System-property settings, invalid retry counts, attempt bounds, and backwards-compatible construction |
| Consumer contract | `OrdersConsumerPactTest` | GET and create-order expectations work against the Pact mock |
| Provider contract | `OrdersProviderPactTest` | The provider fixture satisfies the checked-in GET and create-order Pact interactions |

WireMock and Pact consumer tests are local and deterministic. The integration profile starts a disposable PostgreSQL container and verifies the actual service and Flyway schema. These examples do not prove the behavior of a remote production service.

## Adding useful cases

- Give each test one behavior and a descriptive name.
- Prefer assertions on status and relevant response fields, not complete serialized response strings.
- Use different credentials to distinguish authentication failures (`401`) from permission failures (`403`).
- Retry only idempotent GETs for `500`, `502`, `503`, and `504` responses. Configure a maximum of 1-5 total attempts, including the first request; the exponential delay is bounded by the configured maximum. Timeouts and transport exceptions are not retried, and POST is attempted exactly once.
- For an API contract change, update the OpenAPI schema and consumer/provider Pact examples together.
- Keep test tokens synthetic. Supply any real integration credentials through CI secrets and environment variables, never committed files.

## Running and reviewing

Run `mvn clean verify` from the repository root with Java 17+ and Maven 3.9+. Inspect Surefire reports under `target/surefire-reports/`; inspect the generated consumer Pact under `target/pacts/`. GitHub Actions attaches Surefire reports as the `test-reports` artifact even after a failure. The provider verification reads the checked-in example under `src/test/resources/pacts/`.

See [Configuration and security](CONFIGURATION_AND_SECURITY.md) for runtime settings and [Pact workflow and troubleshooting](PACT_AND_TROUBLESHOOTING.md) for contract-specific guidance.
