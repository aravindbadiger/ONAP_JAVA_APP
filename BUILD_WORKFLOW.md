# Build & Deployment Workflow

## Overview

The Telecom SLA Service uses a **two-stage build process** for optimal development experience and production deployment.

## Build Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                    BUILD WORKFLOW                                │
└─────────────────────────────────────────────────────────────────┘

Stage 1: Compilation (Dockerfile.build)
┌──────────────────────────────────────────────────────────────┐
│  Docker Container: telecom-builder                           │
│  ┌────────────────────────────────────────────────────────┐  │
│  │ Eclipse Temurin JDK 21 + Maven 3.9.11                  │  │
│  │ ─────────────────────────────────────────────────────── │  │
│  │ 1. Install Maven                                        │  │
│  │ 2. Download dependencies (cached)                       │  │
│  │ 3. Compile Java code: mvn clean package                │  │
│  │ 4. Output: /build/target/telecom-service-app.jar       │  │
│  └────────────────────────────────────────────────────────┘  │
│                           ↓                                   │
│                Extract JAR to host                            │
│                           ↓                                   │
│            target/telecom-service-app.jar (~53MB)             │
└──────────────────────────────────────────────────────────────┘

Stage 2: Runtime Image (Dockerfile)
┌──────────────────────────────────────────────────────────────┐
│  Docker Image: telecom-app:latest                            │
│  ┌────────────────────────────────────────────────────────┐  │
│  │ Eclipse Temurin JRE 21 (minimal, no build tools)       │  │
│  │ ─────────────────────────────────────────────────────── │  │
│  │ 1. Copy pre-built JAR from target/                     │  │
│  │ 2. Configure health check                              │  │
│  │ 3. Run as non-root user (security)                     │  │
│  │ 4. Expose port 8080                                    │  │
│  └────────────────────────────────────────────────────────┘  │
│                                                               │
│  Final Size: ~496MB (vs 968MB with build tools)              │
└──────────────────────────────────────────────────────────────┘

Stage 3: Multi-Container Deployment (docker-compose.yml)
┌──────────────────────────────────────────────────────────────┐
│                                                               │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐       │
│  │   MySQL 8.0  │  │ Prometheus   │  │   Grafana    │       │
│  │  Port: 3306  │  │  Port: 9090  │  │  Port: 3000  │       │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘       │
│         │                  │                  │               │
│         └──────────────────┼──────────────────┘               │
│                            │                                  │
│                   ┌────────▼────────┐                         │
│                   │  Spring Boot    │                         │
│                   │  Port: 8080     │                         │
│                   │  telecom-app    │                         │
│                   └─────────────────┘                         │
│                                                               │
│  Network: telecom-network (bridge)                           │
│  Volumes: mysql_data, prometheus_data, grafana_data          │
└──────────────────────────────────────────────────────────────┘
```

## Quick Start

### One-Command Deploy
```bash
./build.sh && ./deploy.sh deploy
```

This will:
1. Compile Java code in Docker (65s first time, 2s cached)
2. Extract JAR to `target/telecom-service-app.jar`
3. Build runtime Docker image (496MB)
4. Start all 4 containers (MySQL, App, Prometheus, Grafana)
5. Show service status

## Step-by-Step Commands

### 1. Build Application

```bash
./build.sh
./deploy.sh start
# or
docker-compose up -d
```

Starts MySQL and application containers

### Stop Containers
```bash
./deploy.sh stop
# or
docker-compose down
``````

**What happens:**
1. Creates Docker container with JDK 21 + Maven
2. Downloads dependencies (~30s first time, cached after)
3. Compiles Java code with Maven
4. Packages into JAR file
5. Extracts JAR to `target/telecom-service-app.jar`

**Timing:**
- First build: ~65 seconds (downloads dependencies)
- Subsequent builds: ~2 seconds (uses cache)

**Output:**
```
target/telecom-service-app.jar (53MB)
```

### 2. Deploy Services

```bash
./deploy.sh deploy
```

**What happens:**
1. Builds runtime Docker image (JRE-only, 496MB)
2. Starts MySQL container (waits for healthy)
3. Starts Spring Boot application container
4. Starts Prometheus (metrics scraper)
5. Starts Grafana (dashboards)

**Timing:**
- First run: ~40 seconds (pulls images)
- Subsequent runs: ~10 seconds

### 3. Verify Deployment

```bash
./deploy.sh status
```

**Output:**
```
=== Container Status ===
telecom-app       HEALTHY   8080->8080
telecom-mysql     HEALTHY   3306->3306
telecom-prometheus UP       9090->9090
telecom-grafana    UP       3000->3000

=== Application Health ===
Status: UP
Database: UP
```

## Build Scripts

### build.sh

**Purpose:** Compile Java application in Docker container

**Key Features:**
- ✅ Isolated build environment (no local Maven/JDK needed)
- ✅ Dependency caching (fast subsequent builds)
- ✅ Extracts JAR to host filesystem
- ✅ Detailed build information and next steps

**Usage:**
```bash
./build.sh
```

### deploy.sh

**Purpose:** Orchestrate multi-container deployment

**Available Commands:**
```bash
./deploy.sh deploy     # Build images + start containers
./deploy.sh start      # Start existing containers
./deploy.sh stop       # Stop all containers
./deploy.sh restart    # Restart containers
./deploy.sh logs       # View application logs
./deploy.sh status     # Health check
./deploy.sh test       # Run API tests
./deploy.sh clean      # Remove containers + volumes
```

## Docker Files

### Dockerfile.build

**Purpose:** Build-time container with full JDK + Maven

**Layers (cached for speed):**
1. Base: Eclipse Temurin JDK 21
2. Install Maven 3.9.11
3. Copy pom.xml → download dependencies
4. Copy source code
5. Compile: `mvn clean package -DskipTests`

**Output:** `/build/target/telecom-service-app.jar`

### Dockerfile

**Purpose:** Runtime container with minimal JRE-only image

**Features:**
- Base: Eclipse Temurin JRE 21 (no build tools)
- Size: 496MB (vs 968MB with JDK)
- Security: Runs as non-root user
- Health check: `/actuator/health` every 30s
- JVM options: Configurable via `JAVA_OPTS`

### docker-compose.yml

**Purpose:** Multi-container orchestration

**Services Defined:**
1. **mysql** - Database (MySQL 8.0)
2. **app** - Spring Boot application
3. **prometheus** - Metrics collection
4. **grafana** - Visualization dashboards

**Networks:** `telecom-network` (bridge)

**Volumes:**
- `mysql_data` - Database persistence
- `prometheus_data` - Metrics history
- `grafana_data` - Dashboard configurations

## Workflow Benefits

### ✅ Separation of Concerns
- Build tools only in build container
- Runtime image stays minimal and secure

### ✅ Fast Iteration
- Local code changes → 2s rebuild (cached dependencies)
- No need to reinstall Maven locally

### ✅ Reproducible Builds
- Consistent Java 21 + Maven 3.9.11 environment
- Works on any machine with Docker

### ✅ Smaller Images
- Runtime: 496MB (JRE-only)
- vs Monolithic: 968MB (JDK + Maven)

### ✅ Better Security
- Runtime runs as non-root user
- Minimal attack surface (no build tools)

## Build Optimization

### Layer Caching Strategy

```dockerfile
# Dockerfile.build layer order (most stable → most changing)

1. Base image (rarely changes)
   FROM eclipse-temurin:21-jdk-jammy

2. System packages (rarely changes)
   RUN apt-get install maven

3. Maven config (changes when dependencies update)
   COPY pom.xml
   RUN mvn dependency:go-offline

4. Source code (changes frequently)
   COPY src ./src
   RUN mvn clean package
```

**Result:** Only rebuilds changed layers, not entire image

### Dependency Caching

Maven dependencies are downloaded once and cached:
- First build: Downloads ~200MB of dependencies
- Subsequent builds: Reuses cached dependencies
- Cache invalidates only when `pom.xml` changes

## Troubleshooting

### Build fails with "JAR not found"

```bash
# Clean and rebuild
rm -rf target/
docker rmi telecom-builder:latest
./build.sh
```

### Build is slow

```bash
# Check Docker resources (Settings → Resources)
# Recommended: 4GB RAM, 2 CPUs minimum

# Check layer caching
docker images telecom-builder:latest
```

### Container fails to start

```bash
# Check logs
docker logs telecom-app

# Verify JAR exists
ls -lh target/telecom-service-app.jar

# Rebuild runtime image
docker-compose build app
```

## Development Workflow

### Local Development Loop

```bash
# 1. Make code changes
vim src/main/java/com/telecom/sla/...

# 2. Rebuild (fast with cache)
./build.sh

# 3. Redeploy
./deploy.sh restart

# 4. View logs
./deploy.sh logs

# 5. Test changes
curl http://localhost:8080/api/v1/service-orders
```

**Total time:** ~5 seconds (build + restart)

### Production Deployment

```bash
# 1. Build application
./build.sh

# 2. Deploy full stack
./deploy.sh deploy

# 3. Verify health
./deploy.sh status

# 4. Access monitoring
open http://localhost:3000  # Grafana
open http://localhost:9090  # Prometheus
```

## Monitoring Build Performance

### Track Build Times

```bash
# Time the build
time ./build.sh
```

**Expected:**
- First build: ~60-70s
- Cached build: ~2-3s

### Check Image Sizes

```bash
docker images | grep telecom
```

**Expected:**
```
telecom-app        latest   496MB   (runtime)
telecom-builder    latest   1.2GB   (build-only)
```

## Prerequisites

### Required Software
- **Docker Desktop**: 4GB RAM, 2 CPUs minimum
- **Git**: For version control

**That's it!** No need for local Java or Maven installations.

### Verify Installation
```bash
# Check Docker
docker --version        # Docker 20.10+
docker-compose --version  # 1.29+

# Verify resources
docker info | grep -E 'CPUs|Total Memory'
```

## Environment Variables

The application uses these environment variables (configured in docker-compose.yml):

```yaml
# Database Connection
SPRING_DATASOURCE_URL: jdbc:mysql://mysql:3306/telecom_sla
SPRING_DATASOURCE_USERNAME: telecom_user
SPRING_DATASOURCE_PASSWORD: telecom_pass

# JPA Settings
SPRING_JPA_HIBERNATE_DDL_AUTO: update
SPRING_JPA_SHOW_SQL: false

# JVM Options (Dockerfile)
JAVA_OPTS: -Xmx512m -Xms256m

# Ports
APP_PORT: 8080
MYSQL_PORT: 3306
PROMETHEUS_PORT: 9090
GRAFANA_PORT: 3000
```

## CI/CD Integration

For automated pipelines, use this sequence:

```bash
# 1. Build application
./build.sh

# 2. Build and deploy stack
./deploy.sh deploy

# 3. Health check
./deploy.sh status

# 4. Run tests
./deploy.sh test

# 5. (Optional) Push images
docker tag telecom-app:latest registry.example.com/telecom-app:v1.0.0
docker push registry.example.com/telecom-app:v1.0.0
```

## Summary

The build workflow provides:
- 🚀 **Fast builds** (2s with cache)
- 📦 **Small images** (496MB runtime)
- 🔒 **Secure runtime** (non-root, JRE-only)
- ♻️ **Reproducible** (Docker isolation)
- 🔧 **Easy to use** (simple scripts)

All controlled through two scripts:
- `./build.sh` - Compile application
- `./deploy.sh` - Deploy services

## Additional Resources

- **README.md**: Complete application documentation
- **API Endpoints**: See README.md for full API reference
- **Monitoring**: Prometheus (port 9090), Grafana (port 3000)
- **Database**: MySQL (port 3306), credentials in docker-compose.yml
