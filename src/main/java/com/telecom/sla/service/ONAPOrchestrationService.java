package com.telecom.sla.service;

import com.telecom.sla.model.ServiceOrder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class ONAPOrchestrationService {

    public String createServiceInstance(ServiceOrder order) {
        log.info("Creating ONAP service instance for order: {}", order.getOrderId());
        // TODO: Implement ONAP API integration
        return "vnf-" + System.currentTimeMillis();
    }
}
