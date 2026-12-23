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

The Flyway migration in `src/main/resources/db/migration` owns the schema, and Hibernate validates that schema at startup rather than creating tables implicitly. Local Compose uses a named database volume. Integration tests use an isolated PostgreSQL Testcontainer and a random HTTP port.

## Test request path

```text
JUnit 5 tests
    -> REST Assured
        -> WireMock (fast API behavior and OpenAPI checks)
        -> Pact mock server (consumer contract)
        -> Spring Boot API + PostgreSQL Testcontainer (provider contract/integration)
```

The WireMock suite owns a dynamic-port server per test class and resets its deterministic mappings for each test. It remains fast and independent of Docker. The optional `integration-tests` Maven profile runs `OrdersApiIntegrationIT` and `OrdersProviderPactIT` against the real Spring application and disposable databases.

`TestConfig` reads the environment label, base URL, maximum GET attempts, request timeout, and bounded retry-backoff settings from system properties/environment variables. System properties take precedence. `OrdersApiClient` centralizes JSON headers, API paths, connection/read timeouts, and retry behavior. It retries only `GET /orders/{orderId}` responses with status `500`, `502`, `503`, or `504`; exponential delays are bounded by configuration. POST, transport exceptions, and timeouts are not retried.

## Contract checks

- `OpenApiContractTest` validates representative successful and error responses from deterministic WireMock routes against `src/test/resources/openapi/orders-api.yaml`.
- `OrdersConsumerPactTest` exercises consumer expectations against Pact's mock server.
- `OrdersProviderPactIT` verifies the checked-in Pact against the real Spring Boot provider, with provider states arranged in the Testcontainers PostgreSQL database.

The checked-in Pact fixture and consumer DSL represent the same GET and create-order interactions. Review both when changing a demonstrated interaction.

For the Maven test commands and Pact troubleshooting, see [Pact workflow and troubleshooting](PACT_AND_TROUBLESHOOTING.md).

## Extending the project

1. Add focused API behavior through the controller/service and keep persistence behind the repository.
2. Add Flyway migrations for schema changes; do not rely on Hibernate auto-DDL.
3. Keep deterministic WireMock tests for quick feedback and add Testcontainers coverage for database behavior.
4. Update the OpenAPI definition and both Pact representations when the contract changes.
5. Keep real environment credentials outside source control and inject them through an approved secret mechanism.
