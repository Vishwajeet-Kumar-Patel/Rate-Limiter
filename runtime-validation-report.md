# Runtime Validation Report

**Generated:** 2026-12-22
**Target:** Distributed Rate Limiter workspace

## Summary

| Check | Status | Exit code | Details |
|---|---:|---:|---|
| Management UI startup | PASS | 0 | Vite served `http://localhost:5173/` with HTTP 200. |
| Management backend startup | PASS with override | 0 | Actuator health returned `UP` on port 8082 using an isolated PostgreSQL 17 database. |
| Java reactor verification | PASS | 0 | `mvn -B -ntp clean verify -Dmaven.compiler.release=23`; 21 tests, 0 failures, 0 errors. |
| Frontend unit tests | PASS | 0 | `npm --prefix management-frontend test`; 2 tests passed. |
| Frontend production build | PASS | 0 | `npm --prefix management-frontend run build`. |
| Browser UI tests | PASS | 0 | `npm --prefix management-frontend run test:e2e`; 3 flows passed in Chromium. |
| Compose configuration | PASS | 0 | `docker compose config --quiet`. |
| Frontend dependency audit | FAIL | 1 | `npm audit` reports 2 high-severity vulnerabilities involving `jsdom` and transitive `parse5`. |
| Demo rate-limited endpoint | FAIL | n/a | `GET http://localhost:8080/api/limited` returned HTTP 500 on all four probes. |
| Docker-backed integration | UNVERIFIED | n/a | Docker CLI is installed, but the Docker daemon is unavailable. |

## Environment and Test Data

- Java 23.0.1 and Maven 3.9.9 were installed. The project is configured for Java 25; the Java test run used compiler release 23 because JDK 25 was unavailable.
- Node.js 20.19.0 was installed. Chromium was installed for Playwright.
- Docker daemon check failed because the Docker Desktop Linux engine pipe was unavailable.
- Redis was already running locally on port 6379.
- PostgreSQL 17.5 was started on port 55432 in an isolated session database cluster. The existing PostgreSQL service and data were not modified.
- The management dashboard was kept open at `http://localhost:5173/`; the management API health endpoint is `http://localhost:8082/actuator/health`.
- Playwright used uniquely generated users and resource names. The database is local test data, not production data.

## Browser Journeys

| Test file | Journey | Result |
|---|---|---|
| `management-frontend/e2e/auth.spec.ts` | Register, sign out, reject a bad password, sign in again | PASS |
| `management-frontend/e2e/policies.spec.ts` | Create, search, archive, and verify a policy | PASS |
| `management-frontend/e2e/application-workflows.spec.ts` | Register an application, add an environment, assign/remove a policy, create/dismiss/revoke a credential | PASS |

## Issues Found

| Severity | Description |
|---|---|
| High | Normal management-backend startup fails because [application.yml](./management-backend/src/main/resources/application.yml) contains two top-level `management` keys. For validation only, the backend was started with an external configuration override and the isolated database. |
| High | The demo request endpoint returns HTTP 500 with `IllegalStateException: Required to bind 2 arguments, but only bound 1 (JoinPointMatch was NOT bound in invocation)` in [RateLimiterAspect](./rate-limiter-spring-boot-autoconfigure/src/main/java/com/distributedratelimiter/spring/RateLimiterAspect.java). |
| High | `npm audit` exits 1 due to 2 high-severity findings in `jsdom` / `parse5`. |
| Medium | Docker-backed startup and container image builds could not be exercised because the Docker daemon was unavailable. |

## Verdict

```text
environment:
  docker: UNAVAILABLE — Docker Desktop Linux engine pipe not found
  node: AVAILABLE — v20.19.0
  playwright: AVAILABLE — Chromium installed; 3 browser flows passed
  infra-tier: FALLBACK(local PostgreSQL 17 + existing Redis) — Docker daemon unavailable
  browser-tier: PRIMARY(Playwright)
startup: PASS WITH OVERRIDE — frontend and management API ready; default backend YAML parse still fails
integration: PASS — exit_code: 0, passed: 21, failed: 0, skipped: 0; Maven reactor unit tests; Docker integration unavailable
e2e: PASS — exit_code: 0, passed: 3, failed: 0; auth, policy lifecycle, application workflows
overall: FAIL — management UI journeys passed, but the demo runtime endpoint returns HTTP 500 and default backend configuration cannot start
```
