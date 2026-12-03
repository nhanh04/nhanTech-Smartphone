package com.nhantech.store.order.internal;

import com.nhantech.store.common.api.ApiResponse;
import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.common.security.SecurityUtils;
import com.nhantech.store.order.OrderDtos.CancelOrderRequest;
import com.nhantech.store.order.OrderDtos.CreateOrderRequest;
import com.nhantech.store.order.OrderDtos.OrderDetailDto;
import com.nhantech.store.order.OrderDtos.OrderSummaryDto;
import com.nhantech.store.order.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
@PreAuthorize("!hasRole('ADMIN')")
@Tag(name = "Orders", description = "Checkout, lịch sử đơn hàng và hủy đơn cho khách hàng (UC-09, UC-11, UC-12)")
class OrderController {

    private final OrderService orderService;

    OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Checkout giỏ hàng và tạo đơn hàng (hỗ trợ Idempotency-Key)")
    public ApiResponse<OrderDetailDto> createOrder(
        @Valid @RequestBody CreateOrderRequest request,
        @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
        HttpServletRequest http
    ) {
        OrderDetailDto order = orderService.checkoutFromCart(
            SecurityUtils.requireUserId(),
            request,
            idempotencyKey,
            http.getRemoteAddr()
        );
        return ApiResponse.ok("Đặt hàng thành công", order);
    }

    @GetMapping
    @Operation(summary = "Danh sách đơn hàng của tôi")
    public ApiResponse<PageResponse<OrderSummaryDto>> listMyOrders(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        return ApiResponse.ok(orderService.listMyOrders(SecurityUtils.requireUserId(), PageRequest.of(safePage, safeSize)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết đơn hàng của tôi")
    public ApiResponse<OrderDetailDto> getMyOrder(@PathVariable Long id) {
        return ApiResponse.ok(orderService.getMyOrder(SecurityUtils.requireUserId(), id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Hủy đơn hàng theo điều kiện (UC-12)")
    public ApiResponse<OrderDetailDto> cancelMyOrder(
        @PathVariable Long id,
        @Valid @RequestBody(required = false) CancelOrderRequest request,
        HttpServletRequest http
    ) {
        String reason = request != null ? request.reason() : null;
        return ApiResponse.ok(
            "Đã hủy đơn hàng",
            orderService.cancelMyOrder(SecurityUtils.requireUserId(), id, reason, http.getRemoteAddr())
        );
    }
}
