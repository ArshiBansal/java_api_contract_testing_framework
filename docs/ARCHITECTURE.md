# Architecture

## Request path

```text
JUnit 5 test
    -> OrdersApiClient
        -> REST Assured request specification
            -> local WireMock fixture (API tests)
            -> Pact mock server (consumer test)
```

The API tests own a dynamic-port WireMock server per test class. Shared setup resets and re-registers the small set of deterministic route mappings before each test. The tests use synthetic bearer tokens and validate observable HTTP responses rather than calling an external service.

`TestConfig` reads the environment label, base URL, maximum GET attempts, request timeout, and bounded retry-backoff settings from system properties/environment variables. System properties take precedence. `OrdersApiClient` accepts this configuration and centralizes common JSON headers, API paths, connection/read timeouts, and retry behavior, keeping test cases focused on behavior.

The client retries only `GET /orders/{orderId}` responses with status `500`, `502`, `503`, or `504`. The configured count includes the initial attempt and is capped at five. Delays grow exponentially from the initial backoff to its configured maximum. Other responses are returned immediately; POST is never retried. Connection/read timeout and other transport exceptions are not retried. See [Configuration and security](CONFIGURATION_AND_SECURITY.md) for setting names and safe-use notes.

## Contract checks

- `OpenApiContractTest` attaches the OpenAPI validator to a real REST Assured request. The schema is kept in `src/test/resources/openapi/orders-api.yaml`.
- `OrdersConsumerPactTest` describes GET and create-order interactions and exercises them against Pact's mock server.
- `OrdersProviderPactTest` verifies the checked-in sample GET and POST Pact interactions against `LocalOrdersProvider`, a minimal JDK HTTP server fixture. The fixture exists only to make the provider example reproducible; it is not an application server.

The checked-in Pact fixture and consumer DSL represent the same GET and create-order requests and responses. Review both when changing a demonstrated interaction.

For the generation/verification sequence and local Pact troubleshooting, see [Pact workflow and troubleshooting](PACT_AND_TROUBLESHOOTING.md).

## Extending the framework

1. Add API behavior through `OrdersApiClient` or a focused client for a new resource.
2. Keep reusable request/response data in `model`.
3. Add deterministic local mappings and focused cases for success and failure behavior.
4. Update the OpenAPI definition and Pact interactions when the contract changes.
5. Keep real environment credentials outside source control and provide them through a secure CI secret or local environment variable when needed.
