package com.telecom.sla.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "service_orders")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String orderId;

    @Column(nullable = false)
    private String customerId;

    @Column(nullable = false)
    private String customerName;

    @Column(nullable = false)
    private String serviceType; // e.g., "5G", "LTE", "FIBER", "VPN"

    @Column(nullable = false)
    private String bandwidth; // e.g., "100Mbps", "1Gbps"

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @Column(nullable = false)
    private Double slaLatencyMs; // SLA requirement for latency in milliseconds

    @Column(nullable = false)
    private Double slaUptime; // SLA requirement for uptime percentage (e.g., 99.99)

    @Column(nullable = false)
    private Double slaThroughput; // SLA requirement for throughput in Mbps

    private Double currentLatencyMs; // Current measured latency

    private Double currentUptime; // Current measured uptime

    private Double currentThroughput; // Current measured throughput

    @Column(nullable = false)
    private Boolean slaCompliant;

    private String vnfInstanceId; // Virtual Network Function instance from ONAP

    private String netconfDeviceId; // NETCONF device identifier

    @Column(length = 1000)
    private String orchestrationDetails; // JSON string with ONAP orchestration details

    @Column(nullable = false)
    private LocalDateTime orderDate;

    private LocalDateTime activationDate;

    private LocalDateTime lastMonitoredDate;

    @Column(length = 2000)
    private String notes;

    @PrePersist
    protected void onCreate() {
        orderDate = LocalDateTime.now();
        slaCompliant = true;
        if (status == null) {
            status = OrderStatus.PENDING;
        }
    }

    public enum OrderStatus {
        PENDING,
        ONAP_ORCHESTRATING,
        NETCONF_PROVISIONING,
        ACTIVE,
        SLA_VIOLATION,
        SUSPENDED,
        CANCELLED,
        FAILED
    }
}
