package com.nhantech.store.cart;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public final class CartDtos {

    private CartDtos() {
    }

    public record CartItemDto(
        Long id,
        Long variantId,
        Long productId,
        String productName,
        String productSlug,
        String variantName,
        String sku,
        String primaryImageUrl,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal,
        int availableQuantity,
        boolean purchasable,
        String unavailableReason
    ) {
    }

    public record CartDto(
        Long cartId,
        List<CartItemDto> items,
        int totalQuantity,
        BigDecimal estimatedSubtotal,
        boolean hasUnavailableItems,
        String pricingNote
    ) {
    }

    public record AddCartItemRequest(
        @NotNull(message = "Biến thể sản phẩm không được để trống")
        Long variantId,
        @Min(value = 1, message = "Số lượng phải lớn hơn hoặc bằng 1")
        int quantity
    ) {
    }

    public record UpdateCartItemRequest(
        @Min(value = 1, message = "Số lượng phải lớn hơn hoặc bằng 1")
        int quantity
    ) {
    }
}
