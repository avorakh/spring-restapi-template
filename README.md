# spring-restapi-template

A Spring Boot REST API template with OpenTelemetry observability (logs, traces, and metrics) configured to export directly to an OpenTelemetry Collector.

## Quick Start

### Run the Application

```bash
./gradlew bootRun
```

### Test the API

```bash
curl -v 'http://localhost:8090/template/app/info'
```

---

## OpenTelemetry Observability

This application is configured with OpenTelemetry to export:
- **Logs** - Application logs via Logback OTEL appender
- **Traces** - Distributed tracing for HTTP requests
- **Metrics** - JVM and application metrics

### W3C Trace Context Propagation

The application fully supports the [W3C Trace Context](https://www.w3.org/TR/trace-context/) standard for distributed tracing.

**Headers (request & response):**

| Header | Description |
|--------|-------------|
| `traceparent` | Main trace context header with trace ID, span ID, and flags |
| `tracestate` | Optional vendor-specific trace information |

**`traceparent` Format:**
```
{version}-{trace-id}-{parent-id}-{trace-flags}
   00    -  32 hex  -  16 hex   -    01/00
```

| Field | Length | Description |
|-------|--------|-------------|
| version | 2 chars | Always `00` |
| trace-id | 32 chars | Unique trace identifier |
| parent-id | 16 chars | Span ID of the parent |
| trace-flags | 2 chars | `01` = sampled, `00` = not sampled |

**Example response:**
```bash
$ curl -v 'http://localhost:8090/template/app/info'
< HTTP/1.1 200
< traceparent: 00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01
< tracestate: 
```

**Propagate trace context from upstream services:**
```bash
curl -v \
  -H "traceparent: 00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01" \
  'http://localhost:8090/template/app/info'
```

**With vendor-specific tracestate:**
```bash
curl -v \
  -H "traceparent: 00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01" \
  -H "tracestate: vendor1=value1,vendor2=value2" \
  'http://localhost:8090/template/app/info'
```

**Quick test to see trace headers only:**
```bash
curl -s -D - -o /dev/null 'http://localhost:8090/template/app/info' | grep -i trace
```

### Architecture

```
┌─────────────────────┐     OTLP/HTTP      ┌──────────────────────┐
│  Spring Boot App    │ ────────────────▶  │  OTEL Collector      │
│  (Port 8090)        │    :4318           │  (Port 4317/4318)    │
└─────────────────────┘                    └──────────────────────┘
                                                     │
                          ┌──────────────────────────┼──────────────────────────┐
                          │                          │                          │
                          ▼                          ▼                          ▼
                   ┌─────────────┐           ┌─────────────┐           ┌─────────────┐
                   │   Jaeger    │           │    Loki     │           │ Prometheus  │
                   │   (Traces)  │           │   (Logs)    │           │  (Metrics)  │
                   │  :16686     │           │   :3100     │           │   :9090     │
                   └─────────────┘           └─────────────┘           └─────────────┘
                                                     │                          │
                                                     └───────────┬──────────────┘
                                                                 ▼
                                                          ┌─────────────┐
                                                          │   Grafana   │
                                                          │   :3000     │
                                                          └─────────────┘
```

---

## Local Testing with Observability Stack

### Prerequisites

- Docker and Docker Compose
- Java 21+
- Gradle

### Step 1: Start the Observability Stack

Start the OpenTelemetry Collector, Jaeger, Loki, Prometheus, and Grafana:

```bash
docker-compose up -d
```

Verify all services are running:

```bash
docker-compose ps
```

### Step 2: Run the Application

In a separate terminal, start the Spring Boot application:

```bash
./gradlew bootRun
```

### Step 3: Generate Some Traffic

Make a few API calls to generate telemetry data:

```bash
# Make multiple requests to generate traces and logs
for i in {1..10}; do
  curl -s 'http://localhost:8090/template/app/info'
  sleep 1
done
```

### Step 4: Observe the Telemetry

#### View Traces in Jaeger

Open Jaeger UI: [http://localhost:16686](http://localhost:16686)

1. Select `spring-restapi-template` from the Service dropdown
2. Click "Find Traces"
3. Click on any trace to see the detailed span information

#### View Logs in Grafana (via Loki)

Open Grafana: [http://localhost:3000](http://localhost:3000) (login: admin/admin)

1. Go to **Explore** (compass icon in sidebar)
2. Select **Loki** as the data source
3. Use the label browser or enter a LogQL query:
   ```
   {service_name="spring-restapi-template"}
   ```
4. Click "Run query" to see your application logs

#### View Metrics in Grafana (via Prometheus)

1. In Grafana, go to **Explore**
2. Select **Prometheus** as the data source
3. Try these PromQL queries:
   ```promql
   # JVM memory usage
   jvm_memory_used_bytes{job="spring-app"}
   
   # HTTP request count
   http_server_requests_seconds_count
   
   # All OTEL metrics
   {__name__=~"otel.*"}
   ```

#### View Metrics Directly in Prometheus

Open Prometheus UI: [http://localhost:9090](http://localhost:9090)

1. Go to **Graph** tab
2. Enter a PromQL query and click "Execute"

---

## Configuration

### Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `OTEL_SDK_DISABLED` | `false` | Disable OpenTelemetry SDK |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | `http://localhost:4318` | OTLP collector endpoint |
| `OTEL_EXPORTER_OTLP_PROTOCOL` | `http/protobuf` | OTLP protocol (http/protobuf or grpc) |
| `OTEL_LOGS_EXPORTER` | `otlp` | Logs exporter (otlp, console, none) |
| `OTEL_TRACES_EXPORTER` | `otlp` | Traces exporter (otlp, console, none) |
| `OTEL_METRICS_EXPORTER` | `otlp` | Metrics exporter (otlp, console, none) |
| `DEPLOYMENT_ENV` | `local` | Deployment environment label |

### Running with Custom Collector Endpoint

```bash
OTEL_EXPORTER_OTLP_ENDPOINT=http://your-collector:4318 ./gradlew bootRun
```

### Disable OpenTelemetry (for testing)

```bash
OTEL_SDK_DISABLED=true ./gradlew bootRun
```

---

## Useful Endpoints

| Service | URL | Description |
|---------|-----|-------------|
| Application | http://localhost:8090/template/app/info | API endpoint |
| Actuator Health | http://localhost:8090/template/actuator/health | Health check |
| Actuator Metrics | http://localhost:8090/template/actuator/metrics | Metrics list |
| Jaeger UI | http://localhost:16686 | Distributed tracing |
| Grafana | http://localhost:3000 | Dashboards & visualization |
| Prometheus | http://localhost:9090 | Metrics storage & queries |
| Loki | http://localhost:3100 | Log aggregation |
| OTEL Collector Health | http://localhost:13133 | Collector health check |

---

## Cleanup

Stop and remove all containers:

```bash
docker-compose down
```

Remove volumes as well:

```bash
docker-compose down -v
```

---

## Troubleshooting

### Logs not appearing in Loki?

1. Check the OTEL Collector logs:
   ```bash
   docker-compose logs otel-collector
   ```

2. Verify the collector is receiving data by checking the debug output

3. Ensure the application can reach the collector:
   ```bash
   curl http://localhost:13133  # Should return OK
   ```

### Traces not appearing in Jaeger?

1. Check Jaeger is receiving data:
   ```bash
   docker-compose logs jaeger
   ```

2. Make sure you're making HTTP requests to the application - traces are generated for incoming HTTP requests

### Application fails to start?

If running without Docker, the OTEL exporter will fail to connect. Either:
- Start the observability stack first: `docker-compose up -d`
- Or disable OTEL: `OTEL_SDK_DISABLED=true ./gradlew bootRun`
