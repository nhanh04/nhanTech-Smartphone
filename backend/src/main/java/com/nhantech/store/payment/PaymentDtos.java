package com.nhantech.store.payment;

import com.nhantech.store.order.PaymentMethod;
import com.nhantech.store.order.PaymentStatus;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public record CreateVnpayPaymentRequest(
        @NotNull(message = "Đơn hàng không được để trống")
        Long orderId
    ) {
    }

    public record VnpayPaymentCreatedResponse(
        Long paymentId,
        Long orderId,
        String orderCode,
        String vnpTxnRef,
        BigDecimal amount,
        String paymentUrl,
        boolean devSimulatorEnabled
    ) {
    }

    public record PaymentDto(
        Long id,
        Long orderId,
        String orderCode,
        PaymentMethod paymentMethod,
        BigDecimal amount,
        PaymentStatus status,
        String vnpTxnRef,
        String vnpTransactionNo,
        String vnpResponseCode,
        Instant paidAt,
        Instant createdAt
    ) {
    }

    public record VnpayIpnResponse(
        String RspCode,
        String Message
    ) {
    }

    public record SimulateVnpayIpnRequest(
        @NotNull(message = "Mã giao dịch vnpTxnRef không được để trống")
        String vnpTxnRef,
        boolean success
    ) {
    }

    public record VnpaySignedPayload(
        Map<String, String> params
    ) {
    }
}
