package com.nhantech.store.catalog.internal;

import com.nhantech.store.catalog.CatalogAdminService;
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
import com.nhantech.store.catalog.CatalogDtos.UpdateProductStatusRequest;
import com.nhantech.store.catalog.CatalogDtos.UpdateVariantRequest;
import com.nhantech.store.catalog.ProductStatus;
import com.nhantech.store.common.api.ApiResponse;
import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.common.security.PermissionConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin Catalog", description = "Quản trị thương hiệu, danh mục, sản phẩm, biến thể và hình ảnh (UC-13, UC-14)")
class AdminCatalogController {

    private final CatalogAdminService catalogAdminService;

    AdminCatalogController(CatalogAdminService catalogAdminService) {
        this.catalogAdminService = catalogAdminService;
    }

    @GetMapping("/brands")
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_READ + "')")
    @Operation(summary = "Danh sách thương hiệu")
    public ApiResponse<List<BrandDto>> listBrands() {
        return ApiResponse.ok(catalogAdminService.listBrands());
    }

    @PostMapping("/brands")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_WRITE + "')")
    @Operation(summary = "Tạo thương hiệu")
    public ApiResponse<BrandDto> createBrand(@Valid @RequestBody BrandRequest request, HttpServletRequest http) {
        return ApiResponse.ok("Tạo thương hiệu thành công", catalogAdminService.createBrand(request, http.getRemoteAddr()));
    }

    @PutMapping("/brands/{id}")
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_WRITE + "')")
    @Operation(summary = "Cập nhật thương hiệu")
    public ApiResponse<BrandDto> updateBrand(
        @PathVariable Long id,
        @Valid @RequestBody BrandRequest request,
        HttpServletRequest http
    ) {
        return ApiResponse.ok("Cập nhật thương hiệu thành công", catalogAdminService.updateBrand(id, request, http.getRemoteAddr()));
    }

    @GetMapping("/categories")
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_READ + "')")
    @Operation(summary = "Danh sách danh mục")
    public ApiResponse<List<CategoryDto>> listCategories() {
        return ApiResponse.ok(catalogAdminService.listCategories());
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_WRITE + "')")
    @Operation(summary = "Tạo danh mục")
    public ApiResponse<CategoryDto> createCategory(@Valid @RequestBody CategoryRequest request, HttpServletRequest http) {
        return ApiResponse.ok("Tạo danh mục thành công", catalogAdminService.createCategory(request, http.getRemoteAddr()));
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_WRITE + "')")
    @Operation(summary = "Cập nhật danh mục")
    public ApiResponse<CategoryDto> updateCategory(
        @PathVariable Long id,
        @Valid @RequestBody CategoryRequest request,
        HttpServletRequest http
    ) {
        return ApiResponse.ok("Cập nhật danh mục thành công", catalogAdminService.updateCategory(id, request, http.getRemoteAddr()));
    }

    @GetMapping("/products")
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_READ + "')")
    @Operation(summary = "Danh sách sản phẩm quản trị")
    public ApiResponse<PageResponse<ProductSummaryDto>> listProducts(
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) ProductStatus status,
        @RequestParam(required = false) Long brandId,
        @RequestParam(required = false) Long categoryId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(
            catalogAdminService.listProducts(keyword, status, brandId, categoryId, PageRequest.of(safePage, safeSize))
        );
    }

    @GetMapping("/products/{id}")
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_READ + "')")
    @Operation(summary = "Chi tiết sản phẩm quản trị")
    public ApiResponse<ProductDetailDto> getProduct(@PathVariable Long id) {
        return ApiResponse.ok(catalogAdminService.getProduct(id));
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_WRITE + "')")
    @Operation(summary = "Tạo sản phẩm mới")
    public ApiResponse<ProductDetailDto> createProduct(
        @Valid @RequestBody SaveProductRequest request,
        HttpServletRequest http
    ) {
        return ApiResponse.ok("Tạo sản phẩm thành công", catalogAdminService.createProduct(request, http.getRemoteAddr()));
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_WRITE + "')")
    @Operation(summary = "Cập nhật sản phẩm")
    public ApiResponse<ProductDetailDto> updateProduct(
        @PathVariable Long id,
        @Valid @RequestBody SaveProductRequest request,
        HttpServletRequest http
    ) {
        return ApiResponse.ok("Cập nhật sản phẩm thành công", catalogAdminService.updateProduct(id, request, http.getRemoteAddr()));
    }

    @PatchMapping("/products/{id}/status")
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_WRITE + "')")
    @Operation(summary = "Đổi trạng thái sản phẩm (DRAFT / PUBLISHED / DISCONTINUED)")
    public ApiResponse<ProductDetailDto> updateProductStatus(
        @PathVariable Long id,
        @Valid @RequestBody UpdateProductStatusRequest request,
        HttpServletRequest http
    ) {
        return ApiResponse.ok(
            "Cập nhật trạng thái sản phẩm thành công",
            catalogAdminService.updateProductStatus(id, request.status(), http.getRemoteAddr())
        );
    }

    @PostMapping("/products/{productId}/variants")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_WRITE + "')")
    @Operation(summary = "Thêm biến thể sản phẩm (SKU duy nhất)")
    public ApiResponse<ProductVariantDto> createVariant(
        @PathVariable Long productId,
        @Valid @RequestBody CreateVariantRequest request,
        HttpServletRequest http
    ) {
        return ApiResponse.ok(
            "Thêm biến thể thành công",
            catalogAdminService.createVariant(productId, request, http.getRemoteAddr())
        );
    }

    @PutMapping("/variants/{variantId}")
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_WRITE + "')")
    @Operation(summary = "Cập nhật biến thể sản phẩm")
    public ApiResponse<ProductVariantDto> updateVariant(
        @PathVariable Long variantId,
        @Valid @RequestBody UpdateVariantRequest request,
        HttpServletRequest http
    ) {
        return ApiResponse.ok(
            "Cập nhật biến thể thành công",
            catalogAdminService.updateVariant(variantId, request, http.getRemoteAddr())
        );
    }

    @PatchMapping("/variants/{variantId}/discontinue")
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_WRITE + "')")
    @Operation(summary = "Ngừng bán biến thể (thay vì xóa để bảo toàn lịch sử)")
    public ApiResponse<ProductVariantDto> discontinueVariant(
        @PathVariable Long variantId,
        HttpServletRequest http
    ) {
        return ApiResponse.ok(
            "Đã ngừng bán biến thể",
            catalogAdminService.discontinueVariant(variantId, http.getRemoteAddr())
        );
    }

    @PostMapping(value = "/products/{productId}/images/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_WRITE + "')")
    @Operation(summary = "Upload hình ảnh sản phẩm (PNG/JPG/WEBP)")
    public ApiResponse<ProductImageDto> uploadImage(
        @PathVariable Long productId,
        @RequestParam("file") MultipartFile file,
        @RequestParam(required = false) String altText,
        @RequestParam(defaultValue = "false") boolean primary,
        HttpServletRequest http
    ) {
        return ApiResponse.ok(
            "Tải ảnh sản phẩm thành công",
            catalogAdminService.uploadProductImage(productId, file, altText, primary, http.getRemoteAddr())
        );
    }

    @PatchMapping("/products/{productId}/images/{imageId}/primary")
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_WRITE + "')")
    @Operation(summary = "Đặt ảnh làm ảnh chính")
    public ApiResponse<Void> setPrimaryImage(
        @PathVariable Long productId,
        @PathVariable Long imageId,
        HttpServletRequest http
    ) {
        catalogAdminService.setPrimaryImage(productId, imageId, http.getRemoteAddr());
        return ApiResponse.ok("Đã đặt làm ảnh chính", null);
    }

    @DeleteMapping("/products/{productId}/images/{imageId}")
    @PreAuthorize("hasAuthority('" + PermissionConstants.CATALOG_WRITE + "')")
    @Operation(summary = "Xóa hình ảnh sản phẩm")
    public ApiResponse<Void> deleteImage(
        @PathVariable Long productId,
        @PathVariable Long imageId,
        HttpServletRequest http
    ) {
        catalogAdminService.deleteImage(productId, imageId, http.getRemoteAddr());
        return ApiResponse.ok("Đã xóa hình ảnh", null);
    }
}
