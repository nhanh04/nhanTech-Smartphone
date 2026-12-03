package com.nhantech.store.order;

import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.order.OrderDtos.AdminUpdateOrderStatusRequest;
import com.nhantech.store.order.OrderDtos.OrderDetailDto;
import com.nhantech.store.order.OrderDtos.OrderSummaryDto;
import org.springframework.data.domain.Pageable;

public interface AdminOrderService {

    PageResponse<OrderSummaryDto> listOrders(
        OrderStatus status,
        PaymentStatus paymentStatus,
        String keyword,
        Pageable pageable
    );

    OrderDetailDto getOrder(Long orderId);

    OrderDetailDto updateOrderStatus(
        Long orderId,
        AdminUpdateOrderStatusRequest request,
        String clientIp
    );
}
