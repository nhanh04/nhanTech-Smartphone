package com.nhantech.store.inventory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class InventoryDtos {

    private InventoryDtos() {
    }

    public record WarehouseDto(
        Long id,
        String code,
        String name,
        String address,
        boolean active
    ) {
    }

    public record InventoryItemDto(
        Long inventoryId,
        Long warehouseId,
        String warehouseCode,
        Long variantId,
        String sku,
        String productName,
        String variantName,
        int onHandQuantity,
        int reservedQuantity,
        int availableQuantity,
        String variantStatus,
        Instant updatedAt
    ) {
    }

    public record AdjustStockRequest(
        Long warehouseId,
        @NotNull(message = "Biến thể sản phẩm không được để trống")
        Long variantId,
        @NotNull(message = "Loại biến động kho không được để trống")
        MovementType movementType,
        @NotNull(message = "Số lượng không được để trống")
        Integer quantity,
        @NotBlank(message = "Lý do điều chỉnh kho không được để trống")
        @Size(max = 500, message = "Lý do tối đa 500 ký tự")
        String reason
    ) {
    }

    public record StockMovementDto(
        Long id,
        Long warehouseId,
        Long variantId,
        String sku,
        MovementType movementType,
        int quantityDelta,
        int beforeOnHand,
        int afterOnHand,
        String reason,
        Long actorUserId,
        String actorEmail,
        Instant createdAt
    ) {
    }

    public record StockReservationLine(
        Long variantId,
        int quantity
    ) {
    }
}
