-- Create telecom_sla database if it doesn't exist
CREATE DATABASE IF NOT EXISTS telecom_sla CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE telecom_sla;

-- Create service_orders table
CREATE TABLE IF NOT EXISTS service_orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id VARCHAR(50) NOT NULL UNIQUE,
    customer_id VARCHAR(100) NOT NULL,
    customer_name VARCHAR(255) NOT NULL,
    service_type VARCHAR(50) NOT NULL COMMENT 'Service type: 5G, LTE, FIBER, VPN',
    bandwidth VARCHAR(50) NOT NULL COMMENT 'Bandwidth: 100Mbps, 1Gbps, etc.',
    status VARCHAR(50) NOT NULL COMMENT 'Order status',
    
    -- SLA Requirements
    sla_latency_ms DOUBLE NOT NULL COMMENT 'SLA requirement for latency in milliseconds',
    sla_uptime DOUBLE NOT NULL COMMENT 'SLA requirement for uptime percentage (e.g., 99.99)',
    sla_throughput DOUBLE NOT NULL COMMENT 'SLA requirement for throughput in Mbps',
    
    -- Current Metrics
    current_latency_ms DOUBLE NULL COMMENT 'Current measured latency',
    current_uptime DOUBLE NULL COMMENT 'Current measured uptime',
    current_throughput DOUBLE NULL COMMENT 'Current measured throughput',
    
    -- SLA Compliance
    sla_compliant BOOLEAN NOT NULL DEFAULT TRUE,
    
    -- Integration IDs
    vnf_instance_id VARCHAR(255) NULL COMMENT 'Virtual Network Function instance from ONAP',
    netconf_device_id VARCHAR(255) NULL COMMENT 'NETCONF device identifier',
    
    -- Orchestration Details
    orchestration_details TEXT NULL COMMENT 'JSON string with ONAP orchestration details',
    
    -- Timestamps
    order_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    activation_date DATETIME NULL,
    last_monitored_date DATETIME NULL,
    
    -- Additional Information
    notes VARCHAR(2000) NULL,
    
    -- Indexes for common queries
    INDEX idx_customer_id (customer_id),
    INDEX idx_order_id (order_id),
    INDEX idx_status (status),
    INDEX idx_sla_compliant (sla_compliant),
    INDEX idx_order_date (order_date),
    INDEX idx_activation_date (activation_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Service orders with SLA requirements and orchestration details';

-- Insert sample data for testing
INSERT INTO service_orders (
    order_id, customer_id, customer_name, service_type, bandwidth, status,
    sla_latency_ms, sla_uptime, sla_throughput, sla_compliant, order_date
) VALUES 
(
    'SO-TEST001', 'CUST-001', 'Acme Corporation', '5G', '1Gbps', 'PENDING',
    10.0, 99.99, 1000.0, TRUE, NOW()
),
(
    'SO-TEST002', 'CUST-002', 'TechStart Inc', 'FIBER', '500Mbps', 'ACTIVE',
    15.0, 99.95, 500.0, TRUE, DATE_SUB(NOW(), INTERVAL 7 DAY)
),
(
    'SO-TEST003', 'CUST-003', 'Global Telecom', 'LTE', '100Mbps', 'ACTIVE',
    20.0, 99.90, 100.0, TRUE, DATE_SUB(NOW(), INTERVAL 14 DAY)
);
