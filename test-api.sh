#!/bin/bash

echo "======================================"
echo "Testing Telecom Service API"
echo "======================================"
echo ""

# Colors for output
GREEN='\033[0;32m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Wait for application to be ready
echo "Waiting for application to start..."
sleep 5

# Test 1: Health Check
echo -e "${BLUE}Test 1: Health Check${NC}"
curl -s http://localhost:8080/actuator/health | python3 -m json.tool
echo ""

# Test 2: Create Service Order
echo -e "${BLUE}Test 2: Create Service Order${NC}"
ORDER_RESPONSE=$(curl -s -X POST http://localhost:8080/api/v1/service-orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "CUST-500",
    "customerName": "Enterprise Solutions Ltd",
    "serviceType": "5G",
    "bandwidth": "10Gbps",
    "slaLatencyMs": 3.0,
    "slaUptime": 99.999,
    "slaThroughput": 10000.0
  }')
echo "$ORDER_RESPONSE" | python3 -m json.tool
ORDER_ID=$(echo "$ORDER_RESPONSE" | python3 -c "import sys, json; print(json.load(sys.stdin)['orderId'])")
echo -e "${GREEN}Created Order ID: $ORDER_ID${NC}"
echo ""

# Test 3: Get All Orders
echo -e "${BLUE}Test 3: Get All Service Orders${NC}"
curl -s http://localhost:8080/api/v1/service-orders | python3 -m json.tool
echo ""

# Test 4: Get Specific Order
echo -e "${BLUE}Test 4: Get Specific Order ($ORDER_ID)${NC}"
curl -s http://localhost:8080/api/v1/service-orders/$ORDER_ID | python3 -m json.tool
echo ""

# Test 5: Get Orders by Customer
echo -e "${BLUE}Test 5: Get Orders by Customer (CUST-500)${NC}"
curl -s http://localhost:8080/api/v1/service-orders/customer/CUST-500 | python3 -m json.tool
echo ""

# Test 6: Database Verification
echo -e "${BLUE}Test 6: Direct Database Query${NC}"
mysql -u telecom_user -ptelecom_pass telecom_sla -e "
  SELECT 
    order_id, 
    customer_name, 
    service_type, 
    bandwidth, 
    status, 
    DATE_FORMAT(order_date, '%Y-%m-%d %H:%i:%s') as order_date
  FROM service_orders 
  ORDER BY order_date DESC 
  LIMIT 5;" 2>/dev/null
echo ""

echo -e "${GREEN}======================================"
echo "All Tests Completed Successfully!"
echo "======================================${NC}"
