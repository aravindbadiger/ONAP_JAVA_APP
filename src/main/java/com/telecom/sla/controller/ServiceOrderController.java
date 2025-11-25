package com.telecom.sla.controller;

import com.telecom.sla.model.ServiceOrder;
import com.telecom.sla.service.ServiceOrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1/service-orders")
@RequiredArgsConstructor
@Slf4j
public class ServiceOrderController {

    private final ServiceOrderService serviceOrderService;

    @PostMapping
    public ResponseEntity<ServiceOrder> createServiceOrder(@Valid @RequestBody ServiceOrder order) {
        log.info("Received request to create service order for customer: {}", order.getCustomerName());
        ServiceOrder createdOrder = serviceOrderService.createServiceOrder(order);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdOrder);
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<ServiceOrder> getServiceOrder(@PathVariable String orderId) {
        log.info("Received request to get service order: {}", orderId);
        ServiceOrder order = serviceOrderService.getOrderById(orderId);
        return ResponseEntity.ok(order);
    }

    @GetMapping
    public ResponseEntity<List<ServiceOrder>> getAllServiceOrders() {
        log.info("Received request to get all service orders");
        List<ServiceOrder> orders = serviceOrderService.getAllOrders();
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<ServiceOrder>> getOrdersByCustomer(@PathVariable String customerId) {
        log.info("Received request to get orders for customer: {}", customerId);
        List<ServiceOrder> orders = serviceOrderService.getOrdersByCustomer(customerId);
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/sla-violations")
    public ResponseEntity<List<ServiceOrder>> getOrdersWithSlaViolations() {
        log.info("Received request to get orders with SLA violations");
        List<ServiceOrder> orders = serviceOrderService.getOrdersWithSlaViolations();
        return ResponseEntity.ok(orders);
    }

    @DeleteMapping("/{orderId}")
    public ResponseEntity<Void> cancelServiceOrder(@PathVariable String orderId) {
        log.info("Received request to cancel service order: {}", orderId);
        serviceOrderService.cancelOrder(orderId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{orderId}/suspend")
    public ResponseEntity<String> suspendServiceOrder(
            @PathVariable String orderId,
            @RequestParam(required = false, defaultValue = "Manual suspension") String reason) {
        log.info("Received request to suspend service order: {} with reason: {}", orderId, reason);
        serviceOrderService.suspendOrder(orderId, reason);
        return ResponseEntity.ok("Service order " + orderId + " has been suspended");
    }

    @PutMapping("/{orderId}/resume")
    public ResponseEntity<String> resumeServiceOrder(@PathVariable String orderId) {
        log.info("Received request to resume service order: {}", orderId);
        serviceOrderService.resumeOrder(orderId);
        return ResponseEntity.ok("Service order " + orderId + " has been resumed");
    }

    @GetMapping("/{orderId}/sla-check")
    public ResponseEntity<String> checkSlaCompliance(@PathVariable String orderId) {
        log.info("Received request to check SLA compliance for order: {}", orderId);
        serviceOrderService.checkSlaCompliance(orderId);
        return ResponseEntity.ok("SLA compliance check initiated for order " + orderId);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleException(RuntimeException e) {
        log.error("Error processing request", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Error: " + e.getMessage());
    }
}
