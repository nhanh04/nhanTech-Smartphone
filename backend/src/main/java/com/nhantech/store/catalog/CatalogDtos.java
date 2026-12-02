package com.nhantech.store.catalog;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Public DTOs and request payloads for the Catalog module.
 */
public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record BrandDto(
        Long id,
        String name,
        String slug,
        String description,
        boolean active
    ) {
    }

    public record BrandRequest(
        @NotBlank(message = "Tên thương hiệu không được để trống")
        @Size(max = 120, message = "Tên thương hiệu tối đa 120 ký tự")
        String name,
        @Size(max = 140, message = "Slug tối đa 140 ký tự")
        String slug,
        @Size(max = 500, message = "Mô tả tối đa 500 ký tự")
        String description,
        Boolean active
    ) {
    }

    public record CategoryDto(
        Long id,
        Long parentId,
        String name,
        String slug,
        String description,
        boolean active
    ) {
    }

    public record CategoryRequest(
        Long parentId,
        @NotBlank(message = "Tên danh mục không được để trống")
        @Size(max = 120, message = "Tên danh mục tối đa 120 ký tự")
        String name,
        @Size(max = 140, message = "Slug tối đa 140 ký tự")
        String slug,
        @Size(max = 500, message = "Mô tả tối đa 500 ký tự")
        String description,
        Boolean active
    ) {
    }

    public record ProductImageDto(
        Long id,
        String imageUrl,
        String altText,
        boolean primary,
        int sortOrder
    ) {
    }

    public record ProductVariantDto(
        Long id,
        Long productId,
        String sku,
        String name,
        String attributesText,
        BigDecimal price,
        BigDecimal compareAtPrice,
        VariantStatus status,
        Instant createdAt
    ) {
    }

    public record CreateVariantRequest(
        @NotBlank(message = "SKU không được để trống")
        @Size(max = 100, message = "SKU tối đa 100 ký tự")
        String sku,
        @NotBlank(message = "Tên biến thể không được để trống")
        @Size(max = 160, message = "Tên biến thể tối đa 160 ký tự")
        String name,
        String attributesText,
        @NotNull(message = "Giá bán không được để trống")
        @DecimalMin(value = "0.0", inclusive = false, message = "Giá bán phải lớn hơn 0")
        BigDecimal price,
        @DecimalMin(value = "0.0", inclusive = false, message = "Giá niêm yết phải lớn hơn 0")
        BigDecimal compareAtPrice
    ) {
    }

    public record UpdateVariantRequest(
        @NotBlank(message = "SKU không được để trống")
        @Size(max = 100, message = "SKU tối đa 100 ký tự")
        String sku,
        @NotBlank(message = "Tên biến thể không được để trống")
        @Size(max = 160, message = "Tên biến thể tối đa 160 ký tự")
        String name,
        String attributesText,
        @NotNull(message = "Giá bán không được để trống")
        @DecimalMin(value = "0.0", inclusive = false, message = "Giá bán phải lớn hơn 0")
        BigDecimal price,
        @DecimalMin(value = "0.0", inclusive = false, message = "Giá niêm yết phải lớn hơn 0")
        BigDecimal compareAtPrice,
        VariantStatus status
    ) {
    }

    public record ProductSummaryDto(
        Long id,
        String name,
        String slug,
        Long brandId,
        String brandName,
        Long categoryId,
        String categoryName,
        ProductStatus status,
        String primaryImageUrl,
        BigDecimal minPrice,
        int variantCount,
        Instant updatedAt
    ) {
    }

    public record ProductDetailDto(
        Long id,
        String name,
        String slug,
        Long brandId,
        String brandName,
        Long categoryId,
        String categoryName,
        String shortDescription,
        String description,
        String specsText,
        ProductStatus status,
        List<ProductVariantDto> variants,
        List<ProductImageDto> images,
        Instant createdAt,
        Instant updatedAt
    ) {
    }

    public record SaveProductRequest(
        @NotNull(message = "Thương hiệu không được để trống")
        Long brandId,
        @NotNull(message = "Danh mục không được để trống")
        Long categoryId,
        @NotBlank(message = "Tên sản phẩm không được để trống")
        @Size(max = 200, message = "Tên sản phẩm tối đa 200 ký tự")
        String name,
        @Size(max = 220, message = "Slug tối đa 220 ký tự")
        String slug,
        @Size(max = 500, message = "Mô tả ngắn tối đa 500 ký tự")
        String shortDescription,
        String description,
        String specsText,
        ProductStatus status
    ) {
    }

    public record UpdateProductStatusRequest(
        @NotNull(message = "Trạng thái không được để trống")
        ProductStatus status
    ) {
    }

    public record VariantLookupDto(
        Long variantId,
        Long productId,
        String productName,
        String productSlug,
        String variantName,
        String sku,
        BigDecimal price,
        VariantStatus variantStatus,
        ProductStatus productStatus,
        String primaryImageUrl
    ) {
    }

    public record PublishedProductSummaryData(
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
        List<Long> activeVariantIds
    ) {
    }

    public record PublishedProductDetailData(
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
        List<ProductVariantDto> activeVariants
    ) {
    }
}
