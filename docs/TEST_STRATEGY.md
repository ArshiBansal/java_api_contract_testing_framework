# Test strategy

## Test layers

| Layer | Example | What it checks |
|---|---|---|
| API behavior | `OrderApiTest` / `OrdersApiClientTest` | Success, authentication/authorization, validation, not-found responses, transient GET retries, bounded backoff, exhausted attempts, non-retryable statuses, timeout behavior, and single-attempt POST |
| Schema contract | `OpenApiContractTest` | Successful and representative error responses conform to the OpenAPI definition |
| Client configuration | `TestConfigTest` | System-property settings, invalid retry counts, attempt bounds, and backwards-compatible construction |
| Consumer contract | `OrdersConsumerPactTest` | GET and create-order expectations work against the Pact mock |
| Provider/integration | `OrdersApiIntegrationIT` / `OrdersProviderPactIT` | Persisted order behavior and checked-in Pact interactions against Spring Boot and PostgreSQL Testcontainers |

WireMock and Pact consumer tests are local and deterministic. The integration profile starts a disposable PostgreSQL container and verifies the actual service and Flyway schema. These examples do not prove the behavior of a remote production service.

## Adding useful cases

- Give each test one behavior and a descriptive name.
- Prefer assertions on status and relevant response fields, not complete serialized response strings.
- Use different credentials to distinguish authentication failures (`401`) from permission failures (`403`).
- Retry only idempotent GETs for `500`, `502`, `503`, and `504` responses. The configured 1-5 attempt count includes the initial request; exponential delay is bounded by the configured maximum. Timeouts/transport exceptions are not retried, and POST is attempted exactly once.
- For an API contract change, update the OpenAPI schema and consumer/provider Pact examples together.
- Keep test tokens synthetic. Supply any real integration credentials through CI secrets and environment variables, never committed files.

## Running and reviewing

Run `mvn test` for fast deterministic tests. Run `mvn clean verify -Pintegration-tests` for the full suite; Docker must be available for the PostgreSQL Testcontainer. Surefire reports are under `target/surefire-reports/`, Failsafe reports under `target/failsafe-reports/`, and generated consumer Pact files under `target/pacts/`. GitHub Actions uploads both test-report directories as the `test-reports` artifact even after a failure.

The CI matrix runs on Java 17 and 21. It checks patch whitespace with `git diff --check`, runs Checkstyle against production and test Java sources, then executes the full integration profile. Checkstyle rules are in `config/checkstyle/checkstyle.xml`; run `mvn checkstyle:check` locally to check them.

See [Configuration and security](CONFIGURATION_AND_SECURITY.md) for runtime settings and [Pact workflow and troubleshooting](PACT_AND_TROUBLESHOOTING.md) for contract-specific guidance.
