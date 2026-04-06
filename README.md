# Smart-Balance: Microservices Observability Lab

A distributed microservices platform demonstrating **end-to-end distributed tracing** with **OpenTelemetry** and **Jaeger** across a polyglot banking system. The project showcases how traces propagate through HTTP calls, Kafka events, and multiple services written in Java, Kotlin, Go, and React.

## Architecture

```
                          ┌──────────────┐
                          │  API Gateway │ :8088 (Go)
                          └──────┬───────┘
                                 │
          ┌──────────────────────┼──────────────────────┐
          │                      │                      │
   ┌──────▼──────┐    ┌─────────▼────────┐   ┌────────▼────────┐
   │ Auth Service │    │ Client-Data Svc  │   │ Analytics Svc   │
   │  :8080 Java  │    │  :8081 Kotlin    │   │  :8087 Java     │
   └──────────────┘    └────────┬─────────┘   └────────┬────────┘
                                │ Kafka                 │
                     ┌──────────▼──────────┐   ┌───────▼────────┐
                     │  Scenario Engine    │   │  Analytics UI  │
                     │   :8082 Java        │   │  :3000 React   │
                     └──────────┬──────────┘   └────────────────┘
                                │ Kafka
                     ┌──────────▼──────────┐
                     │  AI-Agent Service   │
                     │   :8083 Go          │
                     └──────────┬──────────┘
                                │ Kafka
                     ┌──────────▼──────────┐
                     │ Notification Service│
                     │   :8084 Go          │
                     └──────────┬──────────┘
                                │
                          ┌─────▼──────┐
                          │  RabbitMQ  │
                          │ EMAIL/PUSH │
                          │    /SMS    │
                          └────────────┘
```

### Event-Driven Pipeline

```
Client Created/Updated
  → [Kafka: client.data.updated]
    → Scenario Engine calculates 4 scenario types
      → [Kafka: scenarios.calculated]
        → AI-Agent scores and selects best offer
          → [Kafka: offer.created]
            → Notification Service routes to RabbitMQ (email/push/SMS)
```

All Kafka messages carry **W3C TraceContext headers**, enabling a single trace to span the entire pipeline across services and message brokers.

## Distributed Tracing Setup

### Jaeger

- **Image**: `jaegertracing/all-in-one:1.55`
- **UI**: http://localhost:16686
- **OTLP gRPC**: port 4317
- **OTLP HTTP**: port 4318

### Instrumentation by Language

| Language | Approach | Details |
|----------|----------|---------|
| **Java** (scenario-engine) | OpenTelemetry Java Agent v2.12.0 | Auto-instruments Spring Boot, Kafka, JDBC, HTTP via `-javaagent` JVM flag |
| **Go** (ai-agent, notification-svc, api-gateway) | OpenTelemetry SDK v1.43.0 | Manual instrumentation with `otelhttp` middleware and custom `KafkaHeaderCarrier` for trace propagation |
| **Kotlin** (client-data-service) | OpenTelemetry Java Agent | Same auto-instrumentation as Java services |

### Trace Context Propagation

- **HTTP**: Automatic via OpenTelemetry middleware (`otelhttp`, Java agent)
- **Kafka**: Custom carrier injects/extracts W3C `traceparent` and `tracestate` headers into Kafka message headers
- **Istio**: Sidecar proxies forward tracing headers (B3, W3C) for mesh-level visibility

## Services

| Service | Language | Port | Database | Responsibility |
|---------|----------|------|----------|----------------|
| **auth-service** | Java (WebFlux) | 8080 | - | OAuth2/JWT validation via Keycloak |
| **client-data-service** | Kotlin | 8081 | PostgreSQL, Redis | Client profiles, accounts, transactions |
| **scenario-engine** | Java | 8082 | MySQL, MongoDB | Calculates optimization scenarios (parallel via virtual threads) |
| **ai-agent-service** | Go | 8083 | MongoDB | Weighted scoring to select best scenario |
| **notification-service** | Go | 8084 | MongoDB, RabbitMQ | Routes notifications to email/push/SMS queues |
| **api-gateway** | Go | 8088 | - | Reverse proxy, rate limiting, Swagger aggregation |
| **analytics-service** | Java | 8087 | PostgreSQL | Advanced SQL analytics (window functions, CTEs, EXPLAIN plans) |
| **analytics-ui** | React/TypeScript | 3000 | - | Dashboard with charts, tables, SQL editor |
| **data-generator** | Java (CLI) | - | - | Generates 100K clients, 2M+ transactions |

## Infrastructure

| Component | Port | Purpose |
|-----------|------|---------|
| **Jaeger** | 16686 | Distributed tracing UI |
| **Kafka** + Zookeeper | 9092 | Event streaming |
| **PostgreSQL** | 5432 | Client data, analytics |
| **MySQL** | 3306 | Scenario templates and configs |
| **MongoDB** | 27017 | Scenarios, offers, notifications |
| **Redis** | 6379 | Caching |
| **Keycloak** | 8180 | Identity and access management |
| **RabbitMQ** | 5672 | Notification delivery queues |
| **Elasticsearch** | 9200 | Centralized log storage |
| **Kibana** | 5601 | Log visualization |
| **Filebeat** | - | Log shipping to Elasticsearch |

## Getting Started

### Prerequisites

- Docker & Docker Compose
- Java 21
- Go 1.25+
- Node.js 18+

### Start Infrastructure

```bash
docker compose up -d
```

This starts Kafka, PostgreSQL, MySQL, MongoDB, Redis, Keycloak, RabbitMQ, Jaeger, and the ELK stack.

### Setup Databases and Messaging

```bash
cd infrastructure/scripts
bash setup-databases.sh
bash setup-kafka-topics.sh
bash setup-rabbitmq.sh
bash setup-keycloak.sh
```

### Run Services

Each service can be started individually:

```bash
# Java/Kotlin services
cd client-data-service && ./gradlew bootRun
cd scenario-engine && ./gradlew bootRun
cd analytics-service && ./gradlew bootRun

# Go services
cd ai-agent-service && go run cmd/main.go
cd notification-service && go run cmd/main.go
cd api-gateway && go run cmd/main.go

# React UI
cd analytics-ui && npm install && npm run dev
```

### Generate Test Data

```bash
cd data-generator
./gradlew bootRun
```

Generates 100,000 clients across 50 branches with realistic transaction patterns over 24 months.

### Kubernetes Deployment (Optional)

```bash
cd infrastructure/scripts
bash setup.sh
```

Creates a kind cluster with Istio service mesh and deploys all services via Kustomize.

## Observability Endpoints

| Tool | URL | What to Look For |
|------|-----|------------------|
| **Jaeger UI** | http://localhost:16686 | End-to-end traces across services and Kafka topics |
| **Kibana** | http://localhost:5601 | Centralized JSON logs from all services |
| **Swagger/API Docs** | http://localhost:8088/swagger | Aggregated OpenAPI documentation |
| **Analytics Dashboard** | http://localhost:3000 | SQL analytics with EXPLAIN plans |
| **Keycloak Admin** | http://localhost:8180 | Identity management console |
| **RabbitMQ Management** | http://localhost:15672 | Queue monitoring |

## Testing

Services use **TestNG** (Java/Kotlin) and Go's standard testing library, with **Testcontainers** for integration tests against real infrastructure.

```bash
# Java/Kotlin services
./gradlew test

# Go services
go test ./...

# React UI
cd analytics-ui && npm test
```

## Key Tracing Scenarios to Explore in Jaeger

1. **Full pipeline trace** - Create a client and watch the trace flow through all services via Kafka
2. **Parallel scenario calculation** - See how scenario-engine fans out to 4 concurrent calculations using virtual threads
3. **Notification fanout** - Trace from offer creation through RabbitMQ to email/push/SMS workers
4. **Cross-service dependencies** - Use Jaeger's dependency graph to visualize service relationships
