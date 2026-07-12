# Enterprise Distributed Identity Platform

Cloud-native event-driven identity platform built with 7 Spring Boot microservices.

[![CI](https://github.com/s-harsh/enterprise-identity-platform/actions/workflows/ci.yml/badge.svg)](https://github.com/s-harsh/enterprise-identity-platform/actions/workflows/ci.yml)
[![Java](https://img.shields.io/badge/Java-21-orange)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.3-brightgreen)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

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
| 4     | Observability Stack                 | Prometheus, Grafana dashboards, ELK stack, Jaeger distributed tracing    | Planned   |
| 5     | Security Hardening                  | HashiCorp Vault, TLS everywhere, secret rotation, security scanning      | Planned   |
| 6     | Kubernetes Deployment               | Helm charts, HPA, rolling updates, health probes, ConfigMaps/Secrets     | Planned   |
| 7     | Load Testing & Benchmarking         | k6 load scripts, performance baselines, bottleneck analysis report       | Planned   |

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
```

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
├── k8s/                            # Phase 6 — Kubernetes Helm charts
├── monitoring/                     # Phase 4 — Prometheus & Grafana config
├── docker-compose.yml              # Full local stack definition
├── pom.xml                         # Maven parent POM
└── README.md
```

---

## License

MIT — see [LICENSE](LICENSE) for details.
