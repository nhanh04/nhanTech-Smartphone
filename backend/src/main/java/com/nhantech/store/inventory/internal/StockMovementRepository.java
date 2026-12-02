package com.nhantech.store.inventory.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface StockMovementRepository extends JpaRepository<StockMovementEntity, Long> {
    Page<StockMovementEntity> findByVariantIdOrderByCreatedAtDesc(Long variantId, Pageable pageable);
    Page<StockMovementEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
