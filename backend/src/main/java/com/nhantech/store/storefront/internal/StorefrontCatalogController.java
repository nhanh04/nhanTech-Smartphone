package com.nhantech.store.storefront.internal;

import com.nhantech.store.catalog.CatalogDtos.BrandDto;
import com.nhantech.store.catalog.CatalogDtos.CategoryDto;
import com.nhantech.store.common.api.ApiResponse;
import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.storefront.StorefrontDtos.StorefrontProductDetailDto;
import com.nhantech.store.storefront.StorefrontDtos.StorefrontProductSummaryDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Storefront Catalog", description = "Duyệt, tìm kiếm, lọc và xem chi tiết sản phẩm công khai (UC-04, UC-05, UC-06)")
class StorefrontCatalogController {

    private final StorefrontCatalogService storefrontCatalogService;

    StorefrontCatalogController(StorefrontCatalogService storefrontCatalogService) {
        this.storefrontCatalogService = storefrontCatalogService;
    }

    @GetMapping("/categories")
    @Operation(summary = "Danh sách danh mục đang hoạt động")
    public ApiResponse<List<CategoryDto>> listCategories() {
        return ApiResponse.ok(storefrontCatalogService.listCategories());
    }

    @GetMapping("/brands")
    @Operation(summary = "Danh sách thương hiệu đang hoạt động")
    public ApiResponse<List<BrandDto>> listBrands() {
        return ApiResponse.ok(storefrontCatalogService.listBrands());
    }

    @GetMapping("/products")
    @Operation(summary = "Danh sách sản phẩm công khai, hỗ trợ tìm kiếm, lọc và sắp xếp")
    public ApiResponse<PageResponse<StorefrontProductSummaryDto>> listProducts(
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) Long categoryId,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) Long brandId,
        @RequestParam(required = false) String brand,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice,
        @RequestParam(required = false) Boolean inStock,
        @RequestParam(required = false) String attr,
        @RequestParam(defaultValue = "newest") String sort,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "12") int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 60);
        return ApiResponse.ok(storefrontCatalogService.searchProducts(
            keyword, categoryId, category, brandId, brand, minPrice, maxPrice, inStock, attr, sort, PageRequest.of(safePage, safeSize)
        ));
    }

    @GetMapping("/products/{id}")
    @Operation(summary = "Chi tiết sản phẩm theo ID")
    public ApiResponse<StorefrontProductDetailDto> getProductById(@PathVariable Long id) {
        return ApiResponse.ok(storefrontCatalogService.getProductById(id));
    }

    @GetMapping("/products/slug/{slug}")
    @Operation(summary = "Chi tiết sản phẩm theo slug")
    public ApiResponse<StorefrontProductDetailDto> getProductBySlug(@PathVariable String slug) {
        return ApiResponse.ok(storefrontCatalogService.getProductBySlug(slug));
    }
}
