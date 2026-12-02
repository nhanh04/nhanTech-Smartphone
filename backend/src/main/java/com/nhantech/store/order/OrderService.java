package com.nhantech.store.order;

import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.order.OrderDtos.CreateOrderRequest;
import com.nhantech.store.order.OrderDtos.OrderDetailDto;
import com.nhantech.store.order.OrderDtos.OrderSummaryDto;
import org.springframework.data.domain.Pageable;

public interface OrderService {

    OrderDetailDto checkoutFromCart(
        Long userId,
        CreateOrderRequest request,
        String headerIdempotencyKey,
        String clientIp
    );

    PageResponse<OrderSummaryDto> listMyOrders(Long userId, Pageable pageable);

    OrderDetailDto getMyOrder(Long userId, Long orderId);

    OrderDetailDto cancelMyOrder(Long userId, Long orderId, String reason, String clientIp);
}
