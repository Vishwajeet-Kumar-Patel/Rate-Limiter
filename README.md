# Distributed Rate Limiter

A pre-release Java platform for evaluating and enforcing distributed request rate limits.

The project is being developed as six related capabilities:

1. Framework-independent rate-limiter core
2. Redis-backed distributed state
3. Spring Boot starter
4. Management backend
5. Management dashboard
6. Demo and operational tooling

> **Current status:** The core algorithms, Redis adapter, Spring Boot starter, demo application, policy/application/environment/assignment and API-credential management APIs, basic authentication, dashboard workflows for policies, applications, environments, policy assignments, and API credential creation/revocation, local metrics instrumentation, and container/monitoring configuration are implemented. Cross-instance runtime behavior has not been validated end to end. Production policy synchronization, tenant isolation, mature authentication, API-credential runtime authorization, and deployment validation remain incomplete. This is not yet a production-ready release.

## Contents

- [Project overview](#project-overview)
- [Technology stack](#technology-stack)
- [System architecture](#system-architecture)
- [Repository structure](#repository-structure)
- [Rate-limiting algorithms](#rate-limiting-algorithms)
- [Implemented capabilities](#implemented-capabilities)
- [What is not implemented yet](#what-is-not-implemented-yet)
- [Local development](#local-development)
- [Configuration reference](#configuration-reference)
- [API overview](#api-overview)
- [Testing and validation](#testing-and-validation)
- [Design principles](#design-principles)
- [Limitations and roadmap](#limitations-and-roadmap)
- [Project status](#project-status)

## Project Overview

Distributed Rate Limiter is a Java multi-module project for evaluating and enforcing request limits in Spring applications. It provides three layers:

1. A framework-independent library containing the algorithms and request/policy/decision models.
2. A Spring Boot starter that applies limits to annotated methods and uses Redis for shared state when Redis is configured.
3. A separate management platform for storing policies, applications, environments, assignments, and API credentials.

The demo application shows how an application can consume the starter. The management platform is an early control-plane prototype: its records are stored in PostgreSQL, but policy assignments are **not yet published to or enforced by the runtime limiter**.

## Technology Stack

| Area | Technologies |
|---|---|
| Runtime and build | Java 25 (LTS), Maven 3.9+ |
| Backend framework | Spring Boot 3.4.1, Spring Web, AOP, Security, Data JPA, Data Redis |
| Runtime state | Redis 7 and Lua scripts |
| Management persistence | PostgreSQL 16, Flyway |
| Management UI | React 18, TypeScript, Vite |
| Metrics and dashboards | Micrometer, Prometheus, Grafana |
| Testing | JUnit 5, Mockito, Spring Boot Test, Vitest |
| Local orchestration | Docker Compose |

Java 25 is the configured compile and runtime target for the Java modules and Docker images. The project is still pre-release; verify library and framework compatibility in your deployment environment before adopting it.

## System Architecture

```mermaid
flowchart LR
    subgraph Runtime["Request enforcement"]
        Client["Client request"] --> Demo["Demo or consuming Spring app"]
        Demo --> Annotation["@RateLimited method"]
        Annotation --> Starter["Starter and AOP interceptor"]
        Starter --> Resolver["Resolve request key and policy"]
        Resolver --> Core["RateLimiterAlgorithm"]
        Core --> RedisAdapter["RedisRateLimiter"]
        RedisAdapter --> Lua["Atomic Lua script"]
        Lua --> Redis[("Redis shared state")]
        Core -. "Redis is not configured" .-> Local["In-memory algorithm state"]
        Core --> Decision{"Allowed?"}
        Decision -->|"Yes"| Handler["Run application method"]
        Decision -->|"No"| Response["HTTP 429 and rate-limit headers"]
        RedisAdapter -. "Redis error" .-> Failure["Proceed if fail-open; otherwise HTTP 503"]
    end

    subgraph Management["Management platform (separate control plane)"]
        Operator["Operator"] --> UI["React dashboard"]
        UI --> API["Management REST API"]
        API --> Database[("PostgreSQL")]
    end

    subgraph Observability["Metrics"]
        Scrape["Prometheus"] -->|"scrapes"| Apps["Demo and management Actuator endpoints"]
        Grafana["Grafana dashboards"] -->|"queries"| Scrape
    end
```

### Runtime request flow

1. A consuming Spring application adds the starter and marks a method with `@RateLimited`.
2. The AOP interceptor builds a policy from the annotation and resolves a key. The key can be a fixed value or a SpEL expression over method arguments.
3. The core algorithm evaluates the request. When `StringRedisTemplate` is available, auto-configuration selects the Redis adapter; otherwise, the built-in in-memory algorithms are used.
4. The Redis adapter calls one Lua script for the selected algorithm. The script updates the bucket/window state atomically and applies a bounded key expiry.
5. An allowed request proceeds to the application method. A rejected request is mapped to HTTP 429 with rate-limit response headers. If Redis fails, `rate-limiter.fail-open` controls whether the application method proceeds or a 503 is raised.

In-memory mode is local to one application process. It is useful for standalone development, but it does not coordinate limits across multiple instances.

### Management and data boundaries

The dashboard calls the management REST API, which persists management records in PostgreSQL. Flyway manages the database schema. The management API uses HTTP Basic authentication for protected endpoints; registration is provided separately.

The management database and runtime Redis state currently have separate responsibilities. There is no implemented publication or refresh path from saved policies/assignments to running applications, and API credentials are not yet checked on consuming requests. Do not treat the management UI as a live policy control plane.

Prometheus scrapes the demo and management Actuator endpoints. Rate-limit decision counters and evaluation timers are recorded in the application process when a `MeterRegistry` is present. Central runtime analytics and request-history ingestion are not implemented.

## Repository Structure

```text
distributed-rate-limiter/
├── rate-limiter-core/                         # Framework-independent algorithms and models
├── rate-limiter-redis/                        # Redis Lua scripts and distributed adapter
├── rate-limiter-spring-boot-autoconfigure/    # Auto-configuration and AOP integration
├── rate-limiter-spring-boot-starter/          # Consumer-facing starter
├── management-backend/                        # Policy, user, application, and environment APIs
├── management-frontend/                        # React management dashboard
├── demo-application/                          # External-consumer example
├── infra/                                      # Container, Prometheus, and Grafana configuration
├── docker-compose.yml                         # Redis and PostgreSQL services
└── pom.xml                                    # Parent Maven build
```

## Rate-Limiting Algorithms

| Algorithm | State / behavior | Suitable when |
|---|---|---|
| Token Bucket | Tokens refill over time; requests consume tokens. Allows bursts up to bucket capacity. | A steady average rate with short bursts is acceptable. |
| Weighted Sliding Window | Combines current and previous window counters using a boundary weight. It is an approximation, not an exact request log. | A smoother time-window limit is preferred without storing every request timestamp. |
| Leaky Bucket | Tracks accumulated backlog and leaks it at a configured rate. Rejects when capacity is exceeded; it does not queue or asynchronously release requests. | Admission should constrain bursts and approximate a steady processing rate. |

The same `RateLimiterAlgorithm` contract is implemented by in-memory algorithms and the Redis adapter. Policies and requests are validated in the core module. Redis scripts are intended to make each shared-state decision atomic.

## Implemented Capabilities

### Rate-limiter core

- Common `RateLimiterAlgorithm` contract.
- Immutable request, policy, and decision models.
- Token Bucket implementation with:
  - Capacity
  - Refill rate
  - Burst support
  - Retry-after calculation
- Weighted Sliding Window implementation with:
  - Current and previous window counters
  - Boundary weighting
  - Bounded in-memory state
- Leaky Bucket admission-control implementation with:
  - Capacity
  - Leak rate
  - Backlog calculation
  - Overflow rejection
- Input validation for policies and requests.

### Redis implementation

- Atomic Lua scripts for all three algorithms.
- Redis key prefix support.
- Key expiration within the atomic script operation.
- Single Redis script invocation per decision.
- Spring Data Redis adapter.

The sliding-window implementation is a weighted approximation, not an exact request log. The leaky bucket is admission control; it does not queue and asynchronously release requests.

### Choosing a key

The key defines which requests share a quota. Use a stable identifier for the intended scope (for example, a customer or API key identifier). A fixed key shares one quota across every invocation using that annotation. A SpEL key can be used to derive a per-caller key from method arguments. If no key is provided, the method signature is used. Avoid putting secrets or raw credentials in keys; the Redis adapter hashes the composed Redis key.

### Spring Boot starter

- `@RateLimited` annotation.
- Spring Boot auto-configuration.
- AOP interception.
- Custom `RateLimitKeyResolver`.
- Configurable properties:

```yaml
rate-limiter:
  enabled: true
  fail-open: true
  key-prefix: "rl:"
```

- Token Bucket, Sliding Window, and Leaky Bucket annotation configuration.
- HTTP 429 handling with:
  - `Retry-After`
  - `X-RateLimit-Limit`
  - `X-RateLimit-Remaining`
  - `X-RateLimit-Reset`
  - JSON error response
- SpEL-based key extraction from method arguments.
- Fail-open behavior for Redis data-access failures; fail-closed returns HTTP 503.
- Micrometer decision counters and evaluation timers when a `MeterRegistry` is present.
- Redis-backed limiter selection when a `StringRedisTemplate` is available.
- In-memory algorithm fallback for standalone use.

Example:

```java
@GetMapping("/api/orders")
@RateLimited(
    algorithm = AlgorithmType.TOKEN_BUCKET,
    capacity = 100,
    refillRate = 10,
    key = "orders-client"
)
public Map<String, String> orders() {
    return Map.of("status", "allowed");
}
```

Add the starter dependency:

```xml
<dependency>
    <groupId>com.distributedratelimiter</groupId>
    <artifactId>rate-limiter-spring-boot-starter</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

### Demo application

The demo application consumes the starter as an external application would and exposes:

```text
GET /api/limited
```

It is configured for port `8080` and Redis at `localhost:6379`.

### Management backend

The management backend currently includes:

- PostgreSQL persistence.
- Flyway migrations.
- Policy CRUD:

```text
GET    /api/v1/policies
GET    /api/v1/policies/{id}
POST   /api/v1/policies
PUT    /api/v1/policies/{id}
DELETE /api/v1/policies/{id}
```

- Policy algorithms:
  - `TOKEN_BUCKET`
  - `SLIDING_WINDOW`
  - `LEAKY_BUCKET`
- Policy version increments on update/archive.
- Policy archive status.
- User registration:

```text
POST /api/v1/auth/register
```

- BCrypt password hashing.
- Database-backed user lookup.
- HTTP Basic authentication for protected endpoints.
- Application registration:

```text
GET  /api/v1/applications
POST /api/v1/applications
```

- Environment registration:

```text
GET  /api/v1/applications/{id}/environments
POST /api/v1/applications/{id}/environments
```

- API credential management:

```text
GET  /api/v1/applications/{id}/credentials
POST /api/v1/applications/{id}/credentials
POST /api/v1/applications/{id}/credentials/{credentialId}/revoke
```

Credential creation returns the secret only once; the stored value is BCrypt-hashed. **Application credential validation is not yet wired into runtime requests.**

- Policy assignment management:

```text
GET    /api/v1/applications/{applicationId}/assignments
POST   /api/v1/applications/{applicationId}/assignments
DELETE /api/v1/applications/{applicationId}/assignments/{assignmentId}
```

- Assignment validation verifies that the application and policy exist and, when an environment is specified, that it belongs to that application.
- Assignment records include an endpoint pattern and key strategy.
- Role checks distinguish read access from operator/admin writes. Set `INITIAL_ADMIN_EMAIL` and `INITIAL_ADMIN_PASSWORD` to bootstrap an administrator.

### Management dashboard

- React + TypeScript + Vite dashboard.
- In-memory sign-in using the management backend's HTTP Basic API.
- Real API-backed overview, policy list/create/archive, application list/create, and environment management.
- Policy assignment create/list/remove workflows, including endpoint patterns, key strategies, and optional environment scoping.
- Application credential create/list/revoke workflows. A newly generated secret is shown once in the dashboard and is not stored in browser persistence.
- Loading, empty, error, and mutation feedback states.
- API base URL defaults to same-origin `/api/v1`; local Vite development proxies to `localhost:8082`.
- Runtime analytics are explicitly marked unavailable until request metric ingestion is connected.

### Metrics and local containers

- Actuator Prometheus endpoints in the demo and management backend.
- Micrometer rate-limit decision counts and evaluation latency.
- Docker Compose includes Redis, PostgreSQL, demo, management API, dashboard, Prometheus, and Grafana.
- Prometheus and Grafana dashboard/datasource provisioning.
- PostgreSQL, Redis, Prometheus, and Grafana data volumes.

## What Is Not Implemented Yet

The following work is still required before this project should be considered production-ready:

### Runtime and distributed validation

- Testcontainers Redis integration tests.
- Multi-instance application tests sharing Redis state.
- Live HTTP 429 verification against the demo application.
- Redis timeout, connection failure, fail-open, and fail-closed tests.
- Redis Cluster hash-slot validation.
- Exact script-result and retry-after verification for every algorithm.

### Management platform

- Reliable versioned policy publication to Redis and runtime policy refresh/cache invalidation.
- Policy refresh and local cache invalidation.
- Synchronization status and conflict handling.
- API endpoint registration.
- User login/logout and refresh-token or secure session flow.
- Tenant ownership enforcement for users, applications, and policies.
- API credential verification and scoped authorization for consuming applications.

### Observability

- Central aggregation for throughput, allowed/rejected requests, latency, and algorithm metrics.
- Redis health and application instance monitoring.
- Retention-controlled request history.

### Frontend

- Analytics charts backed by real runtime request data.
- Request history.
- Infrastructure monitoring.
- Browser-level Playwright end-to-end flows.

### Delivery and quality

- JMH benchmarks.
- k6 or Gatling load tests.
- JaCoCo coverage thresholds.
- Dependency and CVE scanning.
- Release packaging and Maven publication.
- Release-ready user, operator, and contributor documentation.

## Local Development

### Prerequisites

- JDK 25 (LTS)
- Maven 3.9+
- Docker Desktop with the Linux engine enabled
- Node.js 20+ and npm (only needed to run the dashboard outside Docker)

### Start infrastructure

```powershell
Copy-Item .env.example .env
# Edit .env and set GRAFANA_ADMIN_PASSWORD to a strong local-only value.
docker compose up --build -d
```

This starts:

| Service | Address | Credentials |
|---|---|---|
| Redis | `localhost:6379` | None |
| PostgreSQL | `localhost:5432` | Database/user/password: `rate_limiter` |
| Management API | `localhost:8082` | HTTP Basic |
| Dashboard | `localhost:3000` | Register an account, then sign in |
| Demo API | `localhost:8080` | None |
| Prometheus | `localhost:9090` | None |
| Grafana | `localhost:3001` | `admin` / `GRAFANA_ADMIN_PASSWORD` |

These credentials are for local development only and must be replaced in deployed environments.

To stop the containers while preserving database and monitoring data:

```powershell
docker compose down
```

To also delete the named local data volumes (this deletes the local database and metrics data):

```powershell
docker compose down -v
```

### Build and test

```powershell
mvn verify
```

Build without running tests:

```powershell
mvn -DskipTests package
```

The root Maven project builds the core, Redis adapter, Spring Boot autoconfigure/starter, demo application, and management backend in dependency order.

### Run the demo application

Install the reactor artifacts into your local Maven repository so the demo can resolve the starter modules. Start Redis first, for example with `docker compose up -d redis`, then run:

```powershell
mvn -DskipTests install
mvn -pl demo-application spring-boot:run
```

The demo endpoint is:

```text
http://localhost:8080/api/limited
```

### Run the management backend

Start PostgreSQL first (the full Compose setup above is also an option), then run:

```powershell
mvn -pl management-backend spring-boot:run
```

The management backend listens on port `8082`. Registration is available at `POST /api/v1/auth/register`; new users receive the `OPERATOR` role. To bootstrap an `ADMIN`, configure `INITIAL_ADMIN_EMAIL` and `INITIAL_ADMIN_PASSWORD` before starting Compose. Never use development database credentials or demo passwords in a deployed environment.

### Run the dashboard locally

Start PostgreSQL and the management backend first. The backend must be reachable at `localhost:8082`.

```powershell
npm --prefix management-frontend ci
npm --prefix management-frontend run dev
```

The Vite server proxies `/api` requests to the management backend.

## Configuration Reference

Configuration is supplied through Spring properties and environment variables:

| Setting | Default | Used by | Purpose |
|---|---|---|---|
| `rate-limiter.enabled` | `true` | Starter | Enables the rate-limiter auto-configuration. |
| `rate-limiter.fail-open` | `true` | Starter | On Redis data-access failures, proceed when true; otherwise return a backend-unavailable error (HTTP 503). |
| `rate-limiter.key-prefix` | `rl:` | Starter | Prefix for generated Redis rate-limit keys. |
| `REDIS_HOST` | `localhost` | Demo | Redis hostname. |
| `REDIS_PORT` | `6379` | Demo | Redis port. |
| `DB_URL` | `jdbc:postgresql://localhost:5432/rate_limiter` | Management backend | PostgreSQL JDBC URL. |
| `DB_USERNAME` | `rate_limiter` | Management backend | PostgreSQL username. |
| `DB_PASSWORD` | `rate_limiter` | Management backend | PostgreSQL password. |
| `SERVER_PORT` | `8080` (demo), `8082` (management) | Java apps | HTTP listen port for the selected application. |
| `INITIAL_ADMIN_EMAIL` | unset | Management backend | Optional email for bootstrapping an administrator. |
| `INITIAL_ADMIN_PASSWORD` | unset | Management backend | Optional password for the initial administrator. |
| `GRAFANA_ADMIN_PASSWORD` | required by Compose | Grafana | Local Grafana administrator password. Set in `.env`. |

Use environment variables or a local, untracked `.env` file for credentials. Do not commit real passwords or production secrets.
The demo overrides the starter's default Redis key prefix with `demo:rl:`.

## API Overview

The demo application exposes `GET /api/limited` on port 8080.

The management API listens on port 8082. Its current routes include:

| Resource | Routes |
|---|---|
| Authentication | `POST /api/v1/auth/register` |
| Policies | `GET/POST /api/v1/policies`, `GET/PUT/DELETE /api/v1/policies/{id}` |
| Applications | `GET/POST /api/v1/applications` |
| Environments | `GET/POST /api/v1/applications/{id}/environments` |
| Assignments | `GET/POST /api/v1/applications/{applicationId}/assignments`, `DELETE /api/v1/applications/{applicationId}/assignments/{assignmentId}` |
| API credentials | `GET/POST /api/v1/applications/{id}/credentials`, `POST /api/v1/applications/{id}/credentials/{credentialId}/revoke` |
| Health and metrics | `/actuator/health`, `/actuator/metrics`, `/actuator/prometheus` |

Protected management endpoints use HTTP Basic authentication. Registration creates an operator account; an initial administrator can be bootstrapped with `INITIAL_ADMIN_EMAIL` and `INITIAL_ADMIN_PASSWORD`. Newly created API credential secrets are returned once and stored as BCrypt hashes, but those credentials are not currently used to authorize runtime requests.

## Testing and Validation

The current tests cover:

- Core algorithm calculations and validation.
- Policy service duplicate-name and archive behavior.
- Authentication password validation.
- Application and environment validation.
- Spring HTTP 429 response handling.
- SpEL argument key extraction.
- Redis adapter key hashing, TTL calculation, and script-result mapping.
- Fail-open/fail-closed behavior when Redis is unavailable.
- Credential generation and hash-at-rest behavior.
- Frontend sign-in, policy assignment and credential workflows, TypeScript production build, and dependency audit.
- Compilation of all Maven modules.

Run Java verification and frontend checks from the repository root:

```powershell
mvn verify
npm --prefix management-frontend test
npm --prefix management-frontend run build
npm --prefix management-frontend audit
```

Docker image builds and Compose-based integration require a running Docker engine. Browser tests can run against a separately started backend and database; this local validation used an isolated PostgreSQL instance and a local Redis service. The configured CI workflow runs the Maven reactor tests, frontend checks, and Docker Compose configuration validation.

### Latest local validation (2026-12-22)

| Check | Result |
|---|---|
| Java reactor | `mvn clean verify -Dmaven.compiler.release=23` passed: 21 tests, 0 failures/errors. The configured target is Java 25, but this machine only has JDK 23, so the compiler release was temporarily lowered for this check. |
| Frontend unit tests | `npm --prefix management-frontend test` passed: 2 tests. |
| Frontend production build | `npm --prefix management-frontend run build` passed. |
| Browser UI flows | `npm --prefix management-frontend run test:e2e` passed: 3 flows against the management API and a temporary PostgreSQL 17 database. |
| Dependency audit | `npm --prefix management-frontend audit` reports 2 high-severity findings in `jsdom` / transitive `parse5`; it exits non-zero. |
| Compose configuration | `docker compose config --quiet` passed. Container builds/startup were not run because the Docker daemon is unavailable. |

Two runtime issues remain outside the passing management UI flows:

- The normal management backend startup fails to parse [application.yml](./management-backend/src/main/resources/application.yml) because its top-level `management` key is duplicated. For this validation only, the server was started with an external configuration override and an isolated local database; the source configuration was not changed.
- The demo endpoint `GET /api/limited` currently returns HTTP 500. The request fails in [RateLimiterAspect](./rate-limiter-spring-boot-autoconfigure/src/main/java/com/distributedratelimiter/spring/RateLimiterAspect.java) with an AspectJ advice argument-binding error, so the runtime rate-limit response behavior is not currently verified.

See [runtime-validation-report.md](./runtime-validation-report.md) for the full run results and environment details.

### Browser tests

The Playwright tests exercise registration/sign-in, policy lifecycle, and the application/environment/assignment/credential workflow against a running backend and database. They create uniquely named test records and accounts.

Start the backend and frontend using the setup above, then run:

```powershell
npm --prefix management-frontend run test:e2e
```

By default, Playwright uses the dashboard at `http://localhost:5173`. Override it with `PLAYWRIGHT_BASE_URL` when using a different frontend address. Browser test output is written to ignored `playwright-report/` and `test-results/` directories.

## Manual UI Acceptance Checklist

Open `http://localhost:5173` in a browser while the management backend is available at `http://localhost:8082`. Use a unique email address and a password of at least 12 characters for registration. The expected behavior below describes the current implementation; it is not a claim that unfinished capabilities are available.

| Test | Steps | Expected result |
|---|---|---|
| Register an operator | On the sign-in page choose **Create an account**; enter a new valid email and a password of at least 12 characters; submit. | Registration succeeds and opens **Overview**. The account is assigned the operator role. |
| Registration validation | Try a password shorter than 12 characters, then try registering the same email twice. | The browser prevents a too-short password submission; duplicate/invalid registration shows an error and does not sign in. |
| Sign-in and sign-out | Sign out using the account control. If account creation is still selected, choose **Already registered? Sign in**. Sign in with the registered credentials, then repeat using an incorrect password. | Correct credentials return to Overview. Incorrect credentials remain on the sign-in page and show “Could not sign in”. Sign-out clears the in-memory credentials. |
| Overview and empty state | Inspect the summary cards and inventory before creating records. | Counts reflect saved applications and active policies. Runtime metrics show `—` / **Not yet integrated**; analytics are not live yet. |
| Create a policy | Open **Policies** → **New policy**. Enter a unique name, choose each of Token bucket, Weighted sliding window, and Leaky bucket in separate runs, fill valid positive values, and submit. | Each policy appears in the list as active with its algorithm, limit/window, capacity, and initial version. A success toast appears. |
| Reject a duplicate policy | Try creating a second policy with the same name (case-insensitive). | The policy is not duplicated; the form shows a save error. |
| Filter and archive a policy | Filter by the new policy name; choose **Archive**. | The filtered row is the matching policy. After archiving, its status reads archived and the Archive button is disabled. The archived policy remains visible in the list. |
| Register an application | Open **Applications** → **Register application**. Enter a unique application name and valid owner email. | The application appears in the registered-applications table with active status and the owner email. |
| Add an environment | For the application choose **Environments**. Add a unique environment name such as `staging`, then try adding the same name again. | The environment appears in the modal with active status. The duplicate is rejected with an error; only one environment with that name is listed. |
| Assign a policy | In the same modal choose an active policy and environment, enter an endpoint pattern such as `/api/orders/**`, a key strategy such as `API_KEY`, then choose **Assign policy**. | The assignment appears with its policy, endpoint pattern, environment, and key strategy. The `All environments` option is also available. |
| Remove an assignment | Choose **Remove** next to the assignment. | The assignment disappears after the list refreshes. This changes management data only; it does not currently configure runtime enforcement. |
| Create an API credential | For an application choose **Credentials**. Enter a name and choose **Create**. | A one-time secret is displayed. Copy it now if needed. The credential is listed as active with a shortened prefix, not its full secret. |
| Dismiss and revoke a credential | Dismiss the one-time secret, then choose **Revoke** for the credential. | The secret is no longer displayed or retrievable from the UI. The record changes to revoked and the Revoke button disappears. |
| Refresh persistence | Reload the page and sign back in. Reopen Policies and Applications. | Created policies, applications, and their management records remain listed because they are stored in PostgreSQL. The dashboard does not retain the password across reloads. |
| Unavailable areas | Inspect **Analytics** and **Infrastructure** in the sidebar and the Runtime metrics card. | These areas are visibly unavailable/not integrated; no runtime charts or infrastructure monitoring should be expected yet. |
| Demo rate-limit smoke test (separate from the dashboard) | Open `http://localhost:8080/api/limited` four times in quick succession. | Ideally, the first three calls return HTTP 200 with `{"status":"allowed","value":"ok"}` and the next returns HTTP 429 with rate-limit headers. **Current known failure:** this endpoint returns HTTP 500 because of the AOP advice argument-binding issue listed above. |

### Expected UI test data and cleanup

- Use unique policy, application, environment, and credential names so runs do not collide with previous data.
- Archive test policies, remove assignments, and revoke test credentials after testing. There is currently no application-delete or environment-delete UI.
- Test accounts and management records are stored in the database; use a local test database rather than production data.
- Never share a real API credential secret or reuse a production password in screenshots or test notes.
- This demo endpoint is separate from the management UI: assigned management policies are not connected to runtime enforcement yet. The expected rate-limit behavior and the current HTTP 500 blocker are listed in the checklist above.

## Design Principles

- Keep the core library independent of Spring, Redis, PostgreSQL, and the dashboard.
- Use atomic Redis scripts for distributed state transitions.
- Keep HTTP concerns outside the core algorithm module.
- Use PostgreSQL for durable management configuration.
- Use Redis for low-latency runtime state and future policy distribution.
- Apply bounded expiration to runtime keys.
- Make algorithm accuracy and approximation trade-offs explicit.
- Never log passwords, tokens, credentials, or raw secrets.
- Prefer deterministic tests before integration and load tests.

## Limitations and Roadmap

1. Add Redis/Testcontainers integration tests.
2. Connect policy assignments to versioned Redis policy snapshots and runtime refresh.
3. Enforce tenant ownership and application-scoped API credential authorization.
4. Complete authentication/session lifecycle and role-based access control.
5. Connect runtime metrics to dashboard analytics and monitoring.
6. Add multi-instance end-to-end, JMH, and load-test suites.
7. Complete container, migration, and security validation; prepare release packaging and Maven publication.

## Project Status

This is an active pre-release project. APIs, persistence schemas, Redis scripts, and configuration properties may change until the integration and acceptance test suites are complete.
