# Java API Contract Testing Framework

<p align="center">
  <img src="docs/assets/readme-typing.svg" alt="Animated title: Contracts for Java APIs" width="100%" />
</p>

<p align="center">
  <strong>Test-driven examples for REST API behavior, schemas, and consumer/provider contracts.</strong>
</p>

> [!NOTE]
> A compact Java 17 and Spring Boot learning project: deterministic local tests by default, with Docker-backed integration tests when needed.

> “A passing local test verifies the example fixtures and test wiring — not a remote service or production deployment.”

## ✨ Project overview

This repository contains a small orders API backed by PostgreSQL and a focused test suite for API and contract behavior.

<p align="center">
  <img src="docs/assets/project-overview.svg" alt="Contract tests exercise a Spring Boot orders API, which persists data in PostgreSQL; Maven, JaCoCo, and PIT provide verification reports." width="100%" />
</p>

| Area | What it demonstrates |
|---|---|
| API behavior | Positive and negative cases, including `401`, `403`, `400`, and `404` responses. |
| Resilient client | Bounded exponential retries for selected transient GET responses; POST is sent once. |
| API contracts | OpenAPI response validation and Pact consumer/provider verification. |
| Persistence | PostgreSQL, Spring Data JPA, and Flyway migrations. |
| Test tooling | WireMock, JUnit, Testcontainers, JaCoCo coverage, and opt-in PIT mutation testing. |

## 🧰 Prerequisites

| Tool | Required for |
|---|---|
| **JDK 17+** | Building and testing the project. |
| **Maven 3.9+** | Running the build; the repository does not include a Maven wrapper. |
| **Docker** | Only the integration-test profile and Docker Compose API/database stack. |

Nothing is installed by this project. Open `jav_api_contract_testing_framework.code-workspace` or this folder in VS Code to inspect and edit the source, tests, docs, and configuration. Java extensions are optional.

> [!TIP]
> <ins>Start without Docker:</ins> the default `mvn test` suite uses local fixtures and does not require the database container.

## 🚀 Run the tests

### Fast, local test suite

```powershell
mvn test
```

Runs the local WireMock, OpenAPI, client/configuration, and Pact consumer tests. It does not require Docker.

### Full integration suite

```powershell
mvn clean verify -Pintegration-tests
```

Runs the default tests plus PostgreSQL-backed API persistence tests and Pact provider verification. **Docker is required.**

| Test layer | Example | Scope |
|---|---|---|
| API behavior | `OrderApiTest`, `OrdersApiClientTest` | HTTP behavior, status handling, retry/backoff rules. |
| Schema | `OpenApiContractTest` | Responses checked against the OpenAPI definition. |
| Configuration | `TestConfigTest` | Configuration parsing, validation, and bounds. |
| Consumer contract | `OrdersConsumerPactTest` | Consumer interactions against Pact's local mock server. |
| Provider contract | `OrdersProviderPactIT` | Checked-in Pact verified against the Spring Boot API. |
| Database integration | `OrdersApiIntegrationIT` | Persistence with PostgreSQL and Flyway using Testcontainers. |

For the focused provider Pact test:

```powershell
mvn verify -Pintegration-tests -Dit.test=OrdersProviderPactIT
```

Tests use local fixtures and do not call a third-party API. Maven writes Surefire reports under `target/surefire-reports/` and Failsafe reports under `target/failsafe-reports/`.

## 📊 Coverage and mutation testing

JaCoCo instruments tests and creates an HTML coverage report during Maven's `verify` phase:

```powershell
mvn clean verify
```

Open `target/site/jacoco/index.html`. To collect integration-test coverage as well, run `mvn clean verify -Pintegration-tests`. GitHub Actions uploads the JaCoCo report with the test reports as the `test-reports` artifact.

PIT is **opt-in** so the regular test suite stays quick. It targets the retry client and configuration class with their focused tests:

```powershell
mvn -Pmutation-testing test-compile org.pitest:pitest-maven:mutationCoverage
```

Open `target/pit-reports/index.html`. No mutation-score threshold is enforced.

## ⚙️ Configure the test client

System properties take precedence over matching environment variables.

| Setting | System property | Environment variable | Default |
|---|---|---|---|
| Environment label | `test.environment` | — | `local` |
| API base URL | `api.baseUrl` | `API_BASE_URL` | `http://localhost:8089` |
| Maximum total GET attempts | `api.getMaxAttempts` | `API_GET_MAX_ATTEMPTS` | `3` (allowed: `1`–`5`) |
| Connect/read timeout (milliseconds) | `api.requestTimeoutMillis` | `API_REQUEST_TIMEOUT_MILLIS` | `2000` |
| Initial GET retry backoff (milliseconds) | `api.getRetryInitialBackoffMillis` | `API_GET_RETRY_INITIAL_BACKOFF_MILLIS` | `100` |
| Maximum GET retry backoff (milliseconds) | `api.getRetryMaxBackoffMillis` | `API_GET_RETRY_MAX_BACKOFF_MILLIS` | `1000` |

Example:

```powershell
mvn test -Dtest.environment=staging -Dapi.baseUrl=https://api.example.test `
  -Dapi.getMaxAttempts=2 -Dapi.requestTimeoutMillis=1500 `
  -Dapi.getRetryInitialBackoffMillis=100 -Dapi.getRetryMaxBackoffMillis=500
```

`ApiTestSupport` replaces the configured URL with WireMock's ephemeral local URL during behavior tests. Only idempotent GET calls retry `500`, `502`, `503`, or `504` responses; timeouts and transport exceptions are not retried. Avoid ~~retrying POST requests~~ because a retry could duplicate side effects.

## 🐳 Run the API locally

Build and start the API and PostgreSQL database with Docker Compose:

```powershell
docker compose up --build
```

In another terminal, try a read request:

```powershell
curl.exe -H "Authorization: Bearer demo-reader-token" `
  http://localhost:8089/api/v1/orders/1001
```

Create an order:

```powershell
curl.exe -X POST http://localhost:8089/api/v1/orders `
  -H "Authorization: Bearer demo-admin-token" `
  -H "Content-Type: application/json" `
  -d '{"sku":"BOOK-1","quantity":2}'
```

Stop the services with `docker compose down`. The named database volume preserves local data between container restarts.

> [!CAUTION]
> `demo-reader-token`, `demo-admin-token`, and Compose database credentials are **public synthetic examples only**. Never reuse them in a real environment or commit real secrets.

## 🗂️ Project map

| Path | Contents |
|---|---|
| `src/main/java/com/example/apicontract/` | Spring Boot API, client, configuration, models, persistence, and service. |
| `src/test/java/com/example/apicontract/` | API, configuration, client, and Pact tests. |
| `src/test/resources/openapi/` | OpenAPI contract. |
| `src/test/resources/pacts/` | Checked-in provider/consumer Pact example. |
| `docs/` | Architecture, test strategy, configuration/security, and Pact guidance. |
| `.github/workflows/ci.yml` | GitHub Actions checks on Java 17 and 21; uploads test and JaCoCo reports. |

## 📚 Further reading

- [Architecture](docs/ARCHITECTURE.md)
- [Test strategy](docs/TEST_STRATEGY.md)
- [Configuration and security](docs/CONFIGURATION_AND_SECURITY.md)
- [Pact workflow and troubleshooting](docs/PACT_AND_TROUBLESHOOTING.md)

<p align="center"><em>Built to make API contracts visible, testable, and repeatable.</em></p>
