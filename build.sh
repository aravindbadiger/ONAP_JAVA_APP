#!/bin/bash
set -e

echo "========================================="
echo "Telecom Service - Build Application"
echo "Java 21 | Spring Boot 3.3.5 | Maven"
echo "========================================="
echo ""

# Function to display build info
show_info() {
    echo "📋 Build Configuration:"
    echo "  - Build Tool: Maven 3.9.11"
    echo "  - Java Version: 21 (Eclipse Temurin JDK)"
    echo "  - Build Method: Docker container (isolated)"
    echo "  - Output: target/telecom-service-app.jar"
    echo ""
}

# Function to build in Docker container
build_in_container() {
    echo "🐳 Building application in Docker container..."
    echo "  - This compiles Java code in an isolated environment"
    echo "  - First build: ~65s (downloads dependencies)"
    echo "  - Subsequent builds: ~2s (uses Maven cache)"
    echo ""
    
    # Build using Docker build container
    docker build -f Dockerfile.build -t telecom-builder:latest .
    
    # Create target directory if it doesn't exist
    mkdir -p target
    
    # Extract JAR from build container to local target folder
    echo ""
    echo "📦 Extracting JAR file from build container..."
    CONTAINER_ID=$(docker create telecom-builder:latest)
    docker cp ${CONTAINER_ID}:/build/target/telecom-service-app.jar target/telecom-service-app.jar
    docker rm ${CONTAINER_ID}
}

# Function to verify build
verify_build() {
    if [ -f "target/telecom-service-app.jar" ]; then
        echo ""
        echo "========================================="
        echo "✅ Build successful!"
        echo "========================================="
        echo ""
        echo "JAR file created:"
        ls -lh target/telecom-service-app.jar
        echo ""
        echo "Build details:"
        echo "  - Size: $(ls -lh target/telecom-service-app.jar | awk '{print $5}')"
        echo "  - Location: target/telecom-service-app.jar"
        echo "  - Build method: Docker build container"
        echo "  - Java version: 21 (Eclipse Temurin)"
        echo ""
        echo "Next steps:"
        echo "  1. Deploy:       ./deploy.sh deploy"
        echo "  2. Or manually:  docker-compose build && docker-compose up -d"
        echo "  3. View logs:    ./deploy.sh logs"
        echo "  4. Check status: ./deploy.sh status"
        echo ""
        return 0
    else
        echo ""
        echo "❌ Build failed! JAR file not found."
        echo ""
        echo "Troubleshooting:"
        echo "  - Check Docker is running: docker ps"
        echo "  - Check build logs above for errors"
        echo "  - Try cleaning: rm -rf target && docker rmi telecom-builder:latest"
        echo ""
        exit 1
    fi
}

# Main execution
show_info
build_in_container
verify_build
