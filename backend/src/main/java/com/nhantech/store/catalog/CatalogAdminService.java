package com.nhantech.store.catalog;

import com.nhantech.store.catalog.CatalogDtos.BrandDto;
import com.nhantech.store.catalog.CatalogDtos.BrandRequest;
import com.nhantech.store.catalog.CatalogDtos.CategoryDto;
import com.nhantech.store.catalog.CatalogDtos.CategoryRequest;
import com.nhantech.store.catalog.CatalogDtos.CreateVariantRequest;
import com.nhantech.store.catalog.CatalogDtos.ProductDetailDto;
import com.nhantech.store.catalog.CatalogDtos.ProductImageDto;
import com.nhantech.store.catalog.CatalogDtos.ProductSummaryDto;
import com.nhantech.store.catalog.CatalogDtos.ProductVariantDto;
import com.nhantech.store.catalog.CatalogDtos.SaveProductRequest;
import com.nhantech.store.catalog.CatalogDtos.UpdateVariantRequest;
import com.nhantech.store.common.api.PageResponse;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface CatalogAdminService {

    List<BrandDto> listBrands();

    BrandDto createBrand(BrandRequest request, String clientIp);

    BrandDto updateBrand(Long id, BrandRequest request, String clientIp);

    List<CategoryDto> listCategories();

    CategoryDto createCategory(CategoryRequest request, String clientIp);

    CategoryDto updateCategory(Long id, CategoryRequest request, String clientIp);

    PageResponse<ProductSummaryDto> listProducts(
        String keyword,
        ProductStatus status,
        Long brandId,
        Long categoryId,
        Pageable pageable
    );

    ProductDetailDto getProduct(Long productId);

    ProductDetailDto createProduct(SaveProductRequest request, String clientIp);

    ProductDetailDto updateProduct(Long productId, SaveProductRequest request, String clientIp);

    ProductDetailDto updateProductStatus(Long productId, ProductStatus status, String clientIp);

    ProductVariantDto createVariant(Long productId, CreateVariantRequest request, String clientIp);

    ProductVariantDto updateVariant(Long variantId, UpdateVariantRequest request, String clientIp);

    ProductVariantDto discontinueVariant(Long variantId, String clientIp);

    ProductImageDto uploadProductImage(
        Long productId,
        MultipartFile file,
        String altText,
        boolean primary,
        String clientIp
    );

    ProductImageDto addImageUrl(Long productId, String imageUrl, String altText, boolean primary, String clientIp);

    void setPrimaryImage(Long productId, Long imageId, String clientIp);

    void deleteImage(Long productId, Long imageId, String clientIp);
}
