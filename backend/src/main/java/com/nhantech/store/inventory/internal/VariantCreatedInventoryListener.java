package com.nhantech.store.inventory.internal;

import com.nhantech.store.catalog.ProductVariantCreatedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
class VariantCreatedInventoryListener {

    private final InventoryServiceImpl inventoryService;

    VariantCreatedInventoryListener(InventoryServiceImpl inventoryService) {
        this.inventoryService = inventoryService;
    }

    @EventListener
    void onVariantCreated(ProductVariantCreatedEvent event) {
        inventoryService.initializeForNewVariant(event.variantId());
    }
}
