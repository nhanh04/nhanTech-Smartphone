package com.nhantech.store.inventory;

import com.nhantech.store.common.api.PageResponse;
import com.nhantech.store.inventory.InventoryDtos.AdjustStockRequest;
import com.nhantech.store.inventory.InventoryDtos.InventoryItemDto;
import com.nhantech.store.inventory.InventoryDtos.StockMovementDto;
import com.nhantech.store.inventory.InventoryDtos.StockReservationLine;
import com.nhantech.store.inventory.InventoryDtos.WarehouseDto;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Pageable;

public interface InventoryService {

    List<WarehouseDto> listWarehouses();

    PageResponse<InventoryItemDto> listInventories(String keyword, Pageable pageable);

    InventoryItemDto getByVariantId(Long variantId);

    Map<Long, Integer> getAvailableQuantities(Collection<Long> variantIds);

    Set<Long> getInStockVariantIds();

    InventoryItemDto adjustStock(AdjustStockRequest request, String clientIp);

    void reserveStock(List<StockReservationLine> lines, String referenceType, String referenceId, String reason);

    void releaseReservation(List<StockReservationLine> lines, String referenceType, String referenceId, String reason);

    void commitReservedStock(List<StockReservationLine> lines, String referenceType, String referenceId, String reason);

    PageResponse<StockMovementDto> listMovements(Long variantId, Pageable pageable);
}
