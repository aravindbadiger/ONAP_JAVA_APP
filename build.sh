#!/bin/bash
set -e

# Script usage information
usage() {
    echo "========================================="
    echo "Telecom Service - Build Script"
    echo "Java 21 | Spring Boot 3.3.5 | Maven"
    echo "========================================="
    echo ""
    echo "Usage: $0 [COMMAND]"
    echo ""
    echo "Commands:"
    echo "  build (default)  - Build the application JAR"
    echo "  clean            - Remove build artifacts (target/ folder)"
    echo "  clean-all        - Remove build artifacts + builder image"
    echo "  clean-full       - Full cleanup: artifacts + all images + containers"
    echo "  help             - Display this help message"
    echo ""
    echo "Examples:"
    echo "  $0               # Build application"
    echo "  $0 build         # Build application"
    echo "  $0 clean         # Clean build artifacts"
    echo "  $0 clean-all     # Clean artifacts + builder image"
    echo "  $0 clean-full    # Full cleanup"
    echo ""
}

# Function to clean build artifacts
clean_artifacts() {
    echo "========================================="
    echo "🧹 Cleaning Build Artifacts"
    echo "========================================="
    echo ""
    
    if [ -d "target" ]; then
        echo "📦 Removing target/ directory..."
        rm -rf target
        echo "✅ Build artifacts removed"
    else
        echo "ℹ️  No build artifacts found (target/ doesn't exist)"
    fi
    echo ""
}

# Function to clean builder image
clean_builder() {
    echo "========================================="
    echo "🧹 Cleaning Builder Image"
    echo "========================================="
    echo ""
    
    clean_artifacts
    
    if docker images | grep -q "telecom-builder"; then
        echo "🐳 Removing builder image (telecom-builder:latest)..."
        docker rmi telecom-builder:latest 2>/dev/null || true
        echo "✅ Builder image removed"
    else
        echo "ℹ️  No builder image found"
    fi
    echo ""
}

# Function to perform full cleanup
clean_full() {
    echo "========================================="
    echo "🧹 Full Cleanup - All Images & Containers"
    echo "========================================="
    echo ""
    
    clean_artifacts
    
    # Stop and remove containers
    echo "🛑 Stopping and removing containers..."
    docker-compose down 2>/dev/null || true
    
    # Remove all related images
    echo "🐳 Removing Docker images..."
    
    # Remove builder image
    if docker images | grep -q "telecom-builder"; then
        docker rmi telecom-builder:latest 2>/dev/null || true
        echo "  ✓ Removed telecom-builder:latest"
    fi
    
    # Remove application image
    if docker images | grep -q "onap_java_app-telecom-service"; then
        docker rmi onap_java_app-telecom-service:latest 2>/dev/null || true
        echo "  ✓ Removed onap_java_app-telecom-service:latest"
    fi
    
    # Remove dangling images
    DANGLING=$(docker images -f "dangling=true" -q)
    if [ -n "$DANGLING" ]; then
        docker rmi $DANGLING 2>/dev/null || true
        echo "  ✓ Removed dangling images"
    fi
    
    echo ""
    echo "✅ Full cleanup completed"
    echo ""
    echo "Next steps:"
    echo "  - Run './build.sh' to rebuild the application"
    echo "  - Run './deploy.sh deploy' to rebuild and deploy"
    echo ""
}

# Function to display build info
show_info() {
    echo "========================================="
    echo "Telecom Service - Build Application"
    echo "Java 21 | Spring Boot 3.3.5 | Maven"
    echo "========================================="
    echo ""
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

# Parse command line arguments
COMMAND="${1:-build}"

case "$COMMAND" in
    build)
        show_info
        build_in_container
        verify_build
        ;;
    clean)
        clean_artifacts
        ;;
    clean-all)
        clean_builder
        ;;
    clean-full)
        clean_full
        ;;
    help|--help|-h)
        usage
        exit 0
        ;;
    *)
        echo "❌ Unknown command: $COMMAND"
        echo ""
        usage
        exit 1
        ;;
esac
