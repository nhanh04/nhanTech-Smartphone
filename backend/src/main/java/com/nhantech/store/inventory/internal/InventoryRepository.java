package com.nhantech.store.inventory.internal;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface InventoryRepository extends JpaRepository<InventoryEntity, Long> {
    Optional<InventoryEntity> findByWarehouseIdAndVariantId(Long warehouseId, Long variantId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE InventoryEntity i
        SET i.reservedQuantity = i.reservedQuantity + :qty,
            i.version = i.version + 1,
            i.updatedAt = :now
        WHERE i.warehouseId = :warehouseId
          AND i.variantId = :variantId
          AND (i.onHandQuantity - i.reservedQuantity) >= :qty
        """)
    int tryReserveStock(
        @Param("warehouseId") Long warehouseId,
        @Param("variantId") Long variantId,
        @Param("qty") int qty,
        @Param("now") Instant now
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE InventoryEntity i
        SET i.reservedQuantity = i.reservedQuantity - :qty,
            i.version = i.version + 1,
            i.updatedAt = :now
        WHERE i.warehouseId = :warehouseId
          AND i.variantId = :variantId
          AND i.reservedQuantity >= :qty
        """)
    int tryReleaseReservation(
        @Param("warehouseId") Long warehouseId,
        @Param("variantId") Long variantId,
        @Param("qty") int qty,
        @Param("now") Instant now
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE InventoryEntity i
        SET i.reservedQuantity = i.reservedQuantity - :qty,
            i.onHandQuantity = i.onHandQuantity - :qty,
            i.version = i.version + 1,
            i.updatedAt = :now
        WHERE i.warehouseId = :warehouseId
          AND i.variantId = :variantId
          AND i.reservedQuantity >= :qty
          AND i.onHandQuantity >= :qty
        """)
    int tryCommitReserved(
        @Param("warehouseId") Long warehouseId,
        @Param("variantId") Long variantId,
        @Param("qty") int qty,
        @Param("now") Instant now
    );
    List<InventoryEntity> findByWarehouseIdAndVariantIdIn(Long warehouseId, Collection<Long> variantIds);

    @Query("SELECT i.variantId FROM InventoryEntity i WHERE i.warehouseId = :warehouseId AND i.onHandQuantity > i.reservedQuantity")
    Set<Long> findInStockVariantIds(@Param("warehouseId") Long warehouseId);
    Page<InventoryEntity> findByWarehouseIdOrderByUpdatedAtDesc(Long warehouseId, Pageable pageable);
    Page<InventoryEntity> findByWarehouseIdAndVariantIdInOrderByUpdatedAtDesc(
        Long warehouseId,
        Collection<Long> variantIds,
        Pageable pageable
    );
}
