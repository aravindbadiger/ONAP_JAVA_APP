package com.telecom.sla.service;

import com.telecom.sla.model.ServiceOrder;
import com.telecom.sla.model.ServiceOrder.OrderStatus;
import com.telecom.sla.repository.ServiceOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ServiceOrderService {

    private final ServiceOrderRepository orderRepository;
    private final ServiceOrderLifecycleHandler lifecycleHandler;

    @Transactional
    public ServiceOrder createServiceOrder(ServiceOrder order) {
        log.info("Creating service order for customer: {}", order.getCustomerName());
        
        // Generate unique order ID
        order.setOrderId("SO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setStatus(OrderStatus.PENDING);
        order.setSlaCompliant(true);
        
        ServiceOrder savedOrder = orderRepository.save(order);
        log.info("Service order created with ID: {}", savedOrder.getOrderId());
        
        // Trigger lifecycle handling asynchronously
        lifecycleHandler.handleOrderLifecycle(savedOrder.getOrderId());
        
        return savedOrder;
    }

    @Transactional
    public void cancelOrder(String orderId) {
        ServiceOrder order = getOrderById(orderId);
        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);
        log.info("Service order {} cancelled", orderId);
    }

    public ServiceOrder getOrderById(String orderId) {
        return orderRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
    }

    public List<ServiceOrder> getAllOrders() {
        return orderRepository.findAll();
    }

    public List<ServiceOrder> getOrdersByCustomer(String customerId) {
        return orderRepository.findByCustomerId(customerId);
    }

    public List<ServiceOrder> getOrdersWithSlaViolations() {
        return orderRepository.findActiveOrdersWithSlaViolations();
    }

    @Transactional
    public void suspendOrder(String orderId, String reason) {
        lifecycleHandler.suspendOrder(orderId, reason);
    }

    @Transactional
    public void resumeOrder(String orderId) {
        lifecycleHandler.resumeOrder(orderId);
    }

    @Transactional
    public void checkSlaCompliance(String orderId) {
        lifecycleHandler.checkSlaCompliance(orderId);
    }
}
