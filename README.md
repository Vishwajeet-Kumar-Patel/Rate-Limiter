# Distributed Rate Limiter

An evolving production-oriented Java ecosystem for distributed request rate limiting.

The project is being developed as six related capabilities:

1. Framework-independent rate-limiter core
2. Redis-backed distributed state
3. Spring Boot starter
4. Management backend
5. Management dashboard
6. Demo and operational tooling

> **Current status:** The core algorithms, Redis adapter, Spring Boot starter, demo application, policy/application/environment/assignment and API-credential management APIs, basic authentication, dashboard workflows for policies, applications, environments, policy assignments, and API credential creation/revocation, local metrics instrumentation, and container/monitoring configuration are implemented. Live distributed behavior, production policy synchronization, tenant isolation, mature authentication, API-credential runtime authorization, and end-to-end infrastructure validation remain incomplete. This is not yet a production-ready release.

## Technology Stack

- Java 25 (LTS)
- Maven multi-module build
- Spring Boot 3.4.1
- Spring Web, AOP, Security, Data JPA, Data Redis
- PostgreSQL 16
- Redis 7
- Flyway
- JUnit 5, Mockito, Spring Boot Test
- Docker Compose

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

## Completed Functionality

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
- Frontend tests and Playwright flows.

### Delivery and quality

- JMH benchmarks.
- k6 or Gatling load tests.
- JaCoCo coverage thresholds.
- CI workflow.
- Dependency and CVE scanning.
- Release packaging and Maven publication.
- Complete user, operator, and contributor documentation.

## Local Development

### Prerequisites

- JDK 25 (LTS)
- Maven 3.9+
- Docker Desktop with the Linux engine enabled

### Start infrastructure

```powershell
Copy-Item .env.example .env
# Edit .env and set GRAFANA_ADMIN_PASSWORD to a strong local value.
docker compose up --build -d
```

This starts:

| Service | Address | Credentials |
|---|---|---|
| Redis | `localhost:6379` | None |
| PostgreSQL | `localhost:5432` | Database/user/password: `rate_limiter` |
| Management API | `localhost:8082` | HTTP Basic |
| Dashboard | `localhost:3000` | HTTP Basic account registration |
| Demo API | `localhost:8080` | None |
| Prometheus | `localhost:9090` | None |
| Grafana | `localhost:3001` | `admin` / `GRAFANA_ADMIN_PASSWORD` |

These credentials are for local development only and must be replaced in deployed environments.

### Build and test

```powershell
mvn test
```

Build without tests:

```powershell
mvn package -DskipTests
```

### Run the demo application

```powershell
mvn -pl demo-application spring-boot:run
```

The demo endpoint is:

```text
http://localhost:8080/api/limited
```

### Run the management backend

```powershell
mvn -pl management-backend spring-boot:run
```

The management backend listens on port `8082`. Registration is available at `POST /api/v1/auth/register`; new users receive the `OPERATOR` role. To bootstrap an `ADMIN`, configure `INITIAL_ADMIN_EMAIL` and `INITIAL_ADMIN_PASSWORD` before starting Compose. Never use development database credentials or demo passwords in a deployed environment.

### Run the dashboard locally

```powershell
npm --prefix management-frontend ci
npm --prefix management-frontend run dev
```

The Vite server proxies `/api` requests to the management backend.

Configuration can be overridden with:

```text
DB_URL
DB_USERNAME
DB_PASSWORD
SERVER_PORT
```

## Testing Status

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

Run Java and frontend verification:

```text
mvn -q test
npm --prefix management-frontend test
npm --prefix management-frontend run build
npm --prefix management-frontend audit
```

The frontend dependency audit is clean at the current lockfile. Runtime Redis/PostgreSQL behavior, Docker image builds, and end-to-end HTTP validation require a running Docker engine and have not yet been verified in this environment.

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

## Planned Roadmap

1. Add Redis/Testcontainers integration tests.
2. Connect policy assignments to versioned Redis policy snapshots and runtime refresh.
3. Enforce tenant ownership and application-scoped API credential authorization.
4. Add credential creation/revocation workflows to the dashboard.
5. Add authentication/session lifecycle and complete RBAC.
6. Connect runtime metrics to dashboard analytics and monitoring.
7. Add Testcontainers and multi-instance end-to-end tests.
8. Add JMH and load-test suites.
9. Run container, migration, and security validations; complete release packaging and Maven publication.

## Project Status

This is an active pre-release project. APIs, persistence schemas, Redis scripts, and configuration properties may change until the integration and acceptance test suites are complete.
