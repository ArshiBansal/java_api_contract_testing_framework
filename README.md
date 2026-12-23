# Java API Contract Testing Framework

A Java 17 and Maven example project for testing a small orders API at several levels: REST behavior, OpenAPI schema validation, and consumer/provider contracts with Pact. API behavior tests use a local WireMock server; the provider contract test uses a small JDK HTTP server. The examples are intended to be runnable without a third-party API or real credentials.

## What this project demonstrates

- A reusable REST Assured client with shared JSON request defaults.
- Positive and negative API checks, including authentication (`401`), authorization (`403`), validation (`400`), and not-found (`404`) examples.
- Bounded exponential retries for idempotent GET calls only: HTTP `500`, `502`, `503`, and `504` responses can be retried up to a configurable total-attempt limit. POST is never retried.
- Configurable connect/read request timeouts and retry backoff bounds.
- OpenAPI 3 validation against a checked-in API definition.
- Pact consumer interaction generation and provider verification.
- Deterministic local fixtures, environment configuration, and a GitHub Actions Maven verification workflow.

## Prerequisites

- JDK 17 or newer (`java -version`).
- Maven 3.9 or newer (`mvn -version`).
- Network access the first time Maven resolves dependencies declared in `pom.xml`.

There is no Maven wrapper in this repository. No JDK, Maven, or project dependency is installed by the project itself. Open the repository folder in VS Code to inspect and edit all source, fixtures, and docs; Java/Maven extensions are optional.

## Run the checks

Run from the repository root:

```powershell
mvn clean verify
```

Run one test class at a time:

```powershell
mvn test -Dtest=OrderApiTest
mvn test -Dtest=OpenApiContractTest
mvn test -Dtest=OrdersApiClientTest
mvn test -Dtest=TestConfigTest
mvn test -Dtest=OrdersConsumerPactTest
mvn test -Dtest=OrdersProviderPactTest
```

The tests start local services on available ports and do not call a third-party API. Maven writes compiled files and Surefire reports under `target/surefire-reports/` (ignored by Git). GitHub Actions uploads those reports as the `test-reports` artifact, including when tests fail. The consumer example writes a generated Pact under `target/pacts/`; provider verification reads the checked-in Pact resource described in [Pact workflow and troubleshooting](docs/PACT_AND_TROUBLESHOOTING.md).

## Configuration at a glance

| Setting | System property (takes precedence) | Environment variable | Default |
|---|---|---|---|
| Environment label | `test.environment` | — | `local` |
| API base URL | `api.baseUrl` | `API_BASE_URL` | `http://localhost:8089` |
| Maximum total GET attempts | `api.getMaxAttempts` | `API_GET_MAX_ATTEMPTS` | `3` (allowed: `1`-`5`) |
| Connect/read timeout (milliseconds) | `api.requestTimeoutMillis` | `API_REQUEST_TIMEOUT_MILLIS` | `2000` |
| Initial GET retry backoff (milliseconds) | `api.getRetryInitialBackoffMillis` | `API_GET_RETRY_INITIAL_BACKOFF_MILLIS` | `100` |
| Maximum GET retry backoff (milliseconds) | `api.getRetryMaxBackoffMillis` | `API_GET_RETRY_MAX_BACKOFF_MILLIS` | `1000` |

For example:

```powershell
mvn test -Dtest.environment=staging -Dapi.baseUrl=https://api.example.test `
  -Dapi.getMaxAttempts=2 -Dapi.requestTimeoutMillis=1500 `
  -Dapi.getRetryInitialBackoffMillis=100 -Dapi.getRetryMaxBackoffMillis=500
```

System properties take precedence over matching environment variables. The API behavior tests deliberately replace the configured base URL with their local WireMock URL. The settings are available for the reusable client when adapting it to another controlled environment. See [Configuration and security](docs/CONFIGURATION_AND_SECURITY.md) for precedence, validation, retry details, and secrets guidance.

## Project map

Every meaningful project file is listed below; generated `target/` output and Git internals are excluded.

```text
.
├── .github/
│   └── workflows/
│       └── ci.yml                                      # Java 17 Maven verification workflow
├── docs/
│   ├── ARCHITECTURE.md                                 # Components and request/contract flows
│   ├── CONFIGURATION_AND_SECURITY.md                   # Settings, retries, and secret handling
│   ├── PACT_AND_TROUBLESHOOTING.md                     # Pact lifecycle and common local issues
│   └── TEST_STRATEGY.md                                # Test layers and adding cases
├── src/
│   ├── main/java/com/example/apicontract/
│   │   ├── client/
│   │   │   └── OrdersApiClient.java                    # Reusable REST Assured API client
│   │   ├── config/
│   │       │   └── TestConfig.java                         # Environment, URL, timeout, and retry config
│   │   └── model/
│   │       ├── CreateOrderRequest.java                 # Create-order DTO
│   │       └── OrderResponse.java                      # Order response DTO
│   └── test/
│       ├── java/com/example/apicontract/
│       │   ├── client/
│       │   │   └── OrdersApiClientTest.java            # Retry backoff boundary cases
│       │   ├── api/
│       │   │   ├── OpenApiContractTest.java            # Runtime OpenAPI response validation
│       │   │   └── OrderApiTest.java                   # API behavior and GET/POST retry cases
│   │       ├── config/
│   │       │   └── TestConfigTest.java                 # Configuration parsing and validation
│       │   ├── contract/
│       │   │   ├── OrdersConsumerPactTest.java         # Consumer interaction and Pact generation
│       │   │   └── OrdersProviderPactTest.java         # Verification of the checked-in Pact
│       │   └── support/
│       │       ├── ApiTestSupport.java                 # WireMock lifecycle and API stubs
│       │       └── LocalOrdersProvider.java            # In-process provider contract fixture
│       └── resources/
│           ├── openapi/
│           │   └── orders-api.yaml                     # OpenAPI 3 contract
│           └── pacts/
│               └── Orders Web-Orders API.json          # Example consumer/provider Pact
├── .gitattributes                                      # Git text normalization
├── .gitignore                                          # Build and IDE output exclusions
├── LICENSE                                             # Project license
├── pom.xml                                             # Java, dependencies, and Maven plugins
└── README.md                                           # Project overview and entry point
```

## Documentation

- [Architecture](docs/ARCHITECTURE.md) — request path, local fixtures, contract checks, and extension points.
- [Test strategy](docs/TEST_STRATEGY.md) — coverage layers and guidance for adding behavior.
- [Configuration and security](docs/CONFIGURATION_AND_SECURITY.md) — property sources, retry semantics, and safe secret handling.
- [Pact workflow and troubleshooting](docs/PACT_AND_TROUBLESHOOTING.md) — consumer/provider contract flow and local diagnostics.

## Scope and limitations

This is a test-framework example, not a production orders service. WireMock and the JDK provider fixture return predetermined responses; they do not implement persistence, real identity verification, authorization policy, or production business logic. A passing local test verifies the example fixture and test wiring, not a remote API or deployment. The bearer tokens are synthetic fixture values. The client does not retry transport exceptions/timeouts or non-listed status codes. See [Configuration and security](docs/CONFIGURATION_AND_SECURITY.md) for timeout and backoff behavior.

## Extending the example

Start with the relevant existing client, test, fixture, and contract files in the tree. Keep behavior deterministic, add one focused test per new behavior, and update the OpenAPI definition and Pact example whenever the demonstrated API contract changes. Use synthetic values in local tests; configure credentials only for a separately controlled integration environment. See the [architecture](docs/ARCHITECTURE.md), [test strategy](docs/TEST_STRATEGY.md), [configuration/security guide](docs/CONFIGURATION_AND_SECURITY.md), and [Pact/troubleshooting guide](docs/PACT_AND_TROUBLESHOOTING.md) before extending those areas.
