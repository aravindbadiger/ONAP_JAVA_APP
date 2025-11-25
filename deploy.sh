#!/bin/bash
set -e

echo "========================================="
echo "Telecom Service - Deployment"
echo "========================================="
echo ""

# Function to show usage
show_usage() {
    echo "Usage: $0 [command]"
    echo ""
    echo "Commands:"
    echo "  deploy         - Build Docker image and start containers"
    echo "  start          - Start Docker containers"
    echo "  stop           - Stop Docker containers"
    echo "  restart        - Restart Docker containers"
    echo "  logs           - View application logs"
    echo "  clean          - Stop containers and remove volumes"
    echo "  status         - Check application status"
    echo "  test           - Run quick API test"
    echo ""
    echo "Note: Use ./build.sh to compile Java code locally before deploying"
    echo ""
}

# Function to deploy application
deploy() {
    echo "🐳 Building Docker image..."
    docker-compose build
    echo "✅ Docker image built"
    echo ""
    start_containers
}

# Function to start containers
start_containers() {
    echo "🚀 Starting Docker containers..."
    docker-compose up -d
    echo "⏳ Waiting for application to start..."
    sleep 10
    echo "✅ Containers started"
    check_status
}

# Function to stop containers
stop_containers() {
    echo "🛑 Stopping Docker containers..."
    docker-compose down
    echo "✅ Containers stopped"
}

# Function to check status
check_status() {
    echo ""
    echo "=== Container Status ==="
    docker-compose ps
    echo ""
    
    if curl -s http://localhost:8080/actuator/health > /dev/null 2>&1; then
        echo "=== Application Health ==="
        curl -s http://localhost:8080/actuator/health | python3 -c "import sys, json; data=json.load(sys.stdin); print(f\"Status: {data['status']}\"); print(f\"Database: {data['components']['db']['status']}\")"
        echo ""
        echo "✅ Application is healthy and running"
        echo "🌐 Access at: http://localhost:8080"
    else
        echo "⚠️  Application not responding yet"
    fi
}

# Function to view logs
view_logs() {
    echo "📋 Viewing application logs (Ctrl+C to exit)..."
    docker-compose logs -f app
}

# Function to run tests
run_tests() {
    echo "🧪 Running API tests..."
    
    if ! curl -s http://localhost:8080/actuator/health > /dev/null 2>&1; then
        echo "❌ Application is not running!"
        exit 1
    fi
    
    echo "Testing health endpoint..."
    curl -s http://localhost:8080/actuator/health | python3 -m json.tool
    
    echo ""
    echo "Testing service orders endpoint..."
    curl -s http://localhost:8080/api/v1/service-orders | python3 -c "import sys, json; print(f\"Total Orders: {len(json.load(sys.stdin))}\")"
    
    echo "✅ API tests passed"
}

# Main script logic
case "$1" in
    deploy)
        deploy
        ;;
    start)
        start_containers
        ;;
    stop)
        stop_containers
        ;;
    restart)
        stop_containers
        start_containers
        ;;
    logs)
        view_logs
        ;;
    clean)
        echo "🧹 Cleaning up..."
        docker-compose down -v
        echo "✅ Cleanup complete"
        ;;
    status)
        check_status
        ;;
    test)
        run_tests
        ;;
    *)
        show_usage
        exit 1
        ;;
esac
