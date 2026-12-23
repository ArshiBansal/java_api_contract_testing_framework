# Pact workflow and troubleshooting

## How the Pact examples fit together

There are two complementary examples:

1. `OrdersConsumerPactTest` describes the consumer's expected `GET /api/v1/orders/1001` and `POST /api/v1/orders` interactions in Pact DSL. JUnit runs each consumer call against Pact's local mock server.
2. The consumer test writes a generated Pact beneath `target/pacts/` (the output directory is configured in `pom.xml`).
3. `OrdersProviderPactTest` loads the representative Pact resource under `src/test/resources/pacts/` and verifies the GET and create-order interactions against `LocalOrdersProvider`, an in-process JDK HTTP server.

The checked-in JSON Pact makes the provider verification reproducible from a clean checkout. Keep its provider/consumer names, interactions, requests, responses, and provider states consistent with `OrdersConsumerPactTest`. If an example interaction changes, update the DSL and checked-in fixture together.

Run the examples independently:

```powershell
mvn test -Dtest=OrdersConsumerPactTest
mvn test -Dtest=OrdersProviderPactTest
```

The generated contract is build output and is not committed by default. Review it under `target/pacts/` when changing the consumer interaction. This repository does not publish to a Pact Broker or run a real provider service.

## Troubleshooting

### `mvn` is not recognized or Maven cannot run

Install/configure a JDK and Maven on your own machine according to your organization's process, then confirm `java -version` and `mvn -version`. This repository intentionally has no Maven wrapper and does not install tooling.

### Maven cannot resolve dependencies

The first Maven run needs access to the repositories configured for your Maven installation. Check your network/proxy and Maven settings. The project does not vendor dependencies.

### Port already in use

The WireMock and Pact provider fixtures bind to ephemeral ports. If the OS cannot allocate one, stop the process holding local ports or rerun after it exits. The configured API base URL is not the port used by the WireMock-backed behavior tests.

### `TestConfig` rejects a setting

Check for an absolute base URL such as `https://api.example.test`, and check that `api.getMaxAttempts`/`API_GET_MAX_ATTEMPTS` is an integer from `1` through `5`. `api.requestTimeoutMillis`/`API_REQUEST_TIMEOUT_MILLIS` must be positive. Backoff values must be non-negative, and the maximum must not be less than the initial delay. A system property overrides the corresponding environment variable.

### Provider verification cannot find a Pact

Confirm `src/test/resources/pacts/Orders Web-Orders API.json` exists and retains the expected `Orders Web` consumer and `Orders API` provider names. Run `mvn test -Dtest=OrdersProviderPactTest` from the repository root so Maven uses the standard test classpath and working directory.

### OpenAPI validation fails

Compare the response emitted by the WireMock mapping in `ApiTestSupport` with `src/test/resources/openapi/orders-api.yaml`. Keep response fields, types, required properties, status codes, and headers consistent. Run `mvn test -Dtest=OpenApiContractTest` for the focused check.

### Inspect test reports

Surefire XML and text reports are generated under `target/surefire-reports/`. In GitHub Actions, download the `test-reports` artifact from the workflow run; it is uploaded even if verification fails and retained for seven days. For a failing test, inspect its report and the Maven output for the first assertion or setup error. `target/` is generated output and is excluded from Git.
