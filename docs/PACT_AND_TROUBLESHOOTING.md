# Pact workflow and troubleshooting

## Consumer and provider examples

1. `OrdersConsumerPactTest` describes the consumer's expected GET and create-order interactions in Pact DSL and exercises each against Pact's local mock server.
2. The consumer test writes generated Pact files beneath `target/pacts/` (the output directory is configured in `pom.xml`).
3. `OrdersProviderPactIT` loads the checked-in Pact under `src/test/resources/pacts/` and verifies it against the actual Spring Boot API. Provider states seed or clear the PostgreSQL Testcontainer database so interactions stay repeatable.

1. `OrdersConsumerPactTest` describes the consumer's expected `GET /api/v1/orders/1001` and `POST /api/v1/orders` interactions in Pact DSL. JUnit runs each consumer call against Pact's local mock server.
2. The consumer test writes a generated Pact beneath `target/pacts/` (the output directory is configured in `pom.xml`).
3. `OrdersProviderPactTest` loads the representative Pact resource under `src/test/resources/pacts/` and verifies the GET and create-order interactions against `LocalOrdersProvider`, an in-process JDK HTTP server.

The checked-in JSON Pact makes the provider verification reproducible from a clean checkout. Keep its provider/consumer names, interactions, requests, responses, and provider states consistent with `OrdersConsumerPactTest`. If an example interaction changes, update the DSL and checked-in fixture together.

The default workflow is self-contained: it verifies the checked-in provider Pact and does not require a Broker or credentials. To connect an approved Broker, add a separate publishing/verification stage that uses generated consumer contracts from `target/pacts/` and supplies the Broker URL, token, consumer version, and branch through protected CI configuration. Keep that stage conditional so ordinary pull requests remain runnable without Broker secrets. This repository does not include Broker coordinates or credentials.

Run the fast consumer example without Docker:

```powershell
mvn test -Dtest=OrdersConsumerPactTest
```

Run provider verification against the real service and PostgreSQL Testcontainer:

```powershell
mvn verify -Pintegration-tests -Dit.test=OrdersProviderPactIT
```

The provider test requires Docker. The full integration profile also runs its database persistence checks:

```powershell
mvn clean verify -Pintegration-tests
```

## Troubleshooting

### `mvn` is not recognized or Maven cannot run

This repository intentionally has no Maven wrapper and does not install tooling. Configure a JDK and Maven on your own machine according to your organization's process, then confirm `java -version` and `mvn -version`.

### Maven cannot resolve dependencies

The first Maven run needs access to the repositories configured for your Maven installation. Check your network/proxy and Maven settings. The project does not vendor dependencies.

### Port already in use

The WireMock tests and Spring Boot provider bind to ephemeral ports. The API's configured base URL and Compose port are not used by the WireMock-backed behavior tests.

### `TestConfig` rejects a setting

Check for an absolute base URL such as `https://api.example.test`, and check that `api.getMaxAttempts`/`API_GET_MAX_ATTEMPTS` is an integer from `1` through `5`. `api.requestTimeoutMillis`/`API_REQUEST_TIMEOUT_MILLIS` must be positive. Backoff values must be non-negative, and the maximum must not be less than the initial delay. A system property overrides the corresponding environment variable.

### Provider verification cannot find a Pact or start

Confirm `src/test/resources/pacts/Orders Web-Orders API.json` exists and retains the expected provider and consumer names. Provider verification runs from the integration-test profile and requires Docker for PostgreSQL. Check the first error under `target/failsafe-reports/`; the test starts its own service on a random port and does not need Compose running.

### OpenAPI validation fails

Compare the response emitted by `ApiTestSupport` with `src/test/resources/openapi/orders-api.yaml`. Keep response fields, types, required properties, status codes, and headers consistent. Run `mvn test -Dtest=OpenApiContractTest` for the focused check.

### Inspect test reports

Surefire XML and text reports are generated under `target/surefire-reports/`. In GitHub Actions, download the `test-reports` artifact from the workflow run; it is uploaded even if verification fails and retained for seven days. For a failing test, inspect its report and the Maven output for the first assertion or setup error. `target/` is generated output and is excluded from Git.
