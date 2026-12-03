package com.nhantech.store.cart.internal;

import com.nhantech.store.cart.CartDtos.AddCartItemRequest;
import com.nhantech.store.cart.CartDtos.CartDto;
import com.nhantech.store.cart.CartDtos.UpdateCartItemRequest;
import com.nhantech.store.cart.CartService;
import com.nhantech.store.common.api.ApiResponse;
import com.nhantech.store.common.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cart")
@PreAuthorize("!hasRole('ADMIN')")
@Tag(name = "Cart", description = "Quản lý giỏ hàng của khách hàng (UC-07)")
class CartController {

    private final CartService cartService;

    CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    @Operation(summary = "Xem giỏ hàng hiện tại")
    public ApiResponse<CartDto> getMyCart() {
        return ApiResponse.ok(cartService.getMyCart(SecurityUtils.requireUserId()));
    }

    @PostMapping("/items")
    @Operation(summary = "Thêm biến thể vào giỏ hàng")
    public ApiResponse<CartDto> addItem(@Valid @RequestBody AddCartItemRequest request) {
        return ApiResponse.ok(
            "Đã thêm vào giỏ hàng",
            cartService.addItem(SecurityUtils.requireUserId(), request)
        );
    }

    @PutMapping("/items/{itemId}")
    @Operation(summary = "Cập nhật số lượng sản phẩm trong giỏ")
    public ApiResponse<CartDto> updateItem(
        @PathVariable Long itemId,
        @Valid @RequestBody UpdateCartItemRequest request
    ) {
        return ApiResponse.ok(
            "Đã cập nhật giỏ hàng",
            cartService.updateItemQuantity(SecurityUtils.requireUserId(), itemId, request.quantity())
        );
    }

    @DeleteMapping("/items/{itemId}")
    @Operation(summary = "Xóa sản phẩm khỏi giỏ hàng")
    public ApiResponse<CartDto> removeItem(@PathVariable Long itemId) {
        return ApiResponse.ok(
            "Đã xóa sản phẩm khỏi giỏ hàng",
            cartService.removeItem(SecurityUtils.requireUserId(), itemId)
        );
    }

    @DeleteMapping
    @Operation(summary = "Làm trống giỏ hàng")
    public ApiResponse<Void> clearCart() {
        cartService.clearCart(SecurityUtils.requireUserId());
        return ApiResponse.ok("Đã xóa toàn bộ giỏ hàng", null);
    }
}
