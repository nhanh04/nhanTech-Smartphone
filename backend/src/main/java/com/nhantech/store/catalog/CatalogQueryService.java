package com.nhantech.store.catalog;

import com.nhantech.store.catalog.CatalogDtos.BrandDto;
import com.nhantech.store.catalog.CatalogDtos.CategoryDto;
import com.nhantech.store.catalog.CatalogDtos.PublishedProductDetailData;
import com.nhantech.store.catalog.CatalogDtos.PublishedProductSummaryData;
import com.nhantech.store.catalog.CatalogDtos.VariantLookupDto;
import com.nhantech.store.common.api.PageResponse;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Pageable;

/**
 * Public read-only query contract for other modules (Inventory, Storefront, Cart, Order, AI).
 */
public interface CatalogQueryService {

    Optional<VariantLookupDto> findVariantById(Long variantId);

    Map<Long, VariantLookupDto> findVariantsByIds(Collection<Long> variantIds);

    List<VariantLookupDto> listAllVariants();

    List<BrandDto> listActiveBrands();

    List<CategoryDto> listActiveCategories();

    PageResponse<PublishedProductSummaryData> searchPublishedProducts(
        String keyword,
        Long categoryId,
        String categorySlug,
        Long brandId,
        String brandSlug,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        String attributeQuery,
        Set<Long> requiredVariantIds,
        String sortBy,
        Pageable pageable
    );

    Optional<PublishedProductDetailData> findPublishedProductById(Long productId);

    Optional<PublishedProductDetailData> findPublishedProductBySlug(String slug);
}
