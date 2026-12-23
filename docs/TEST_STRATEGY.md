# Test Strategy

> [!NOTE]
> A passing local test verifies the project's fixtures and test wiring. It does **not** establish that a remote production API or deployment behaves the same way.

## Test layers

| Layer | Example | Scope |
|---|---|---|
| API behavior | `OrderApiTest`, `OrdersApiClientTest` | Success and error responses, authentication/authorization, validation, GET retry policy, bounded backoff, timeout behavior, and single-attempt POST. |
| Schema contract | `OpenApiContractTest` | Validates successful and relevant error responses against the OpenAPI definition. |
| Configuration | `TestConfigTest` | Checks configuration parsing, validation, attempt bounds, and backwards-compatible construction. |
| Consumer contract | `OrdersConsumerPactTest` | Exercises GET and create-order expectations against Pact's local mock server. |
| Provider contract | `OrdersProviderPactIT` | Verifies the Spring Boot provider against the checked-in Pact in the integration-test profile. |
| Database integration | `OrdersApiIntegrationIT` | Checks API persistence behavior with PostgreSQL and Flyway in a Testcontainers environment. |

WireMock and Pact consumer tests are local and deterministic. The integration profile starts a disposable PostgreSQL container and verifies the service and Flyway schema; it requires Docker.

## Run and review tests

Run the default test suite without the Docker-backed integration profile:

```powershell
mvn test
```

Run the full suite, including database and provider integration tests:

```powershell
mvn clean verify -Pintegration-tests
```

The project targets Java 17 or newer and Maven 3.9 or newer. Inspect Surefire output under `target/surefire-reports/`, Failsafe output under `target/failsafe-reports/`, and generated consumer contracts under `target/pacts/`. GitHub Actions uploads test reports and the JaCoCo report as the `test-reports` artifact.

## Coverage and mutation analysis

JaCoCo creates an HTML coverage report in Maven's `verify` phase:

```powershell
mvn clean verify
```

Open `target/site/jacoco/index.html`. To include Docker-backed integration coverage, use `mvn clean verify -Pintegration-tests`.

PIT mutation testing is opt-in and limited to `OrdersApiClient` and `TestConfig`, using their focused unit tests:

```powershell
mvn -Pmutation-testing test-compile org.pitest:pitest-maven:mutationCoverage
```

Open `target/pit-reports/index.html`. No mutation-score threshold is enforced.

## Add useful cases

- Give each test one behavior and a descriptive name.
- Prefer assertions on status and relevant response fields over complete serialized response strings.
- Use different credentials to distinguish authentication failures (`401`) from permission failures (`403`).
- Retry only idempotent GETs for `500`, `502`, `503`, and `504` responses. Configure 1–5 total attempts, including the first request; bound the exponential delay. Timeouts and transport exceptions are not retried.
- Avoid ~~adding retries to POST~~; the client sends POST requests exactly once to prevent duplicate side effects.
- For an API contract change, update the OpenAPI schema and consumer/provider Pact examples together.
- Keep test tokens synthetic. Supply any real integration credentials through CI secrets and environment variables, never committed files.

See [Configuration and security](CONFIGURATION_AND_SECURITY.md) for runtime settings and [Pact workflow and troubleshooting](PACT_AND_TROUBLESHOOTING.md) for contract-specific guidance.
