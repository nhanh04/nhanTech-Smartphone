package com.nhantech.store.order;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record CreateOrderRequest(
        @NotNull(message = "Vui lòng chọn địa chỉ giao hàng")
        Long addressId,
        @NotNull(message = "Vui lòng chọn phương thức giao hàng")
        ShippingMethod shippingMethod,
        @NotNull(message = "Vui lòng chọn phương thức thanh toán")
        PaymentMethod paymentMethod,
        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String customerNote,
        @Size(max = 100, message = "Idempotency key tối đa 100 ký tự")
        String idempotencyKey
    ) {
    }

    public record CancelOrderRequest(
        @Size(max = 500, message = "Lý do hủy tối đa 500 ký tự")
        String reason
    ) {
    }

    public record AdminUpdateOrderStatusRequest(
        @NotNull(message = "Vui lòng chọn trạng thái mới")
        OrderStatus targetStatus,
        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String note,
        @Size(max = 100, message = "Mã vận đơn tối đa 100 ký tự")
        String trackingCode,
        @Size(max = 100, message = "Đơn vị vận chuyển tối đa 100 ký tự")
        String carrierName
    ) {
    }

    public record OrderItemDto(
        Long id,
        Long productId,
        Long variantId,
        String productName,
        String variantName,
        String sku,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal
    ) {
    }

    public record OrderStatusHistoryDto(
        Long id,
        OrderStatus fromStatus,
        OrderStatus toStatus,
        String note,
        String actorEmail,
        Instant createdAt
    ) {
    }

    public record ShippingAddressSnapshot(
        String recipientName,
        String phone,
        String province,
        String district,
        String ward,
        String streetLine
    ) {
    }

    public record OrderSummaryDto(
        Long id,
        String orderCode,
        OrderStatus status,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        ShippingMethod shippingMethod,
        BigDecimal totalAmount,
        int itemCount,
        Instant reservationExpiresAt,
        Instant createdAt,
        String recipientName,
        String trackingCode
    ) {
    }

    public record OrderDetailDto(
        Long id,
        String orderCode,
        Long userId,
        OrderStatus status,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        ShippingMethod shippingMethod,
        BigDecimal subtotalAmount,
        BigDecimal shippingFee,
        BigDecimal totalAmount,
        ShippingAddressSnapshot shippingAddress,
        String customerNote,
        String cancelReason,
        String trackingCode,
        String carrierName,
        Instant reservationExpiresAt,
        List<OrderItemDto> items,
        List<OrderStatusHistoryDto> histories,
        Instant createdAt,
        Instant updatedAt
    ) {
    }

    public record OrderPaymentView(
        Long orderId,
        String orderCode,
        Long userId,
        OrderStatus status,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        BigDecimal totalAmount,
        Instant reservationExpiresAt
    ) {
    }
}
