package com.nhantech.store.catalog.internal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface BrandRepository extends JpaRepository<BrandEntity, Long> {
    boolean existsByNameIgnoreCase(String name);
    boolean existsBySlugIgnoreCase(String slug);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
    boolean existsBySlugIgnoreCaseAndIdNot(String slug, Long id);
    List<BrandEntity> findAllByOrderByNameAsc();
}
