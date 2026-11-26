package com.nhantech.store.user.internal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface PermissionRepository extends JpaRepository<PermissionEntity, Long> {
    List<PermissionEntity> findAllByOrderByCodeAsc();
}
