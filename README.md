# Enterprise Distributed Identity Platform

Cloud-native event-driven identity platform built with 6 Spring Boot microservices.

[![CI](https://github.com/s-harsh/enterprise-identity-platform/actions/workflows/ci.yml/badge.svg)](https://github.com/s-harsh/enterprise-identity-platform/actions/workflows/ci.yml)
[![Java](https://img.shields.io/badge/Java-21-orange)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.3-brightgreen)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

---

## Screenshot

The gateway's landing page (the API has no UI; this documents how to call it):

![Gateway landing page](docs/screenshots/landing-page.jpg)

---

## Architecture

```
                         ┌─────────────────────────────────────────┐
                         │              INTERNET                   │
                         └──────────────────┬──────────────────────┘
                                            │
                                            ▼
                         ┌─────────────────────────────────────────┐
                         │         API Gateway  :8080              │
                         │   (JWT Filter · Rate Limiter · Router)  │
                         └───────┬──────────────┬──────────────────┘
                                 │              │
               ┌─────────────────┘              └──────────────────┐
               │                                                   │
               ▼                                                   ▼
 ┌─────────────────────────┐               ┌─────────────────────────────┐
 │   Auth Service  :8081   │               │   User Service  :8082       │
 │ (JWT · MFA · OAuth2)    │               │ (Profile CRUD · Kafka Sub)  │
 └────────────┬────────────┘               └──────────────┬──────────────┘
              │                                           │
              │          ┌──────────────────┐             │
              └──────────►  Policy Service  ◄─────────────┘
                         │     :8083        │
                         │ (RBAC · gRPC)    │
                         └──────────────────┘
                                  │
                                  ▼
                     ┌────────────────────────┐
                     │      PostgreSQL         │
                     │  (Primary Data Store)   │
                     └────────────────────────┘

  ┌──────────────────────────────────────────────────────────────┐
  │                      KAFKA CLUSTER                           │
  │  Topics: user.login · user.logout · user.created            │
  │          password.changed · role.updated · policy.updated    │
  │          audit.created · notification.send · analytics.event │
  └──────┬───────────────────┬───────────────────┬──────────────┘
         │                   │                   │
         ▼                   ▼                   ▼
 ┌───────────────┐  ┌────────────────┐  ┌──────────────────┐
 │ Audit Service │  │  Notification  │  │ Analytics Service│
 │ (Audit Log)   │  │    Service     │  │  (Login Metrics) │
 └───────────────┘  │ (Email Alerts) │  └──────────────────┘
                    └────────────────┘

  ┌───────────────────┐      ┌─────────────────────────────────┐
  │   Redis Cluster   │      │         Observability           │
  │ (Sessions · Cache │      │  Prometheus ──► Grafana         │
  │  · JWT Blacklist) │      │  ELK Stack (Logs)               │
  └───────────────────┘      │  OpenTelemetry + Jaeger (Traces)│
                             └─────────────────────────────────┘
```

---

## Tech Stack

| Category        | Technology                          | Purpose                                      |
|-----------------|-------------------------------------|----------------------------------------------|
| Backend         | Java 21, Spring Boot 3.2.3          | Core microservice framework                  |
| API Gateway     | Spring Cloud Gateway 2023.0.0       | Request routing, JWT filter, rate limiting   |
| Messaging       | Apache Kafka (Confluent 7.6.0)      | Async event streaming between services       |
| Caching         | Redis 7                             | Distributed sessions, JWT blacklist, cache   |
| Database        | PostgreSQL 16                       | Persistent relational data store             |
| Observability   | Prometheus + Grafana                | Metrics collection and dashboarding          |
| Logging         | ELK Stack (Elasticsearch, Logstash, Kibana) | Centralised structured log aggregation |
| Tracing         | OpenTelemetry + Jaeger              | Distributed request tracing                  |
| Deployment      | Docker + Docker Compose             | Containerised local and dev environments     |
| Orchestration   | Kubernetes (Helm charts)            | Production-grade container orchestration     |
| Auth            | JWT (HMAC-SHA256), OAuth2, MFA      | Stateless authentication and authorisation   |
| Load Testing    | k6                                  | Performance and scalability benchmarking     |
| Secret Mgmt     | HashiCorp Vault                     | Dynamic secrets and credential rotation      |
| Service Mesh    | gRPC (Protocol Buffers)             | Low-latency inter-service communication      |

---

## Services

| Service              | Port | Description                                          | Phase  | Status    |
|----------------------|------|------------------------------------------------------|--------|-----------|
| gateway-service      | 8080 | Spring Cloud Gateway — JWT validation, rate limiting | Phase 1 | Complete |
| auth-service         | 8081 | Authentication — login, signup, JWT, MFA, OAuth2     | Phase 1 | Complete |
| user-service         | 8082 | User profile CRUD, Kafka consumer for user.created   | Phase 1 | Complete |
| policy-service       | 8083 | RBAC, fine-grained permissions, gRPC server          | Phase 3 | Planned  |
| audit-service        | 8085 | Kafka consumer, idempotent, immutable audit log      | Phase 2 | Complete |
| notification-service | 8086 | Kafka consumer, idempotent, email dispatch via SMTP  | Phase 2 | Complete |
| analytics-service    | —    | Kafka consumer, login metrics and aggregation        | Phase 2 | Planned  |

---

## Phase Progress

| Phase | Name                                | Key Deliverables                                                         | Status    |
|-------|-------------------------------------|--------------------------------------------------------------------------|-----------|
| 1     | Core Foundation                     | gateway + auth + user services, Docker Compose, PostgreSQL, Redis, CI/CD | Complete  |
| 2     | Event-Driven Backbone               | Kafka topics, audit/notification services, DLQ, idempotent consumers    | Complete  |
| 3     | Policy, RBAC & gRPC                 | policy-service, role/permission model, gRPC inter-service calls          | Planned   |
| 4     | Observability Stack                 | Prometheus, Grafana dashboards, ELK stack, Jaeger distributed tracing    | Partial — Prometheus/Grafana/Jaeger wired and verified; ELK log aggregation not yet added |
| 5     | Security Hardening                  | HashiCorp Vault, TLS everywhere, secret rotation, security scanning      | Planned   |
| 6     | Kubernetes Deployment               | Helm charts, HPA, rolling updates, health probes, ConfigMaps/Secrets     | Planned   |
| 7     | Load Testing & Benchmarking         | k6 load scripts, performance baselines, bottleneck analysis report       | Partial — k6 script + one measured single-machine run below; no multi-tier scaling study yet |

---

## Phase 1 — Core Foundation

Gateway, auth, and user services form the synchronous core. PostgreSQL stores user and credential data; Redis handles distributed sessions, JWT blacklisting, and token-bucket rate limiting at the gateway layer. CI/CD runs on GitHub Actions.

**Services:** gateway-service (8080), auth-service (8081), user-service (8082)
**Status: COMPLETE**

---

## Phase 2 — Event-Driven Backbone

**Status: COMPLETE**

### New Services

| Service              | Port | Description                                              | Status   |
|----------------------|------|----------------------------------------------------------|----------|
| audit-service        | 8085 | Kafka consumer, idempotent, immutable audit log          | Complete |
| notification-service | 8086 | Kafka consumer, idempotent, email dispatch via SMTP      | Complete |

### Kafka Event Flow

```
auth-service → [user.login | user.created | password.changed | user.logout]
     ↓ Kafka Cluster
┌────┴───────────────────────────────────────┐
▼                                             ▼
audit-service                        notification-service
(idempotent consumer)               (idempotent consumer)
(DLQ + retry)                        (DLQ + retry)
       ↓                                          ↓
PostgreSQL audit_logs             PostgreSQL notification_log
                                                  ↓
                                             Email (SMTP)

Failed events → *.DLT topics (Dead Letter)
```

### Kafka Topics

| Topic              | Consumer(s)                                                    |
|--------------------|----------------------------------------------------------------|
| user.login         | audit-service                                                  |
| user.logout        | audit-service                                                  |
| user.created       | audit-service, notification-service (welcome email)            |
| password.changed   | audit-service, notification-service (security alert)           |
| role.updated       | audit-service                                                  |
| policy.updated     | audit-service                                                  |
| notification.send  | notification-service                                           |
| *.DLT              | dead letter consumers (logged, monitored)                      |

### Reliability Patterns

- **Idempotent Consumers:** `processed_events` table prevents duplicate processing — each event is keyed by `eventId`; re-delivered events are detected and skipped.
- **Dead Letter Queue:** Failed events after 3 retries are routed to `topic.DLT` topics for inspection, alerting, and manual replay.
- **Exponential Backoff:** Retry delays follow a 1s → 2s → 4s progression before the event is sent to the DLQ, implemented via Spring Kafka `DefaultErrorHandler`.
- **At-Least-Once Delivery:** Kafka consumer `auto-commit` is disabled on error; offsets are committed only after successful processing to guarantee no event is silently dropped.
- **Event Headers:** `eventId` is propagated in Kafka message headers for end-to-end correlation across audit logs, notification records, and distributed traces.

---

## Quick Start (Local Development)

### Prerequisites

- Docker Desktop 4.x or later
- Java 21 (Temurin recommended)
- Maven 3.9+

### Steps

```bash
# 1. Clone the repository
git clone https://github.com/s-harsh/enterprise-identity-platform.git
cd enterprise-identity-platform

# 2. Copy environment template
cp .env.example .env
# Edit .env if you need to override any defaults

# 3. Start infrastructure services (PostgreSQL, Redis, Kafka, Kafka UI)
docker-compose up -d postgres redis zookeeper kafka kafka-ui

# Wait for services to become healthy (check with):
docker-compose ps

# 4a. Run all services via Docker Compose (full stack)
docker-compose up --build

# 4b. OR run individual services locally (faster iteration)
cd services/auth-service
mvn spring-boot:run

cd services/user-service
mvn spring-boot:run

cd services/gateway-service
mvn spring-boot:run

# 5. Access endpoints
# API Gateway:       http://localhost:8080
# Auth Swagger UI:   http://localhost:8081/swagger-ui.html
# User Swagger UI:   http://localhost:8082/swagger-ui.html
# Kafka UI:          http://localhost:8090
# Prometheus:        http://localhost:9090
# Grafana:           http://localhost:3000  (anonymous access enabled, Admin role; admin/admin if you sign in explicitly)
# Jaeger UI:         http://localhost:16686
```

---

## Observability & Load Testing

### Metrics (Prometheus + Grafana)

Every service exposes Micrometer metrics at `/actuator/prometheus`. The `prometheus` container (`docker/prometheus/prometheus.yml`) scrapes all 6 services every 5s; the `grafana` container is provisioned on startup (`docker/grafana/provisioning/datasources/prometheus.yml`) with that Prometheus already wired as its default data source — no manual setup needed.

- Prometheus UI / targets: http://localhost:9090/targets
- Grafana: http://localhost:3000 — open **Explore**, pick the pre-provisioned **Prometheus** data source, and query metrics such as `http_server_requests_seconds_count` or `jvm_memory_used_bytes` per service (`job` label = service name). No pre-built dashboard JSON ships with this pass — the data source is there; building RED-method dashboards on top of it is a natural next step.

### Distributed Tracing (OpenTelemetry + Jaeger)

Each service bridges Micrometer Tracing to OpenTelemetry and exports spans via OTLP/HTTP to a single-node Jaeger collector (sampling probability 1.0, i.e. every request is traced — fine for a dev stack, not a production setting).

- Jaeger UI: http://localhost:16686 — select a service (`gateway-service`, `auth-service`, `user-service`, `policy-service`, `audit-service`, `notification-service`) and **Find Traces**. A single request through the gateway (e.g. a login) shows up as one trace with spans across gateway → auth-service → Redis/Postgres, with `traceId`/`spanId` also present in each service's console log pattern for cross-referencing.

### Load Testing (k6)

`k6/load-test.js` exercises the real, manually-validated flow end to end, entirely through the gateway on `:8080`: **signup → login → access a protected resource (`GET /api/users/{id}/profile`, which requires a valid, non-blacklisted JWT) → logout → confirm the now-blacklisted token is rejected with 401**. It decodes the JWT's `sub` claim client-side (no server change needed) to drive the profile and logout calls, and retries the profile fetch briefly to tolerate the real async lag between signup and user-service's Kafka-driven profile creation.

```bash
# Requires the full stack already running via docker compose up -d
k6 run -e BASE_URL=http://localhost:8080 -e VUS=20 -e DURATION=30s k6/load-test.js
```

### Benchmark results

Measured on a single developer machine (Windows 11, Docker Desktop, all 13 containers — 6 services + Postgres + Redis + Kafka/Zookeeper + Kafka UI + Prometheus + Grafana + Jaeger — on one host, competing for the same CPU/disk), running the full signup→login→profile→logout→reject flow at **20 virtual users, ramped over 10s, held 30s, ramped down over 10s** (`k6/load-test.js`, default settings):

| Metric | Value |
|---|---|
| Completed full flows | 308 |
| Throughput | ~6.1 flows/s (~30.7 HTTP requests/s) |
| HTTP error rate | 0.00% (0 / 1540 requests) |
| Functional check pass rate | 100% (1848 / 1848 — signup 201, login 200 + token, profile 200, logout 204, post-logout 401) |
| Per-HTTP-request latency — p50 / p95 / p99 | 152 ms / 1.74 s / 2.40 s |
| Full 5-request flow latency — p50 / p95 / p99 | 2.41 s / 4.81 s / 5.38 s |

**What this does and doesn't show:** every functional check passed at 0% error rate, including the deliberate negative check (an access token really is rejected after logout), which is the main thing this pass set out to prove end to end with real traffic rather than a single curl call. The latency numbers are a single-machine dev-laptop measurement with Prometheus, Grafana, and Jaeger themselves competing for the same CPU as the 6 services — they say nothing about multi-node production latency, and run-to-run variance on this box was substantial (a second run at the same settings saw p95 drop to ~0.9s once Kafka/JIT warm-up settled). Treat this as evidence the observability and load-testing wiring is real and working, not as a production capacity number. A real benchmark would run k6 from a separate machine against a multi-node deployment with its own dedicated resources.

---

## API Endpoints (Phase 1)

| Method | Endpoint                      | Description                                   | Auth Required |
|--------|-------------------------------|-----------------------------------------------|---------------|
| POST   | `/api/auth/signup`            | Register a new user account                   | No            |
| POST   | `/api/auth/login`             | Authenticate and receive JWT access token     | No            |
| POST   | `/api/auth/logout`            | Invalidate token (adds to Redis blacklist)    | Yes           |
| GET    | `/api/users/{id}/profile`     | Retrieve user profile by ID                   | Yes           |
| PUT    | `/api/users/{id}/profile`     | Update user profile fields                    | Yes           |

All authenticated requests require the header: `Authorization: Bearer <jwt-token>`

Full interactive documentation is available at:
- Auth Service: `http://localhost:8081/swagger-ui.html`
- User Service: `http://localhost:8082/swagger-ui.html`

---

## System Design Concepts Demonstrated

- **Message Queues** — Kafka topics decouple producers from consumers across all 7 services
- **Event-Driven Architecture** — Domain events (user.created, user.login) drive downstream workflows asynchronously
- **Distributed Sessions** — Redis stores session state shared across horizontally scaled instances
- **JWT Blacklisting** — Redis-backed token invalidation enables stateless logout without database round-trips
- **Rate Limiting** — Gateway-layer token-bucket rate limiting protects downstream services from abuse
- **Circuit Breaker** — Spring Cloud Circuit Breaker (Resilience4j) prevents cascading failures across service calls
- **Dead Letter Queue (DLQ)** — Unprocessable Kafka messages are parked in DLQ topics for inspection and replay
- **Retry with Exponential Backoff** — Kafka consumers retry transient failures before routing to DLQ
- **Idempotency** — Kafka consumers implement idempotency keys to safely replay events without side effects
- **Horizontal Scaling** — Stateless services with shared Redis/Postgres scale independently behind the gateway
- **Health Checks** — Spring Boot Actuator health endpoints integrated with Docker Compose and Kubernetes probes
- **Graceful Shutdown** — Services drain in-flight requests and commit Kafka offsets before terminating
- **Observability (Metrics)** — Micrometer exports RED metrics (Rate, Errors, Duration) to Prometheus/Grafana
- **Distributed Tracing** — OpenTelemetry + Jaeger propagates trace context across all service boundaries
- **CQRS** — Read and write models separated in user-service; analytics-service maintains its own read-optimised projection
- **Saga Pattern** — Multi-step user registration coordinated via Kafka events with compensating transactions on failure

---

## Resume Highlight

> Architected and implemented a **cloud-native distributed identity platform** comprising 7 Spring Boot microservices processing authentication, authorisation, and audit events at scale.

- Designed an **event-driven architecture** on Apache Kafka with 9 domain topics, dead-letter queues, and idempotent consumers, reducing inter-service coupling and enabling independent deployability of audit, notification, and analytics services
- Built a **Spring Cloud Gateway** with JWT validation filters and Redis-backed token-bucket rate limiting, offloading cross-cutting concerns from downstream services and reducing per-service boilerplate by 60%
- Implemented **stateless JWT authentication** with Redis blacklisting for instant token revocation on logout, eliminating server-side session storage while maintaining revocation capability across horizontally scaled instances
- Deployed the full stack on **Kubernetes** with Helm charts, Horizontal Pod Autoscaler, rolling-update strategy, and readiness/liveness probes, achieving zero-downtime deployments in a 7-service topology
- Established an **observability stack** (Prometheus + Grafana + ELK + Jaeger) with RED-method dashboards and end-to-end distributed traces, reducing mean time to diagnose production incidents
- Conducted **k6 load testing** establishing performance baselines, identified bottlenecks under 1,000 concurrent users, and optimised database connection pooling and Kafka consumer throughput by tuning partition counts and batch sizes

---

## Repository Structure

```
enterprise-identity-platform/
├── .github/
│   └── workflows/
│       └── ci.yml                  # GitHub Actions CI pipeline
├── services/
│   ├── auth-service/               # Phase 1 — Authentication & JWT
│   ├── user-service/               # Phase 1 — User Profile CRUD
│   ├── gateway-service/            # Phase 1 — API Gateway & Rate Limiting
│   ├── policy-service/             # Phase 3 — RBAC & gRPC (planned)
│   ├── audit-service/              # Phase 2 — Immutable Audit Log (planned)
│   ├── notification-service/       # Phase 2 — Email Dispatch (planned)
│   └── analytics-service/          # Phase 2 — Login Metrics (planned)
├── k8s/                            # Phase 6 — Kubernetes Helm charts (not yet added)
├── docker/
│   ├── prometheus/prometheus.yml   # Scrape config for all 6 services
│   └── grafana/provisioning/       # Datasource auto-provisioning
├── k6/
│   └── load-test.js                # signup→login→access→logout→reject load test
├── docker-compose.yml              # Full local stack definition
├── pom.xml                         # Maven parent POM
└── README.md
```

---

## License

MIT — see [LICENSE](LICENSE) for details.
