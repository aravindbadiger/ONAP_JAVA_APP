# Docker Deployment Guide

## 🎉 Full Stack Application Running in Docker!

Your Telecom SLA Service is running in a **4-container orchestrated environment**:
- ✅ **Java 21 LTS** runtime (Eclipse Temurin JRE)
- ✅ **Spring Boot 3.3.5** application with lifecycle automation
- ✅ **MySQL 8.0** database with persistent storage
- ✅ **Prometheus** metrics collection and monitoring
- ✅ **Grafana** dashboards for visualization
- ✅ **Health checks** on all containers
- ✅ **Custom metrics** for SLA tracking
- ✅ **Two-stage Docker build** (65s → 2s with cache)

## Quick Start

### Using Deploy Script (Recommended)
```bash
# Build application
./build.sh

# Deploy all services
./deploy.sh deploy

# Check status
./deploy.sh status

# View logs
./deploy.sh logs
```

### Manual Docker Compose
```bash
# Build application first
./build.sh

# Start all containers
docker-compose up -d

# Check status
docker-compose ps

# View logs
docker-compose logs -f
```

## Container Architecture

```
┌─────────────────────────────────────────────────────────┐
│                   Docker Compose Stack                  │
├─────────────────────────────────────────────────────────┤
│                                                         │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐ │
│  │   MySQL      │  │ Prometheus   │  │   Grafana    │ │
│  │   Port 3306  │  │  Port 9090   │  │  Port 3000   │ │
│  │   8.0        │  │              │  │              │ │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘ │
│         │                  │                  │         │
│         │                  │ (scrapes)        │         │
│         │                  │                  │         │
│         └──────────────────┼──────────────────┘         │
│                            ↓                            │
│                   ┌────────────────┐                    │
│                   │  Spring Boot   │                    │
│                   │  Port 8080     │                    │
│                   │  telecom-app   │                    │
│                   └────────────────┘                    │
│                                                         │
│  Network: telecom-network (bridge)                     │
│  Volumes: mysql_data, prometheus_data, grafana_data    │
└─────────────────────────────────────────────────────────┘
```

## Container Details

### 1. Application Container (telecom-app)
- **Port**: 8080
- **Health Check**: `http://localhost:8080/actuator/health` (every 30s)
- **Base Image**: eclipse-temurin:21-jre-jammy (496MB)
- **Build**: Two-stage (Dockerfile.build → extract JAR → Dockerfile)
- **Security**: Runs as non-root user (appuser:1001)
- **JVM Options**: Configurable via JAVA_OPTS (-Xmx512m -Xms256m)
- **Depends On**: MySQL (waits for healthy status)

### 2. MySQL Container (telecom-mysql)
- **Port**: 3306
- **Database**: telecom_sla
- **User**: telecom_user
- **Password**: telecom_pass
- **Base Image**: mysql:8.0
- **Volume**: mysql_data (persistent storage)
- **Health Check**: `mysqladmin ping` every 10s

### 3. Prometheus Container (telecom-prometheus)
- **Port**: 9090
- **Scrape Interval**: 10 seconds
- **Targets**: Spring Boot app (`http://app:8080/actuator/prometheus`)
- **Base Image**: prom/prometheus:latest
- **Volume**: prometheus_data (time-series data)
- **Config**: `monitoring/prometheus.yml`

### 4. Grafana Container (telecom-grafana)
- **Port**: 3000
- **Username**: admin
- **Password**: admin
- **Base Image**: grafana/grafana:latest
- **Volume**: grafana_data (dashboards & settings)
- **Datasource**: Auto-configured Prometheus
- **Dashboards**: Auto-provisioned at startup

## Access Points

| Service | URL | Credentials |
|---------|-----|-------------|
| **Application** | http://localhost:8080 | None |
| **Health Check** | http://localhost:8080/actuator/health | None |
| **Prometheus Metrics** | http://localhost:8080/actuator/prometheus | None |
| **MySQL Database** | localhost:3306 | telecom_user / telecom_pass |
| **Prometheus UI** | http://localhost:9090 | None |
| **Grafana** | http://localhost:3000 | admin / admin |

## Testing the Application

### Health Check
```bash
curl http://localhost:8080/actuator/health
```

Expected response:
```json
{
  "status": "UP",
  "components": {
    "db": { "status": "UP" },
    "diskSpace": { "status": "UP" },
    "ping": { "status": "UP" }
  }
}
```

### Create Service Order
```bash
curl -X POST http://localhost:8080/api/v1/service-orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST-001",
    "customerName": "Test Customer",
    "serviceType": "5G",
    "bandwidth": "1Gbps",
    "slaLatencyMs": 5.0,
    "slaUptime": 99.99,
    "slaThroughput": 1000.0
  }'
```

### Get All Service Orders
```bash
curl http://localhost:8080/api/v1/service-orders
```

### Get Specific Order
```bash
curl http://localhost:8080/api/v1/service-orders/SO-XXXXXXXX
```

### Get Customer Orders
```bash
curl http://localhost:8080/api/v1/service-orders/customer/CUST-001
```

### Suspend Order
```bash
curl -X POST http://localhost:8080/api/v1/service-orders/SO-XXXXXXXX/suspend
```

### Resume Order
```bash
curl -X POST http://localhost:8080/api/v1/service-orders/SO-XXXXXXXX/resume
```

### Check SLA Status
```bash
curl http://localhost:8080/api/v1/service-orders/SO-XXXXXXXX/sla-check
```

### Delete/Cancel Order
```bash
curl -X DELETE http://localhost:8080/api/v1/service-orders/SO-XXXXXXXX
```

## Database Access

### Connect to MySQL
```bash
docker exec -it telecom-mysql mysql -u telecom_user -ptelecom_pass telecom_sla
```

### Query Service Orders
```sql
SELECT order_id, customer_name, service_type, status 
FROM service_orders 
ORDER BY order_date DESC;
```

### Check Database Size
```sql
SELECT 
    table_name,
    table_rows,
    ROUND((data_length + index_length) / 1024 / 1024, 2) AS 'Size (MB)'
FROM information_schema.tables
WHERE table_schema = 'telecom_sla';
```

## Monitoring

### View Application Metrics
```bash
# All Prometheus metrics
curl http://localhost:8080/actuator/prometheus

# Custom SLA metrics
curl http://localhost:8080/actuator/prometheus | grep service_orders
```

**Custom Metrics Available:**
- `service_orders_created_total` - Total orders created
- `service_orders_activated_total` - Orders activated
- `service_orders_orchestrated_total` - Orders orchestrated
- `service_orders_provisioned_total` - Orders provisioned
- `service_orders_failed_total` - Failed orders
- `service_orders_suspended_total` - Suspended orders
- `service_orders_resumed_total` - Resumed orders
- `service_orders_sla_violations_total` - SLA violations
- `service_orders_pending` - Current pending orders (gauge)
- `service_orders_active` - Current active orders (gauge)
- `service_orders_suspended` - Current suspended orders (gauge)

### Prometheus UI
```bash
# Open Prometheus
open http://localhost:9090

# Query examples:
# - rate(service_orders_created_total[5m])
# - service_orders_active
# - service_orders_sla_violations_total
```

### Grafana Dashboards
```bash
# Open Grafana
open http://localhost:3000

# Login: admin / admin
# Dashboard: "Telecom SLA Service Monitor"
```

**Dashboard Panels:**
- Service Order Creation Rate
- Order Status Distribution
- Active Service Orders
- Pending Service Orders
- Suspended Service Orders
- Failed Orders
- SLA Violations
- HTTP Request Rate
- HTTP Error Rate
- Response Times (p50, p95, p99)
- JVM Memory Usage
- JVM Threads
- Database Connections

### View Application Info
```bash
curl http://localhost:8080/actuator/info
```

### Container Resource Usage
```bash
docker stats telecom-app telecom-mysql telecom-prometheus telecom-grafana
```

## Troubleshooting

### Container Won't Start
```bash
# Check logs
docker logs telecom-app
docker logs telecom-mysql
docker logs telecom-prometheus
docker logs telecom-grafana

# Or use deploy script
./deploy.sh logs

# Restart containers
docker-compose restart
# or
./deploy.sh restart
```

### Application Health Issues
```bash
# Check application health
curl http://localhost:8080/actuator/health

# Check if JAR exists
ls -lh target/telecom-service-app.jar

# Rebuild application
./build.sh
docker-compose up -d --build app
```

### Database Connection Issues
```bash
# Verify MySQL is healthy
docker exec telecom-mysql mysqladmin ping -h localhost -u root -proot_password

# Check network connectivity
docker exec telecom-app ping mysql

# View MySQL logs
docker logs telecom-mysql
```

### Prometheus Not Scraping
```bash
# Check Prometheus targets
open http://localhost:9090/targets

# Verify app metrics endpoint
curl http://localhost:8080/actuator/prometheus

# Check Prometheus config
cat monitoring/prometheus.yml

# Restart Prometheus
docker-compose restart prometheus
```

### Grafana Dashboard Missing
```bash
# Check provisioning
docker exec telecom-grafana ls /etc/grafana/provisioning/dashboards/
docker exec telecom-grafana ls /var/lib/grafana/dashboards/

# Verify dashboard JSON
cat monitoring/grafana/dashboards/telecom-sla-dashboard.json

# Restart Grafana
docker-compose restart grafana
```

### Reset Everything
```bash
# Stop and remove all containers and volumes
docker-compose down -v
# or
./deploy.sh clean

# Rebuild from scratch
./build.sh
./deploy.sh deploy
```

## Environment Variables

You can override configuration using environment variables in `docker-compose.yml`:

```yaml
app:
  environment:
    # Database Connection
    SPRING_DATASOURCE_URL: jdbc:mysql://mysql:3306/telecom_sla
    SPRING_DATASOURCE_USERNAME: telecom_user
    SPRING_DATASOURCE_PASSWORD: telecom_pass
    
    # JPA Settings
    SPRING_JPA_HIBERNATE_DDL_AUTO: update
    SPRING_JPA_SHOW_SQL: false
    
    # Logging
    LOGGING_LEVEL_COM_TELECOM_SLA: INFO
    
    # JVM Options
    JAVA_OPTS: "-Xmx512m -Xms256m"
```

## Build Workflow

The application uses a **two-stage Docker build** for optimal performance:

### Stage 1: Build (Dockerfile.build)
```bash
# Run build script
./build.sh

# What happens:
# 1. Creates build container with JDK 21 + Maven
# 2. Downloads dependencies (cached after first run)
# 3. Compiles Java code
# 4. Extracts JAR to target/telecom-service-app.jar

# Timing:
# - First build: ~65 seconds
# - Cached builds: ~2 seconds
```

### Stage 2: Runtime (Dockerfile)
```bash
# Build runtime image
docker-compose build app

# What happens:
# 1. Uses minimal JRE-only base image
# 2. Copies pre-built JAR from target/
# 3. Configures health check
# 4. Sets up non-root user
# 5. Creates 496MB runtime image (vs 968MB with JDK)
```

### Complete Deployment
```bash
# All-in-one command
./build.sh && ./deploy.sh deploy

# Or use deploy script commands:
./deploy.sh deploy     # Build + deploy everything
./deploy.sh start      # Start existing containers
./deploy.sh stop       # Stop containers
./deploy.sh restart    # Restart containers
./deploy.sh status     # Check health
./deploy.sh logs       # View logs
./deploy.sh test       # Run API tests
./deploy.sh clean      # Remove everything
```

## Production Deployment

### Security Considerations
1. **Change default passwords** in production
2. **Use secrets management** (Docker secrets, Vault)
3. **Enable SSL/TLS** for MySQL connections
4. **Configure firewall** rules
5. **Enable authentication** for REST API
6. **Secure Grafana** with proper authentication
7. **Use non-root users** (already implemented)
8. **Enable HTTPS** for application endpoints

### Recommended Changes for Production
```yaml
# docker-compose.yml
version: '3.8'

services:
  mysql:
    environment:
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
      MYSQL_PASSWORD: ${MYSQL_PASSWORD}
    volumes:
      - /path/to/persistent/storage:/var/lib/mysql
    restart: always
    
  app:
    environment:
      SPRING_PROFILES_ACTIVE: production
      SPRING_DATASOURCE_PASSWORD: ${MYSQL_PASSWORD}
      JAVA_OPTS: "-Xmx1g -Xms512m -XX:+UseG1GC"
    restart: always
    deploy:
      resources:
        limits:
          cpus: '2'
          memory: 2G
        reservations:
          cpus: '1'
          memory: 1G
  
  prometheus:
    restart: always
    volumes:
      - /path/to/prometheus/data:/prometheus
      
  grafana:
    environment:
      GF_SECURITY_ADMIN_PASSWORD: ${GRAFANA_ADMIN_PASSWORD}
      GF_SERVER_ROOT_URL: https://grafana.yourdomain.com
    restart: always
```

### Using Environment File
Create `.env` file:
```bash
MYSQL_ROOT_PASSWORD=secure_root_pass
MYSQL_PASSWORD=secure_user_pass
GRAFANA_ADMIN_PASSWORD=secure_admin_pass
```

Then reference in docker-compose.yml:
```yaml
env_file:
  - .env
```

## Backup and Restore

### Backup Database
```bash
docker exec telecom-mysql mysqldump -u telecom_user -ptelecom_pass telecom_sla > backup.sql
```

### Restore Database
```bash
cat backup.sql | docker exec -i telecom-mysql mysql -u telecom_user -ptelecom_pass telecom_sla
```

## Performance Tuning

### Adjust MySQL Configuration
Add to `docker-compose.yml`:
```yaml
mysql:
  command: 
    - --max-connections=200 
    - --innodb-buffer-pool-size=512M
    - --innodb-log-file-size=256M
```

### Adjust Application Resources
```yaml
app:
  environment:
    JAVA_OPTS: "-Xmx1g -Xms512m -XX:+UseG1GC -XX:MaxGCPauseMillis=200"
  deploy:
    resources:
      limits:
        cpus: '2'
        memory: 2G
```

### Optimize Prometheus Retention
```yaml
prometheus:
  command:
    - '--config.file=/etc/prometheus/prometheus.yml'
    - '--storage.tsdb.retention.time=30d'
    - '--storage.tsdb.retention.size=10GB'
```

## Network Details

The application uses a custom bridge network `telecom-network`:
- **mysql**: MySQL database hostname within Docker network
- **app**: Application hostname within Docker network
- **prometheus**: Prometheus hostname within Docker network
- **grafana**: Grafana hostname within Docker network
- **localhost:8080**: Application accessible from host
- **localhost:3306**: MySQL accessible from host
- **localhost:9090**: Prometheus accessible from host
- **localhost:3000**: Grafana accessible from host

### Network Inspection
```bash
# View network details
docker network inspect telecom-network

# List containers on network
docker network inspect telecom-network --format '{{range .Containers}}{{.Name}} {{end}}'
```

## Volume Management

### List Volumes
```bash
docker volume ls | grep telecom
# Expected output:
# onap_java_app_mysql_data
# onap_java_app_prometheus_data
# onap_java_app_grafana_data
```

### Inspect Volume
```bash
docker volume inspect onap_java_app_mysql_data
docker volume inspect onap_java_app_prometheus_data
docker volume inspect onap_java_app_grafana_data
```

### Backup Volumes
```bash
# Backup MySQL data
docker run --rm -v onap_java_app_mysql_data:/data -v $(pwd):/backup \
  ubuntu tar czf /backup/mysql_backup.tar.gz /data

# Backup Prometheus data
docker run --rm -v onap_java_app_prometheus_data:/data -v $(pwd):/backup \
  ubuntu tar czf /backup/prometheus_backup.tar.gz /data

# Backup Grafana data
docker run --rm -v onap_java_app_grafana_data:/data -v $(pwd):/backup \
  ubuntu tar czf /backup/grafana_backup.tar.gz /data
```

### Restore Volumes
```bash
# Restore MySQL data
docker run --rm -v onap_java_app_mysql_data:/data -v $(pwd):/backup \
  ubuntu tar xzf /backup/mysql_backup.tar.gz -C /data --strip 1
```

### Remove Volumes
```bash
# Stop containers first
docker-compose down

# Remove specific volume
docker volume rm onap_java_app_mysql_data

# Remove all volumes
docker-compose down -v
# or
./deploy.sh clean
```

## Useful Commands

### Deploy Script Commands
```bash
./deploy.sh deploy     # Build and start all containers
./deploy.sh start      # Start existing containers
./deploy.sh stop       # Stop all containers
./deploy.sh restart    # Restart containers
./deploy.sh logs       # View application logs
./deploy.sh status     # Health check all services
./deploy.sh test       # Run API tests
./deploy.sh clean      # Remove containers and volumes
```

### Docker Compose Commands
```bash
# View all containers
docker-compose ps -a

# Restart specific service
docker-compose restart app
docker-compose restart prometheus

# View container details
docker inspect telecom-app

# Execute command in container
docker exec -it telecom-app bash
docker exec -it telecom-mysql mysql -u telecom_user -ptelecom_pass telecom_sla

# Follow logs from all services
docker-compose logs -f

# Follow logs from specific service
docker-compose logs -f app
docker-compose logs -f prometheus

# Build without cache
docker-compose build --no-cache

# View resource usage
docker stats

# Prune unused resources
docker system prune -a --volumes
```

### Container Shell Access
```bash
# Application container
docker exec -it telecom-app sh

# MySQL container
docker exec -it telecom-mysql bash

# Prometheus container
docker exec -it telecom-prometheus sh

# Grafana container
docker exec -it telecom-grafana bash
```

## Success Verification

✅ **Containers Running**
```bash
$ docker-compose ps
NAME                  STATUS
telecom-app           Up (healthy)
telecom-mysql         Up (healthy)
telecom-prometheus    Up
telecom-grafana       Up
```

✅ **Health Check Passing**
```bash
$ curl localhost:8080/actuator/health
{"status":"UP","components":{"db":{"status":"UP"}}}
```

✅ **Database Connected**
```bash
$ curl localhost:8080/actuator/health | grep "db.*UP"
"db":{"status":"UP"}
```

✅ **API Responding**
```bash
$ curl localhost:8080/api/v1/service-orders
[...]
```

✅ **Prometheus Scraping**
```bash
$ curl localhost:9090/api/v1/targets | grep "telecom-service.*up"
# Or visit: http://localhost:9090/targets
# Both targets should show "UP"
```

✅ **Grafana Accessible**
```bash
$ curl -I localhost:3000
HTTP/1.1 302 Found
# Or visit: http://localhost:3000
# Login with admin/admin
```

✅ **Custom Metrics Working**
```bash
$ curl localhost:8080/actuator/prometheus | grep service_orders
service_orders_created_total 2.0
service_orders_active 2.0
service_orders_pending 0.0
...
```

## Lifecycle Automation

The application includes **automated lifecycle handlers** that move service orders through states:

### State Flow
```
PENDING → ONAP_ORCHESTRATING (5s) → NETCONF_PROVISIONING (7s) → ACTIVE (3s)
```

### Monitoring Lifecycle
```bash
# Create an order
ORDER_ID=$(curl -X POST http://localhost:8080/api/v1/service-orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST-001",
    "customerName": "Test Customer",
    "serviceType": "5G",
    "bandwidth": "1Gbps",
    "slaLatencyMs": 5.0,
    "slaUptime": 99.99,
    "slaThroughput": 1000.0
  }' | jq -r '.orderId')

# Watch it progress through states (every 2 seconds)
watch -n 2 "curl -s http://localhost:8080/api/v1/service-orders/$ORDER_ID | jq '.status'"

# Check metrics
curl -s http://localhost:8080/actuator/prometheus | grep service_orders
```

## Next Steps

1. ✅ **Explore Grafana dashboards** - http://localhost:3000
   - View real-time SLA metrics
   - Monitor service order lifecycle
   - Track HTTP performance
   - Observe JVM metrics

2. ✅ **Query Prometheus** - http://localhost:9090
   - Run PromQL queries
   - Visualize time-series data
   - Set up alerting rules
   - Export metrics data

3. ✅ **Test lifecycle automation** 
   - Create service orders via API
   - Watch automatic state transitions
   - Monitor metrics in real-time
   - Test suspend/resume operations

4. ✅ **Add more service orders**
   - Use API endpoints
   - Test different service types
   - Verify SLA parameters
   - Monitor in Grafana

5. 📝 **Set up CI/CD pipeline**
   - Automate builds with GitHub Actions
   - Deploy to production
   - Version Docker images
   - Implement blue-green deployment

6. 🔐 **Enhance security**
   - Add API authentication (OAuth2/JWT)
   - Enable HTTPS/TLS
   - Implement rate limiting
   - Set up secret management

7. 📊 **Add alerting**
   - Configure Prometheus alerts
   - Set up Grafana notifications
   - Monitor SLA violations
   - Track system health

8. 📦 **Scale the application**
   - Add load balancer
   - Deploy multiple app instances
   - Implement session management
   - Set up database replication

## Additional Resources

- **README.md**: Complete application documentation with API reference
- **BUILD_WORKFLOW.md**: Detailed build process and optimization guide
- **Prometheus Docs**: https://prometheus.io/docs/
- **Grafana Docs**: https://grafana.com/docs/
- **Spring Boot Actuator**: https://docs.spring.io/spring-boot/docs/current/reference/html/actuator.html

---

**Your full-stack application is now operational with complete observability! 🚀**

**Quick Reference:**
- Application: http://localhost:8080
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3000 (admin/admin)
- MySQL: localhost:3306 (telecom_user/telecom_pass)
