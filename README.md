# Java API Contract Testing Framework

A Java 17/Maven learning project with a small Spring Boot orders API backed by PostgreSQL and a set of focused API-contract tests. The project keeps quick, deterministic WireMock tests and adds database-backed integration and provider-contract verification with Testcontainers.

## What it demonstrates

- A real REST API with validation, simple role-based demo tokens, Spring Data JPA persistence, and Flyway schema migrations.
- REST Assured API behavior checks against WireMock, including authentication (`401`), authorization (`403`), validation (`400`), not-found (`404`), and bounded retries.
- OpenAPI response validation and Pact consumer/provider contracts. Provider Pact verification runs against the Spring Boot application and PostgreSQL, not a stand-in server.
- Testcontainers-backed persistence checks, Docker Compose for running the API with PostgreSQL, and a GitHub Actions verification workflow.

This is a focused educational MVP, not a production service. Its example token values and database credentials are synthetic; its demo order pricing and authorization are intentionally simple.

## Prerequisites

- JDK 17 or newer.
- Maven 3.9 or newer.
- Docker only for the integration-test profile or Docker Compose workflow below.

Nothing is installed by the project. Open `jav_api_contract_testing_framework.code-workspace` (or this repository folder) in VS Code to inspect and edit the complete source, tests, documentation, and configuration; generated `target/` output is hidden from the Explorer and search. Java extensions are optional. There is no Maven wrapper.

## Test

The quick suite runs only the local WireMock, OpenAPI, client/configuration, and Pact consumer checks; it does not need Docker:

```powershell
mvn test
```

Run the full suite, including Testcontainers-backed API persistence tests and Pact provider verification:

```powershell
mvn clean verify -Pintegration-tests
```

The integration profile requires Docker to be available because it starts a disposable PostgreSQL container. GitHub Actions runs this full verification command and uploads Surefire/Failsafe reports as the `test-reports` artifact, including when a test fails.

The CI workflow runs the style and whitespace checks plus the full test suite on Java 17 and 21. Check Java style locally with `mvn checkstyle:check`; violations fail the build.

## Run the API and PostgreSQL locally

Build and start the API and database with Docker Compose:

```powershell
docker compose up --build
```

The API is available at `http://localhost:8089`. Example requests using the synthetic demo tokens:

```powershell
curl.exe -H "Authorization: Bearer demo-reader-token" http://localhost:8089/api/v1/orders/1001
curl.exe -X POST http://localhost:8089/api/v1/orders `
  -H "Authorization: Bearer demo-admin-token" `
  -H "Content-Type: application/json" `
  -d '{"sku":"BOOK-1","quantity":2}'
```

The database volume persists local data between container restarts. Stop the services with `docker compose down`. These credentials are for this local example only; do not use them in a real environment.

## Test client configuration

System properties take precedence over matching environment variables. Behavior tests replace the configured URL with WireMock's ephemeral local URL to remain deterministic.

| Setting | System property | Environment variable | Default |
|---|---|---|---|
| Environment label | `test.environment` | — | `local` |
| API base URL | `api.baseUrl` | `API_BASE_URL` | `http://localhost:8089` |
| Maximum total GET attempts | `api.getMaxAttempts` | `API_GET_MAX_ATTEMPTS` | `3` (allowed: `1`-`5`) |
| Connect/read timeout (milliseconds) | `api.requestTimeoutMillis` | `API_REQUEST_TIMEOUT_MILLIS` | `2000` |
| Initial GET retry backoff (milliseconds) | `api.getRetryInitialBackoffMillis` | `API_GET_RETRY_INITIAL_BACKOFF_MILLIS` | `100` |
| Maximum GET retry backoff (milliseconds) | `api.getRetryMaxBackoffMillis` | `API_GET_RETRY_MAX_BACKOFF_MILLIS` | `1000` |

Only idempotent GET calls retry `500`, `502`, `503`, or `504` responses, with bounded exponential delay. POST is sent once. Timeouts and other transport exceptions are not retried. See [Configuration and security](docs/CONFIGURATION_AND_SECURITY.md) for validation and safe-use details.

## Project map

```text
.
├── .github/workflows/ci.yml                         # Maven verification, including integration profile
├── config/checkstyle/checkstyle.xml                 # Java import, braces, and whitespace rules
├── docs/                                             # Architecture, test, Pact, configuration guides
├── src/main/java/com/example/apicontract/
│   ├── api/                                          # Spring MVC routes and API error mapping
│   ├── client/                                       # Reusable REST Assured client
│   ├── config/                                       # Test client configuration
│   ├── model/                                        # API request/response records
│   ├── persistence/                                  # JPA entity and repository
│   └── service/                                      # Order business operations
├── src/main/resources/
│   ├── application.properties                       # Local defaults and environment overrides
│   └── db/migration/V1__create_orders.sql            # Flyway schema
├── src/test/java/com/example/apicontract/
│   ├── api/                                          # WireMock and OpenAPI tests
│   ├── client/                                       # Retry behavior tests
│   ├── config/                                       # Client configuration tests
│   └── contract/                                     # Pact consumer and provider tests
├── src/test/resources/
│   ├── openapi/orders-api.yaml                       # OpenAPI 3 contract
│   └── pacts/                                        # Checked-in provider contract
├── Dockerfile                                        # Container build for the API
├── docker-compose.yml                                # API and PostgreSQL local stack
├── jav_api_contract_testing_framework.code-workspace # VS Code workspace for the complete project
└── pom.xml                                            # Java, dependencies, style check, and test profiles
```

## Further reading

- [Architecture](docs/ARCHITECTURE.md)
- [Test strategy](docs/TEST_STRATEGY.md)
- [Configuration and security](docs/CONFIGURATION_AND_SECURITY.md)
- [Pact workflow and troubleshooting](docs/PACT_AND_TROUBLESHOOTING.md)
