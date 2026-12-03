package com.nhantech.store.user.internal;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;

interface PermissionRepository extends JpaRepository<PermissionEntity, Long> {
    List<PermissionEntity> findAllByOrderByCodeAsc();

    Set<PermissionEntity> findByCodeIn(Collection<String> codes);
}
