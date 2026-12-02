package com.nhantech.store.storefront.internal;

import com.nhantech.store.catalog.CatalogDtos.BrandDto;
import com.nhantech.store.catalog.CatalogDtos.CategoryDto;
import com.nhantech.store.catalog.CatalogDtos.ProductVariantDto;
import com.nhantech.store.catalog.CatalogDtos.PublishedProductDetailData;
import com.nhantech.store.catalog.CatalogDtos.PublishedProductSummaryData;
import com.nhantech.store.catalog.CatalogQueryService;
import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.common.exception.AppException;
import com.nhantech.store.common.exception.ErrorCode;
import com.nhantech.store.inventory.InventoryService;
import com.nhantech.store.storefront.StorefrontDtos.StorefrontProductDetailDto;
import com.nhantech.store.storefront.StorefrontDtos.StorefrontProductSummaryDto;
import com.nhantech.store.storefront.StorefrontDtos.StorefrontVariantDto;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
class StorefrontCatalogService {

    private final CatalogQueryService catalogQueryService;
    private final InventoryService inventoryService;

    StorefrontCatalogService(CatalogQueryService catalogQueryService, InventoryService inventoryService) {
        this.catalogQueryService = catalogQueryService;
        this.inventoryService = inventoryService;
    }

    List<BrandDto> listBrands() {
        return catalogQueryService.listActiveBrands();
    }

    List<CategoryDto> listCategories() {
        return catalogQueryService.listActiveCategories();
    }

    PageResponse<StorefrontProductSummaryDto> searchProducts(
        String keyword,
        Long categoryId,
        String categorySlug,
        Long brandId,
        String brandSlug,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Boolean inStock,
        String attr,
        String sortBy,
        Pageable pageable
    ) {
        Set<Long> requiredVariantIds = Boolean.TRUE.equals(inStock)
            ? inventoryService.getInStockVariantIds()
            : null;

        PageResponse<PublishedProductSummaryData> rawPage = catalogQueryService.searchPublishedProducts(
            keyword, categoryId, categorySlug, brandId, brandSlug, minPrice, maxPrice, attr, requiredVariantIds, sortBy, pageable
        );

        List<Long> allVariantIds = rawPage.items().stream()
            .flatMap(p -> p.activeVariantIds().stream())
            .distinct()
            .toList();
        Map<Long, Integer> availableByVariant = inventoryService.getAvailableQuantities(allVariantIds);

        List<StorefrontProductSummaryDto> enriched = rawPage.items().stream()
            .map(p -> {
                int totalStock = p.activeVariantIds().stream()
                    .mapToInt(vid -> Math.max(0, availableByVariant.getOrDefault(vid, 0)))
                    .sum();
                return new StorefrontProductSummaryDto(
                    p.id(),
                    p.name(),
                    p.slug(),
                    p.brandId(),
                    p.brandName(),
                    p.brandSlug(),
                    p.categoryId(),
                    p.categoryName(),
                    p.categorySlug(),
                    p.shortDescription(),
                    p.primaryImageUrl(),
                    p.minPrice(),
                    p.compareAtPrice(),
                    totalStock,
                    totalStock > 0
                );
            })
            .toList();

        return new PageResponse<>(
            enriched,
            rawPage.page(),
            rawPage.size(),
            rawPage.totalElements(),
            rawPage.totalPages()
        );
    }

    StorefrontProductDetailDto getProductById(Long productId) {
        PublishedProductDetailData detail = catalogQueryService.findPublishedProductById(productId)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy sản phẩm"));
        return enrichDetail(detail);
    }

    StorefrontProductDetailDto getProductBySlug(String slug) {
        PublishedProductDetailData detail = catalogQueryService.findPublishedProductBySlug(slug)
            .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy sản phẩm"));
        return enrichDetail(detail);
    }

    private StorefrontProductDetailDto enrichDetail(PublishedProductDetailData detail) {
        List<Long> variantIds = detail.activeVariants().stream().map(ProductVariantDto::id).toList();
        Map<Long, Integer> stockMap = inventoryService.getAvailableQuantities(variantIds);

        List<StorefrontVariantDto> variants = detail.activeVariants().stream()
            .map(v -> {
                int qty = Math.max(0, stockMap.getOrDefault(v.id(), 0));
                return new StorefrontVariantDto(
                    v.id(),
                    v.sku(),
                    v.name(),
                    v.attributesText(),
                    v.price(),
                    v.compareAtPrice(),
                    qty,
                    qty > 0
                );
            })
            .toList();

        int totalStock = variants.stream().mapToInt(StorefrontVariantDto::availableQuantity).sum();
        return new StorefrontProductDetailDto(
            detail.id(),
            detail.name(),
            detail.slug(),
            detail.brandId(),
            detail.brandName(),
            detail.brandSlug(),
            detail.categoryId(),
            detail.categoryName(),
            detail.categorySlug(),
            detail.shortDescription(),
            detail.description(),
            detail.specsText(),
            detail.images(),
            variants,
            totalStock
        );
    }
}
