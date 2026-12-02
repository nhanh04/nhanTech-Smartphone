package com.nhantech.store.inventory;

/**
 * Domain event emitted whenever inventory levels are modified (P2-09).
 */
public record InventoryAdjustedEvent(
    Long inventoryId,
    Long warehouseId,
    Long variantId,
    MovementType movementType,
    int quantityDelta,
    int onHandAfter,
    int availableAfter,
    String reason
) {
}
