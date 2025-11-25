# Telecom SLA Service Orchestration Application

A Spring Boot application for managing telecom service orders with automated lifecycle management, SLA monitoring, ONAP orchestration, and NETCONF provisioning capabilities. Includes full observability stack with Prometheus and Grafana.

## Technology Stack

- **Java**: 21 (LTS - Eclipse Temurin)
- **Spring Boot**: 3.3.5
- **Database**: MySQL 8.0
- **Build Tool**: Maven 3.9.11
- **Container Runtime**: Docker & Docker Compose
- **Monitoring**: Prometheus + Grafana
- **Metrics**: Micrometer with Prometheus registry

## Features

### Core Functionality
- ✅ Service order creation and management
- ✅ Automated lifecycle state transitions with configurable timeouts
- ✅ SLA monitoring and compliance tracking
- ✅ ONAP orchestration integration (stub implementation)
- ✅ NETCONF provisioning integration (stub implementation)
- ✅ REST API for service order operations
- ✅ MySQL database for persistent storage

### Lifecycle Management
- **Automated State Transitions**: PENDING → ONAP_ORCHESTRATING → NETCONF_PROVISIONING → ACTIVE
- **Configurable Timeouts**: 5s, 7s, and 3s between stages
- **Manual Operations**: Suspend, Resume, Cancel orders
- **SLA Compliance Checking**: Real-time validation against SLA targets

### Observability
- ✅ Actuator endpoints for health monitoring
- ✅ Prometheus metrics export (custom + JVM metrics)
- ✅ Grafana dashboards for visualization
- ✅ Real-time lifecycle tracking
- ✅ SLA violation monitoring

## Architecture

```
┌─────────────────┐     ┌─────────────────┐     ┌─────────────────┐
│   Grafana       │────▶│   Prometheus    │────▶│  Spring Boot    │
│   (Port 3000)   │     │   (Port 9090)   │     │   (Port 8080)   │
└─────────────────┘     └─────────────────┘     └────────┬────────┘
                                                          │
                                                          ▼
                                                  ┌───────────────┐
                                                  │   MySQL 8.0   │
                                                  │  (Port 3306)  │
                                                  └───────────────┘
```

## Database Schema

The application uses a `service_orders` table with the following key fields:

- **Order management**: `order_id`, `customer_id`, `customer_name`, `service_type`, `bandwidth`, `status`
- **SLA requirements**: `sla_latency_ms`, `sla_uptime`, `sla_throughput`
- **Current metrics**: `current_latency_ms`, `current_uptime`, `current_throughput`
- **Integration IDs**: `vnf_instance_id`, `netconf_device_id`
- **Timestamps**: `order_date`, `activation_date`, `last_monitored_date`

## Quick Start

### Prerequisites
- Docker Desktop installed and running
- 8GB RAM minimum (for all containers)
- Ports available: 3000, 3306, 8080, 9090

### Build and Deploy

```bash
# 1. Build the application (compiles Java code in Docker container)
./build.sh

# 2. Deploy all services (MySQL, App, Prometheus, Grafana)
./deploy.sh deploy

# 3. Verify deployment
./deploy.sh status
```

**Services will be available at:**
- Application API: http://localhost:8080
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000 (admin/admin)
- MySQL: localhost:3306

## Running the Application

### Recommended: Full Stack with Monitoring

```bash
# Build application
./build.sh

# Deploy all containers (MySQL + App + Prometheus + Grafana)
./deploy.sh deploy

# Access the application
curl http://localhost:8080/actuator/health
```

### Available Commands

```bash
# Build commands
./build.sh                  # Compile Java code (uses Docker build container)

# Deployment commands
./deploy.sh deploy          # Build images and start all containers
./deploy.sh start           # Start existing containers
./deploy.sh stop            # Stop all containers
./deploy.sh restart         # Restart all containers
./deploy.sh logs            # View application logs
./deploy.sh status          # Check service health
./deploy.sh test            # Run API tests
./deploy.sh clean           # Stop and remove containers + volumes
```

### Manual Docker Compose

```bash
# Start all services
docker-compose up -d

# View logs
docker-compose logs -f app

# Stop all services
docker-compose down

# Remove everything including volumes
docker-compose down -v
```

## API Endpoints

### Service Order Management

**Create Service Order** (automatically triggers lifecycle)
```bash
curl -X POST http://localhost:8080/api/v1/service-orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST-100",
    "customerName": "Test Customer",
    "serviceType": "5G",
    "bandwidth": "1Gbps",
    "slaLatencyMs": 5.0,
    "slaUptime": 99.99,
    "slaThroughput": 1000.0
  }'
```

**Get All Service Orders**
```bash
curl http://localhost:8080/api/v1/service-orders
```

**Get Service Order by ID**
```bash
curl http://localhost:8080/api/v1/service-orders/SO-XXXXXXXX
```

**Get Orders by Customer**
```bash
curl http://localhost:8080/api/v1/service-orders/customer/CUST-100
```

**Get Orders with SLA Violations**
```bash
curl http://localhost:8080/api/v1/service-orders/sla-violations
```

**Cancel Service Order**
```bash
curl -X DELETE http://localhost:8080/api/v1/service-orders/SO-XXXXXXXX
```

### Lifecycle Management (New)

**Suspend Service Order**
```bash
curl -X PUT "http://localhost:8080/api/v1/service-orders/SO-XXXXXXXX/suspend?reason=Maintenance"
```

**Resume Service Order**
```bash
curl -X PUT http://localhost:8080/api/v1/service-orders/SO-XXXXXXXX/resume
```

**Check SLA Compliance**
```bash
curl http://localhost:8080/api/v1/service-orders/SO-XXXXXXXX/sla-check
```

### Health and Monitoring

**Health Check**
```bash
curl http://localhost:8080/actuator/health
```

**Prometheus Metrics**
```bash
curl http://localhost:8080/actuator/prometheus
```

**View Custom Metrics**
```bash
# Service order metrics
curl -s http://localhost:8080/actuator/prometheus | grep "service_orders_"
```

## Monitoring & Observability

### Prometheus (http://localhost:9090)

Metrics are scraped every 10 seconds from `/actuator/prometheus`.

**Custom Metrics:**
- `service_orders_created_total` - Total orders created
- `service_orders_activated_total` - Total orders activated  
- `service_orders_active` - Current active orders (gauge)
- `service_orders_pending` - Current pending orders (gauge)
- `service_orders_suspended` - Current suspended orders (gauge)
- `service_orders_onap_orchestration_total` - ONAP operations
- `service_orders_netconf_provisioning_total` - NETCONF operations
- `service_orders_sla_violations_total` - SLA violations detected
- `service_orders_failed_total` - Failed orders
- `service_orders_suspended_total` - Total suspensions
- `service_orders_resumed_total` - Total resumptions

**JVM & HTTP Metrics (auto-included):**
- `jvm_memory_*` - Memory usage
- `http_server_requests_*` - Request rates and latency
- `system_cpu_*` - CPU usage
- `hikaricp_connections_*` - Database connection pool

**Sample Queries:**
```promql
# Orders activated per minute
rate(service_orders_activated_total[1m])

# Current active orders
service_orders_active

# SLA violation rate
rate(service_orders_sla_violations_total[5m])
```

### Grafana (http://localhost:3000)

**Login:** admin / admin (change on first login)

**Pre-configured Dashboard:** "Telecom Service Order Lifecycle & SLA Monitoring"

**Dashboard Panels:**
1. Service Orders by Status (Pending/Active/Suspended)
2. Lifecycle Operations Rate  
3. Total Orders Created/Activated/Failed
4. SLA Violations Counter
5. Currently Active/Suspended Orders
6. ONAP Orchestrations
7. NETCONF Provisioning Operations
8. Suspend/Resume Operations
9. JVM Memory Usage
10. HTTP Request Rate

**Access Dashboard:**
- Navigate to Dashboards → "Telecom Service Order Lifecycle & SLA Monitoring"
- Or import from: `monitoring/grafana/dashboards/telecom-sla-dashboard.json`

## Configuration

Application configuration is in `src/main/resources/application.properties`:

- **Database URL**: `jdbc:mysql://localhost:3306/telecom_sla` (overridden in Docker)
- **Database User**: `telecom_user`
- **Database Password**: `telecom_pass`
- **Server Port**: `8080`
- **JPA DDL Auto**: `update` (automatically creates/updates schema)
- **Actuator Endpoints**: health, info, metrics, prometheus

### Environment Variables (Docker Compose)

Container configuration automatically overrides database connection:

```yaml
SPRING_DATASOURCE_URL: jdbc:mysql://mysql:3306/telecom_sla
SPRING_DATASOURCE_USERNAME: telecom_user
SPRING_DATASOURCE_PASSWORD: telecom_pass
SPRING_JPA_HIBERNATE_DDL_AUTO: update
```

## Database Access

**Connect to MySQL in Docker**
```bash
docker exec -it telecom-mysql mysql -u telecom_user -ptelecom_pass telecom_sla
```

**Query service orders**
```sql
SELECT order_id, customer_name, service_type, status, sla_compliant
FROM service_orders
ORDER BY order_date DESC;
```

**Check SLA violations**
```sql
SELECT order_id, customer_name, current_latency_ms, sla_latency_ms, sla_compliant
FROM service_orders
WHERE sla_compliant = FALSE;
```

## Development

### Build Workflow

The application uses a **two-stage build process**:

1. **Build Stage** (Docker container with Maven + JDK 21)
   ```bash
   ./build.sh
   ```
   - Compiles Java code in isolated Docker container
   - Runs Maven build with cached dependencies
   - Extracts JAR to `target/telecom-service-app.jar`
   - Build time: ~65s (first run), ~2s (cached)

2. **Runtime Stage** (Minimal JRE-only image)
   ```bash
   ./deploy.sh deploy
   ```
   - Copies pre-built JAR into lightweight Eclipse Temurin JRE image
   - Final image size: ~496MB (vs 968MB with MySQL embedded)
   - Build time: ~3s

**Benefits:**
- ✅ Fast local compilation (~2s with cache)
- ✅ Smaller runtime images (no Maven, no build tools)
- ✅ Reproducible builds (consistent Docker environment)
- ✅ Faster deployments (separate build/runtime layers)

### Build Commands

```bash
# Clean build
./build.sh

# Manual Maven build
mvn clean package -DskipTests

# Build Docker image only
docker-compose build
```

### Run Tests
```bash
# Using Maven
mvn test

# Run specific test
mvn test -Dtest=ServiceOrderServiceTest
```

## Docker Architecture

### Multi-Container Setup

**Services:**
1. **telecom-mysql** - MySQL 8.0 database
   - Port: 3306
   - Volume: `mysql_data` (persistent)
   - Health check: mysqladmin ping

2. **telecom-app** - Spring Boot application  
   - Port: 8080
   - Depends on: mysql (healthy)
   - Health check: `/actuator/health`
   - Size: 496MB (JRE-only)

3. **telecom-prometheus** - Metrics collection
   - Port: 9090
   - Scrape interval: 10s
   - Volume: `prometheus_data`

4. **telecom-grafana** - Visualization
   - Port: 3000
   - Pre-configured datasource & dashboard
   - Volume: `grafana_data`

**Network:** All containers on `telecom-network` bridge

**Volumes:**
- `mysql_data` - Database persistence
- `prometheus_data` - Metrics history  
- `grafana_data` - Dashboards & settings

## Service Order Lifecycle

### Automated State Transitions

When a service order is created, it automatically progresses through stages:

```
PENDING (initial)
   ↓ (immediately)
ONAP_ORCHESTRATING (4s orchestration)
   ↓ (5s timeout)
NETCONF_PROVISIONING (6s provisioning)
   ↓ (7s timeout)
ACTIVE (2s activation)
   ↓ (3s timeout)
SLA Monitoring (continuous)
```

**Total Time to Active:** ~27 seconds

### Manual State Changes

- **ACTIVE** → **SUSPENDED**: `PUT /suspend` endpoint
- **SUSPENDED** → **ACTIVE**: `PUT /resume` endpoint
- **ANY** → **CANCELLED**: `DELETE /{orderId}` endpoint
- **ANY** → **FAILED**: Automatic on errors

### Status Definitions

- **PENDING** - Initial state when order is created
- **ONAP_ORCHESTRATING** - ONAP creating VNF instance (stub)
- **NETCONF_PROVISIONING** - NETCONF configuring network device (stub)
- **ACTIVE** - Service operational and monitoring SLA
- **SLA_VIOLATION** - Metrics violate SLA requirements
- **SUSPENDED** - Manually suspended (maintenance, etc.)
- **CANCELLED** - Terminated by customer request
- **FAILED** - Orchestration or provisioning error

## Ports

- **3000**: Grafana dashboard UI
- **3306**: MySQL database
- **8080**: Spring Boot application API
- **9090**: Prometheus metrics & UI

## Troubleshooting

**Application won't start:**
```bash
# Check container logs
docker logs telecom-app

# Check MySQL is healthy
docker-compose ps

# Restart containers
./deploy.sh restart
```

**Metrics not showing in Prometheus:**
```bash
# Verify metrics endpoint
curl http://localhost:8080/actuator/prometheus | grep service_orders

# Check Prometheus targets
curl http://localhost:9090/api/v1/targets
```

**Grafana dashboard missing:**
```bash
# Restart Grafana
docker restart telecom-grafana

# Check dashboard file
docker exec telecom-grafana ls /var/lib/grafana/dashboards/
```

## Project Structure

```
.
├── build.sh                          # Build script (Docker-based compilation)
├── deploy.sh                         # Deployment script
├── docker-compose.yml                # Multi-container orchestration
├── Dockerfile                        # Runtime image (JRE-only)
├── Dockerfile.build                  # Build image (Maven + JDK)
├── pom.xml                           # Maven dependencies
├── monitoring/
│   ├── prometheus.yml               # Prometheus config
│   └── grafana/
│       ├── provisioning/            # Auto-provisioning configs
│       └── dashboards/              # Dashboard JSON
├── src/
│   └── main/
│       ├── java/com/telecom/sla/
│       │   ├── TelecomServiceApplication.java
│       │   ├── controller/
│       │   │   └── ServiceOrderController.java
│       │   ├── model/
│       │   │   └── ServiceOrder.java
│       │   ├── repository/
│       │   │   └── ServiceOrderRepository.java
│       │   └── service/
│       │       ├── ServiceOrderService.java
│       │       ├── ServiceOrderLifecycleHandler.java  # Lifecycle automation
│       │       ├── ONAPOrchestrationService.java      # Stub
│       │       ├── NetconfProvisioningService.java    # Stub
│       │       └── SlaMonitoringService.java          # Stub
│       └── resources/
│           ├── application.properties
│           └── schema.sql
└── target/
    └── telecom-service-app.jar      # Built artifact
```

## Future Enhancements

- [ ] Implement actual ONAP integration (replace stubs)
- [ ] Implement actual NETCONF integration (replace stubs)
- [ ] Add scheduled SLA monitoring tasks (periodic checks)
- [ ] Implement authentication & authorization (Spring Security)
- [ ] Add comprehensive unit and integration tests
- [ ] Add API documentation with Swagger/OpenAPI
- [ ] Implement event-driven architecture with Kafka/RabbitMQ
- [ ] Add alerting (Prometheus Alertmanager + PagerDuty/Slack)
- [ ] Implement distributed tracing (Jaeger/Zipkin)
- [ ] Add rate limiting and circuit breakers
- [ ] Multi-region deployment support

## License

Proprietary - Telecom SLA Service Orchestration
