package com.nhantech.store.order.internal;

import com.nhantech.store.common.api.ApiResponse;
import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.order.AdminOrderService;
import com.nhantech.store.order.OrderDtos.AdminUpdateOrderStatusRequest;
import com.nhantech.store.order.OrderDtos.OrderDetailDto;
import com.nhantech.store.order.OrderDtos.OrderSummaryDto;
import com.nhantech.store.order.OrderStatus;
import com.nhantech.store.order.PaymentStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
@PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
@Tag(name = "Admin Orders", description = "Quản trị và xử lý đơn hàng (UC-16, BR-10, BR-19)")
class AdminOrderController {

    private final AdminOrderService adminOrderService;

    AdminOrderController(AdminOrderService adminOrderService) {
        this.adminOrderService = adminOrderService;
    }

    @GetMapping
    @Operation(summary = "Danh sách / hàng đợi đơn hàng quản trị")
    public ApiResponse<PageResponse<OrderSummaryDto>> listOrders(
        @RequestParam(required = false) OrderStatus status,
        @RequestParam(required = false) PaymentStatus paymentStatus,
        @RequestParam(required = false) String keyword,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(adminOrderService.listOrders(
            status,
            paymentStatus,
            keyword,
            PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        ));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Chi tiết đơn hàng trong quản trị")
    public ApiResponse<OrderDetailDto> getOrder(@PathVariable Long id) {
        return ApiResponse.ok(adminOrderService.getOrder(id));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Cập nhật trạng thái đơn hàng theo state machine (UC-16)")
    public ApiResponse<OrderDetailDto> updateOrderStatus(
        @PathVariable Long id,
        @Valid @RequestBody AdminUpdateOrderStatusRequest request,
        HttpServletRequest http
    ) {
        return ApiResponse.ok(
            "Cập nhật trạng thái đơn hàng thành công",
            adminOrderService.updateOrderStatus(id, request, http.getRemoteAddr())
        );
    }
}
