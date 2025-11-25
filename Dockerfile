# ============================================
# Runtime Image - Spring Boot Application
# ============================================
# Purpose: Minimal runtime container for running Java application
# Base: Eclipse Temurin JRE 21 (Debian Jammy)
# Size: ~496MB (JRE-only, no build tools)
# ============================================

FROM eclipse-temurin:21-jre-jammy

# Environment configuration
ENV DEBIAN_FRONTEND=noninteractive \
    JAVA_OPTS="-Xmx512m -Xms256m"

# Set working directory
WORKDIR /app

# Copy the pre-built JAR file from local target directory
# Note: JAR is built by Dockerfile.build and extracted by build.sh
# Expected size: ~53MB
COPY target/telecom-service-app.jar app.jar

# Verify JAR file exists and display info
RUN ls -lh /app/app.jar

# Expose application port
# 8080: Spring Boot HTTP API
EXPOSE 8080

# Health check
# Waits 60s for app startup, then checks every 30s
HEALTHCHECK --interval=30s --timeout=10s --retries=3 --start-period=60s \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

# Run as non-root user for security
RUN useradd -r -u 1001 -g root appuser && \
    chown -R appuser:root /app
USER appuser

# Start the Spring Boot application
# JVM options can be overridden via JAVA_OPTS environment variable
CMD ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]

# ============================================
# Environment Variables (Docker Compose):
# - SPRING_DATASOURCE_URL: MySQL connection
# - SPRING_DATASOURCE_USERNAME: Database user
# - SPRING_DATASOURCE_PASSWORD: Database password
# ============================================
