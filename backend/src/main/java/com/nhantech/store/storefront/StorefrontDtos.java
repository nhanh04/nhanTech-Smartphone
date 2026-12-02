package com.nhantech.store.storefront;

import com.nhantech.store.catalog.CatalogDtos.ProductImageDto;
import java.math.BigDecimal;
import java.util.List;

public final class StorefrontDtos {

    private StorefrontDtos() {
    }

    public record StorefrontProductSummaryDto(
        Long id,
        String name,
        String slug,
        Long brandId,
        String brandName,
        String brandSlug,
        Long categoryId,
        String categoryName,
        String categorySlug,
        String shortDescription,
        String primaryImageUrl,
        BigDecimal minPrice,
        BigDecimal compareAtPrice,
        int totalAvailableStock,
        boolean inStock
    ) {
    }

    public record StorefrontVariantDto(
        Long id,
        String sku,
        String name,
        String attributesText,
        BigDecimal price,
        BigDecimal compareAtPrice,
        int availableQuantity,
        boolean inStock
    ) {
    }

    public record StorefrontProductDetailDto(
        Long id,
        String name,
        String slug,
        Long brandId,
        String brandName,
        String brandSlug,
        Long categoryId,
        String categoryName,
        String categorySlug,
        String shortDescription,
        String description,
        String specsText,
        List<ProductImageDto> images,
        List<StorefrontVariantDto> variants,
        int totalAvailableStock
    ) {
    }
}
