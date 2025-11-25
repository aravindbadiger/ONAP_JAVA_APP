package com.telecom.sla.service;

import com.telecom.sla.model.ServiceOrder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class NetconfProvisioningService {

    public String provisionService(ServiceOrder order) {
        log.info("Provisioning service via NETCONF for order: {}", order.getOrderId());
        // TODO: Implement NETCONF provisioning
        return "device-" + System.currentTimeMillis();
    }
}
