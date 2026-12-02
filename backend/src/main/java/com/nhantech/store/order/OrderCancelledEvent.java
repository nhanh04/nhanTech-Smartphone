package com.nhantech.store.order;

public record OrderCancelledEvent(
    Long orderId,
    String orderCode,
    Long userId,
    PaymentStatus paymentStatus,
    String reason
) {
}
