package com.nhantech.store.order;

import com.nhantech.store.order.OrderDtos.OrderPaymentView;
import java.util.Optional;

/**
 * Port exposed to Payment module to keep module dependency strictly one-way.
 */
public interface OrderPaymentPort {

    Optional<OrderPaymentView> findForPayment(Long orderId);

    void markPaymentPending(Long orderId);

    void markPaymentSucceeded(Long orderId, String txnRef, String clientIp);

    void markPaymentFailed(Long orderId, String reason);
}
