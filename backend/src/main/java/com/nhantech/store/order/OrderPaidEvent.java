package com.nhantech.store.order;

import java.math.BigDecimal;

public record OrderPaidEvent(
    Long orderId,
    String orderCode,
    Long userId,
    BigDecimal amount
) {
}
