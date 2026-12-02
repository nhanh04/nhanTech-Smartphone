package com.nhantech.store.order.internal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class OrderExpirationJob {

    private static final Logger log = LoggerFactory.getLogger(OrderExpirationJob.class);

    private final OrderServiceImpl orderService;

    OrderExpirationJob(OrderServiceImpl orderService) {
        this.orderService = orderService;
    }

    @Scheduled(fixedDelayString = "${app.order.expiration-check-ms:60000}")
    void releaseExpiredReservations() {
        int count = orderService.expireOverdueReservations();
        if (count > 0) {
            log.info("Expired {} unpaid VNPay order reservations", count);
        }
    }
}
