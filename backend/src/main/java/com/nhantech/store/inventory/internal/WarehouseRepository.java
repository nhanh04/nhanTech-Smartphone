package com.nhantech.store.inventory.internal;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface WarehouseRepository extends JpaRepository<WarehouseEntity, Long> {
    Optional<WarehouseEntity> findByCode(String code);
    List<WarehouseEntity> findAllByOrderByIdAsc();
}
