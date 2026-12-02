package com.nhantech.store.catalog.internal;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface ProductImageRepository extends JpaRepository<ProductImageEntity, Long> {

    List<ProductImageEntity> findByProductIdOrderByPrimaryDescSortOrderAscIdAsc(Long productId);
    List<ProductImageEntity> findByProductIdInOrderByPrimaryDescSortOrderAscIdAsc(Collection<Long> productIds);
    int countByProductId(Long productId);
}
