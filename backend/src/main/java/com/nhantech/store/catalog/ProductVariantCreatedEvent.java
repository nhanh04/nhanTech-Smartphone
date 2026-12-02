package com.nhantech.store.catalog;

/**
 * Domain event published when a new ProductVariant is created so Inventory initializes stock.
 */
public record ProductVariantCreatedEvent(
    Long variantId,
    String sku,
    String productName,
    String variantName
) {
}
