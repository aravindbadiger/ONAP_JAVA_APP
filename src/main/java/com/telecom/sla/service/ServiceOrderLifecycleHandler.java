package com.telecom.sla.service;

import com.telecom.sla.model.ServiceOrder;
import com.telecom.sla.model.ServiceOrder.OrderStatus;
import com.telecom.sla.repository.ServiceOrderRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@Slf4j
public class ServiceOrderLifecycleHandler {

    private final ServiceOrderRepository orderRepository;
    private final ONAPOrchestrationService onapService;
    private final NetconfProvisioningService netconfService;
    private final MeterRegistry meterRegistry;

    // Metrics
    private final Counter ordersCreatedCounter;
    private final Counter onapOrchestrationCounter;
    private final Counter netconfProvisioningCounter;
    private final Counter ordersActivatedCounter;
    private final Counter ordersFailedCounter;
    private final Counter ordersSuspendedCounter;
    private final Counter ordersResumedCounter;
    private final Counter slaViolationsCounter;
    private final AtomicInteger pendingOrdersGauge;
    private final AtomicInteger activeOrdersGauge;
    private final AtomicInteger suspendedOrdersGauge;

    public ServiceOrderLifecycleHandler(
            ServiceOrderRepository orderRepository,
            ONAPOrchestrationService onapService,
            NetconfProvisioningService netconfService,
            MeterRegistry meterRegistry) {
        this.orderRepository = orderRepository;
        this.onapService = onapService;
        this.netconfService = netconfService;
        this.meterRegistry = meterRegistry;

        // Initialize counters
        this.ordersCreatedCounter = Counter.builder("service_orders_created_total")
                .description("Total number of service orders created")
                .register(meterRegistry);

        this.onapOrchestrationCounter = Counter.builder("service_orders_onap_orchestration_total")
                .description("Total number of ONAP orchestrations")
                .register(meterRegistry);

        this.netconfProvisioningCounter = Counter.builder("service_orders_netconf_provisioning_total")
                .description("Total number of NETCONF provisioning operations")
                .register(meterRegistry);

        this.ordersActivatedCounter = Counter.builder("service_orders_activated_total")
                .description("Total number of service orders activated")
                .register(meterRegistry);

        this.ordersFailedCounter = Counter.builder("service_orders_failed_total")
                .description("Total number of service orders failed")
                .register(meterRegistry);

        this.ordersSuspendedCounter = Counter.builder("service_orders_suspended_total")
                .description("Total number of service orders suspended")
                .register(meterRegistry);

        this.ordersResumedCounter = Counter.builder("service_orders_resumed_total")
                .description("Total number of service orders resumed")
                .register(meterRegistry);

        this.slaViolationsCounter = Counter.builder("service_orders_sla_violations_total")
                .description("Total number of SLA violations detected")
                .register(meterRegistry);

        // Initialize gauges
        this.pendingOrdersGauge = new AtomicInteger(0);
        Gauge.builder("service_orders_pending", pendingOrdersGauge, AtomicInteger::get)
                .description("Number of pending service orders")
                .register(meterRegistry);

        this.activeOrdersGauge = new AtomicInteger(0);
        Gauge.builder("service_orders_active", activeOrdersGauge, AtomicInteger::get)
                .description("Number of active service orders")
                .register(meterRegistry);

        this.suspendedOrdersGauge = new AtomicInteger(0);
        Gauge.builder("service_orders_suspended", suspendedOrdersGauge, AtomicInteger::get)
                .description("Number of suspended service orders")
                .register(meterRegistry);

        // Update gauges on startup
        updateOrderGauges();
    }

    private void updateOrderGauges() {
        try {
            long pending = orderRepository.countByStatus(OrderStatus.PENDING);
            long active = orderRepository.countByStatus(OrderStatus.ACTIVE);
            long suspended = orderRepository.countByStatus(OrderStatus.SUSPENDED);

            pendingOrdersGauge.set((int) pending);
            activeOrdersGauge.set((int) active);
            suspendedOrdersGauge.set((int) suspended);
        } catch (Exception e) {
            log.error("Failed to update order gauges", e);
        }
    }

    /**
     * Handles the complete lifecycle of a service order asynchronously
     */
    @Async
    @Transactional
    public void handleOrderLifecycle(String orderId) {
        try {
            ServiceOrder order = orderRepository.findByOrderId(orderId)
                    .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

            log.info("Starting lifecycle handling for order: {}", orderId);
            ordersCreatedCounter.increment();
            updateOrderGauges();

            // Stage 1: PENDING -> ONAP_ORCHESTRATING
            transitionToOnapOrchestration(order);
            waitWithTimeout(5000); // 5 seconds timeout

            // Stage 2: ONAP_ORCHESTRATING -> NETCONF_PROVISIONING
            transitionToNetconfProvisioning(order);
            waitWithTimeout(7000); // 7 seconds timeout

            // Stage 3: NETCONF_PROVISIONING -> ACTIVE
            transitionToActive(order);
            waitWithTimeout(3000); // 3 seconds timeout

            // Stage 4: Monitor SLA (ongoing)
            monitorSla(order);

        } catch (Exception e) {
            log.error("Error in lifecycle handling for order: {}", orderId, e);
            handleFailure(orderId, e.getMessage());
        }
    }

    /**
     * Transition from PENDING to ONAP_ORCHESTRATING
     */
    @Transactional
    public void transitionToOnapOrchestration(ServiceOrder order) {
        try {
            log.info("Transitioning order {} to ONAP_ORCHESTRATING", order.getOrderId());
            
            order.setStatus(OrderStatus.ONAP_ORCHESTRATING);
            orderRepository.save(order);
            onapOrchestrationCounter.increment();
            updateOrderGauges();
            
            // Simulate ONAP orchestration time
            Thread.sleep(4000);
            
            // Call ONAP to create VNF instance
            String vnfInstanceId = onapService.createServiceInstance(order);
            order.setVnfInstanceId(vnfInstanceId);
            order.setOrchestrationDetails("VNF created successfully at " + LocalDateTime.now());
            orderRepository.save(order);
            
            log.info("ONAP orchestration completed for order: {}", order.getOrderId());
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("ONAP orchestration interrupted", e);
        } catch (Exception e) {
            throw new RuntimeException("ONAP orchestration failed: " + e.getMessage(), e);
        }
    }

    /**
     * Transition from ONAP_ORCHESTRATING to NETCONF_PROVISIONING
     */
    @Transactional
    public void transitionToNetconfProvisioning(ServiceOrder order) {
        try {
            log.info("Transitioning order {} to NETCONF_PROVISIONING", order.getOrderId());
            
            order.setStatus(OrderStatus.NETCONF_PROVISIONING);
            orderRepository.save(order);
            netconfProvisioningCounter.increment();
            updateOrderGauges();
            
            // Simulate NETCONF provisioning time
            Thread.sleep(6000);
            
            // Configure network device via NETCONF
            String deviceId = netconfService.provisionService(order);
            order.setNetconfDeviceId(deviceId);
            orderRepository.save(order);
            
            log.info("NETCONF provisioning completed for order: {}", order.getOrderId());
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("NETCONF provisioning interrupted", e);
        } catch (Exception e) {
            throw new RuntimeException("NETCONF provisioning failed: " + e.getMessage(), e);
        }
    }

    /**
     * Transition from NETCONF_PROVISIONING to ACTIVE
     */
    @Transactional
    public void transitionToActive(ServiceOrder order) {
        try {
            log.info("Transitioning order {} to ACTIVE", order.getOrderId());
            
            // Simulate activation time
            Thread.sleep(2000);
            
            order.setStatus(OrderStatus.ACTIVE);
            order.setActivationDate(LocalDateTime.now());
            order.setLastMonitoredDate(LocalDateTime.now());
            order.setSlaCompliant(true);
            orderRepository.save(order);
            ordersActivatedCounter.increment();
            updateOrderGauges();
            
            log.info("Service order {} is now ACTIVE", order.getOrderId());
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Activation interrupted", e);
        } catch (Exception e) {
            throw new RuntimeException("Activation failed: " + e.getMessage(), e);
        }
    }

    /**
     * Monitor SLA compliance
     */
    @Transactional
    public void monitorSla(ServiceOrder order) {
        log.info("Starting SLA monitoring for order: {}", order.getOrderId());
        
        // Simulate initial SLA metrics
        order.setCurrentLatencyMs(order.getSlaLatencyMs() * 0.8); // 80% of SLA
        order.setCurrentUptime(order.getSlaUptime() * 0.99); // 99% of SLA target
        order.setCurrentThroughput(order.getSlaThroughput() * 0.95); // 95% of SLA
        order.setLastMonitoredDate(LocalDateTime.now());
        orderRepository.save(order);
        
        log.info("SLA monitoring initialized for order: {}", order.getOrderId());
    }

    /**
     * Handle failure and transition to FAILED state
     */
    @Transactional
    public void handleFailure(String orderId, String errorMessage) {
        try {
            ServiceOrder order = orderRepository.findByOrderId(orderId)
                    .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
            
            log.error("Order {} failed: {}", orderId, errorMessage);
            
            order.setStatus(OrderStatus.FAILED);
            order.setNotes("Failed: " + errorMessage + " at " + LocalDateTime.now());
            orderRepository.save(order);
            
        } catch (Exception e) {
            log.error("Error handling failure for order: {}", orderId, e);
        }
    }

    /**
     * Manually suspend a service order
     */
    @Transactional
    public void suspendOrder(String orderId, String reason) {
        ServiceOrder order = orderRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
        
        log.warn("Suspending order {}: {}", orderId, reason);
        
        order.setStatus(OrderStatus.SUSPENDED);
        order.setNotes("Suspended: " + reason + " at " + LocalDateTime.now());
        orderRepository.save(order);
        ordersSuspendedCounter.increment();
        updateOrderGauges();
    }

    /**
     * Resume a suspended order
     */
    @Transactional
    public void resumeOrder(String orderId) {
        ServiceOrder order = orderRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
        
        if (order.getStatus() != OrderStatus.SUSPENDED) {
            throw new RuntimeException("Cannot resume order that is not suspended");
        }
        
        log.info("Resuming order {}", orderId);
        
        order.setStatus(OrderStatus.ACTIVE);
        order.setLastMonitoredDate(LocalDateTime.now());
        order.setNotes("Resumed at " + LocalDateTime.now());
        orderRepository.save(order);
        ordersResumedCounter.increment();
        updateOrderGauges();
    }

    /**
     * Check and update SLA compliance
     */
    @Transactional
    public void checkSlaCompliance(String orderId) {
        ServiceOrder order = orderRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
        
        if (order.getStatus() != OrderStatus.ACTIVE) {
            log.debug("Skipping SLA check for non-active order: {}", orderId);
            return;
        }
        
        boolean isCompliant = true;
        StringBuilder violations = new StringBuilder();
        
        // Check latency
        if (order.getCurrentLatencyMs() != null && order.getCurrentLatencyMs() > order.getSlaLatencyMs()) {
            isCompliant = false;
            violations.append(String.format("Latency: %.2fms > %.2fms; ", 
                    order.getCurrentLatencyMs(), order.getSlaLatencyMs()));
        }
        
        // Check uptime
        if (order.getCurrentUptime() != null && order.getCurrentUptime() < order.getSlaUptime()) {
            isCompliant = false;
            violations.append(String.format("Uptime: %.3f%% < %.3f%%; ", 
                    order.getCurrentUptime(), order.getSlaUptime()));
        }
        
        // Check throughput
        if (order.getCurrentThroughput() != null && order.getCurrentThroughput() < order.getSlaThroughput()) {
            isCompliant = false;
            violations.append(String.format("Throughput: %.2f < %.2f Mbps; ", 
                    order.getCurrentThroughput(), order.getSlaThroughput()));
        }
        
        order.setSlaCompliant(isCompliant);
        order.setLastMonitoredDate(LocalDateTime.now());
        
        if (!isCompliant) {
            log.warn("SLA violation detected for order {}: {}", orderId, violations);
            order.setStatus(OrderStatus.SLA_VIOLATION);
            order.setNotes("SLA Violations: " + violations + " at " + LocalDateTime.now());
            slaViolationsCounter.increment();
            updateOrderGauges();
        }
        
        orderRepository.save(order);
    }

    /**
     * Utility method for timeout between stages
     */
    private void waitWithTimeout(long milliseconds) {
        try {
            log.debug("Waiting for {} ms before next stage", milliseconds);
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Wait interrupted", e);
        }
    }
}
