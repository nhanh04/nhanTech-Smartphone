package com.nhantech.store.catalog.internal;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface ProductVariantRepository extends JpaRepository<ProductVariantEntity, Long> {

    boolean existsBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);
    List<ProductVariantEntity> findByProductIdOrderByIdAsc(Long productId);
    List<ProductVariantEntity> findByProductIdInOrderByIdAsc(Collection<Long> productIds);
    List<ProductVariantEntity> findAllByOrderByIdAsc();
}
