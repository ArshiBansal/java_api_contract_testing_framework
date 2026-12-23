# System Architecture

> [!NOTE]
> This repository is a **learning example** of API and contract testing. Its demo tokens and sample data are synthetic; they are not an identity system or production service.

## Request lifecycle

```text
HTTP request
    -> OrdersController (demo bearer-token authorization and input validation)
        -> OrderService (demo price calculation)
            -> OrderRepository (Spring Data JPA)
                -> PostgreSQL (schema managed by Flyway)
```

| Component | Responsibility |
|---|---|
| `OrdersController` | Exposes the orders API, validates input, and applies the example token checks. |
| `OrderService` | Applies the sample order and price-calculation behavior. |
| `OrderRepository` | Persists and retrieves orders through Spring Data JPA. |
| Flyway | Creates and evolves the PostgreSQL schema through versioned migrations. |
| `OrdersApiClient` | Centralizes test requests, JSON headers, timeouts, and bounded GET retries. |
| `TestConfig` | Loads and validates test environment and request settings. |

The API supports `GET /api/v1/orders/{orderId}` for reader tokens and `POST /api/v1/orders` for administrator tokens. A created item is persisted in PostgreSQL; the sample uses a fixed USD unit price so tests can assert predictable totals.

## Client configuration and retry policy

`TestConfig` reads the environment label, base URL, maximum GET attempts, request timeout, and bounded retry-backoff settings from system properties or environment variables. **System properties take precedence.** See [Configuration and security](CONFIGURATION_AND_SECURITY.md) for names, validation rules, and safe-use guidance.

| Request | Retry behavior |
|---|---|
| `GET /orders/{orderId}` returning `500`, `502`, `503`, or `504` | Retried within the configured attempt limit, capped at five total attempts. Backoff grows exponentially up to the configured maximum. |
| GET returning any other response | Returned immediately. |
| `POST /orders` | Sent once; retrying could duplicate a side effect. |
| Timeout or other transport exception | Propagated without retry. |

> [!IMPORTANT]
> **Only the listed transient GET responses are retried.** Avoid ~~retrying POST requests~~; the client deliberately sends a POST exactly once.

## Contract verification

| Test | Contract or fixture | What it verifies |
|---|---|---|
| `OpenApiContractTest` | `src/test/resources/openapi/orders-api.yaml` | Validates API responses against the OpenAPI definition. |
| `OrdersConsumerPactTest` | Pact DSL and local Pact mock server | Exercises the consumer's GET and create-order expectations. |
| `OrdersProviderPactIT` | Checked-in Pact and Spring Boot provider | Verifies provider interactions in the Docker-backed integration profile. |

The checked-in Pact fixture and consumer DSL represent the same GET and create-order interactions. **Update both when changing a demonstrated interaction.** For Maven commands and Pact troubleshooting, see [Pact workflow and troubleshooting](PACT_AND_TROUBLESHOOTING.md).

## Extending the project

1. Add focused API behavior through the controller/service and keep persistence behind the repository.
2. Add Flyway migrations for schema changes; do not rely on Hibernate auto-DDL.
3. Keep deterministic WireMock tests for quick feedback and add Testcontainers coverage for database behavior.
4. Update the OpenAPI definition and both Pact representations when the contract changes.
5. Keep real environment credentials outside source control and inject them through an approved secret mechanism.

<ins>Scope boundary:</ins> a passing local test verifies the fixtures and test wiring, not a remote API or deployment.
