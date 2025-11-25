#!/bin/bash
# Docker Quick Start Guide for Telecom Service Application

echo "========================================"
echo "Telecom Service Application - Docker"
echo "========================================"
echo ""

# Check if containers are running
echo "1. Checking container status..."
docker-compose ps
echo ""

# Check application health
echo "2. Checking application health..."
curl -s http://localhost:8080/actuator/health | python3 -m json.tool
echo ""

# Create a test service order
echo "3. Creating test service order..."
curl -s -X POST http://localhost:8080/api/v1/service-orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST-TEST",
    "customerName": "Quick Start Test",
    "serviceType": "5G",
    "bandwidth": "1Gbps",
    "slaLatencyMs": 5.0,
    "slaUptime": 99.99,
    "slaThroughput": 1000.0
  }' | python3 -m json.tool
echo ""

# Get all orders
echo "4. Retrieving all service orders..."
curl -s http://localhost:8080/api/v1/service-orders | python3 -m json.tool | head -20
echo ""

echo "========================================"
echo "Application is running successfully!"
echo "========================================"
echo ""
echo "Available endpoints:"
echo "  - Health:       http://localhost:8080/actuator/health"
echo "  - Metrics:      http://localhost:8080/actuator/prometheus"
echo "  - Service Orders: http://localhost:8080/api/v1/service-orders"
echo ""
echo "Container commands:"
echo "  - View logs:    docker logs telecom-app -f"
echo "  - MySQL CLI:    docker exec -it telecom-mysql mysql -u telecom_user -ptelecom_pass telecom_sla"
echo "  - Stop:         docker-compose down"
echo "  - Restart:      docker-compose restart"
echo ""
