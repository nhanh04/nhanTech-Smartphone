package com.nhantech.store.user.internal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;

interface RoleRepository extends JpaRepository<RoleEntity, Long> {

    Optional<RoleEntity> findByCode(String code);

    Set<RoleEntity> findByCodeIn(Collection<String> codes);

    List<RoleEntity> findAllByOrderByCodeAsc();
}
