package com.telecom.sla.repository;

import com.telecom.sla.model.ServiceOrder;
import com.telecom.sla.model.ServiceOrder.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ServiceOrderRepository extends JpaRepository<ServiceOrder, Long> {

    Optional<ServiceOrder> findByOrderId(String orderId);

    List<ServiceOrder> findByCustomerId(String customerId);

    List<ServiceOrder> findByStatus(OrderStatus status);

    long countByStatus(OrderStatus status);

    List<ServiceOrder> findBySlaCompliantFalse();

    @Query("SELECT so FROM ServiceOrder so WHERE so.status = 'ACTIVE' AND so.lastMonitoredDate < :threshold")
    List<ServiceOrder> findActiveOrdersNeedingMonitoring(LocalDateTime threshold);

    @Query("SELECT so FROM ServiceOrder so WHERE so.slaCompliant = false AND so.status = 'ACTIVE'")
    List<ServiceOrder> findActiveOrdersWithSlaViolations();
}
