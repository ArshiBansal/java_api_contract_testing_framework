# Architecture

## Application request path

```text
HTTP request
    -> OrdersController (demo bearer-token authorization and input validation)
        -> OrderService (demo price calculation)
            -> OrderRepository (Spring Data JPA)
                -> PostgreSQL (schema managed by Flyway)
```

The application is a small, single-service Spring Boot API. It supports `GET /api/v1/orders/{orderId}` for reader tokens and `POST /api/v1/orders` for administrator tokens. The checked-in demo tokens are synthetic examples, not an identity system. A created item is persisted in PostgreSQL; the sample uses a fixed USD unit price so tests can assert predictable totals.

`TestConfig` reads the environment label, base URL, maximum GET attempts, request timeout, and bounded retry-backoff settings from system properties/environment variables. System properties take precedence. `OrdersApiClient` accepts this configuration and centralizes common JSON headers, API paths, connection/read timeouts, and retry behavior, keeping test cases focused on behavior.

The client retries only `GET /orders/{orderId}` responses with status `500`, `502`, `503`, or `504`. The configured count includes the initial attempt and is capped at five. Delays grow exponentially from the initial backoff to its configured maximum. Other responses are returned immediately; POST is never retried. Connection/read timeout and other transport exceptions are not retried. See [Configuration and security](CONFIGURATION_AND_SECURITY.md) for setting names and safe-use notes.

## Contract checks

- `OpenApiContractTest` attaches the OpenAPI validator to a real REST Assured request. The schema is kept in `src/test/resources/openapi/orders-api.yaml`.
- `OrdersConsumerPactTest` describes GET and create-order interactions and exercises them against Pact's mock server.
- `OrdersProviderPactTest` verifies the checked-in sample GET and POST Pact interactions against `LocalOrdersProvider`, a minimal JDK HTTP server fixture. The fixture exists only to make the provider example reproducible; it is not an application server.

The checked-in Pact fixture and consumer DSL represent the same GET and create-order requests and responses. Review both when changing a demonstrated interaction.

For the Maven test commands and Pact troubleshooting, see [Pact workflow and troubleshooting](PACT_AND_TROUBLESHOOTING.md).

## Extending the project

1. Add focused API behavior through the controller/service and keep persistence behind the repository.
2. Add Flyway migrations for schema changes; do not rely on Hibernate auto-DDL.
3. Keep deterministic WireMock tests for quick feedback and add Testcontainers coverage for database behavior.
4. Update the OpenAPI definition and both Pact representations when the contract changes.
5. Keep real environment credentials outside source control and inject them through an approved secret mechanism.
