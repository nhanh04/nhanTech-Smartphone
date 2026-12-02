package com.nhantech.store.inventory.internal;

import com.nhantech.store.common.api.ApiResponse;
import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.common.security.PermissionConstants;
import com.nhantech.store.inventory.InventoryDtos.AdjustStockRequest;
import com.nhantech.store.inventory.InventoryDtos.InventoryItemDto;
import com.nhantech.store.inventory.InventoryDtos.StockMovementDto;
import com.nhantech.store.inventory.InventoryDtos.WarehouseDto;
import com.nhantech.store.inventory.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin Inventory", description = "Quản lý kho, tồn kho và lịch sử nhập/xuất/điều chỉnh (UC-15)")
class AdminInventoryController {

    private final InventoryService inventoryService;

    AdminInventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/warehouses")
    @PreAuthorize("hasAuthority('" + PermissionConstants.INVENTORY_READ + "')")
    @Operation(summary = "Danh sách kho hàng")
    public ApiResponse<List<WarehouseDto>> listWarehouses() {
        return ApiResponse.ok(inventoryService.listWarehouses());
    }

    @GetMapping("/inventory")
    @PreAuthorize("hasAuthority('" + PermissionConstants.INVENTORY_READ + "')")
    @Operation(summary = "Danh sách tồn kho theo biến thể")
    public ApiResponse<PageResponse<InventoryItemDto>> listInventories(
        @RequestParam(required = false) String keyword,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(inventoryService.listInventories(keyword, PageRequest.of(safePage, safeSize)));
    }

    @GetMapping("/inventory/variants/{variantId}")
    @PreAuthorize("hasAuthority('" + PermissionConstants.INVENTORY_READ + "')")
    @Operation(summary = "Xem tồn kho một biến thể")
    public ApiResponse<InventoryItemDto> getByVariant(@PathVariable Long variantId) {
        return ApiResponse.ok(inventoryService.getByVariantId(variantId));
    }

    @PostMapping("/inventory/adjust")
    @PreAuthorize("hasAuthority('" + PermissionConstants.INVENTORY_WRITE + "')")
    @Operation(summary = "Nhập / Xuất / Điều chỉnh tồn kho kèm lý do (BR-10)")
    public ApiResponse<InventoryItemDto> adjustStock(
        @Valid @RequestBody AdjustStockRequest request,
        HttpServletRequest http
    ) {
        return ApiResponse.ok(
            "Điều chỉnh tồn kho thành công",
            inventoryService.adjustStock(request, http.getRemoteAddr())
        );
    }

    @GetMapping("/inventory/movements")
    @PreAuthorize("hasAuthority('" + PermissionConstants.INVENTORY_READ + "')")
    @Operation(summary = "Lịch sử biến động kho (StockMovement)")
    public ApiResponse<PageResponse<StockMovementDto>> listMovements(
        @RequestParam(required = false) Long variantId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(inventoryService.listMovements(variantId, PageRequest.of(safePage, safeSize)));
    }
}
