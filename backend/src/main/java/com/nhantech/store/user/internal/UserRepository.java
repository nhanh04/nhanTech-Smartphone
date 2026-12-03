package com.nhantech.store.user.internal;

import com.nhantech.store.user.UserStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface UserRepository extends JpaRepository<UserEntity, Long>, JpaSpecificationExecutor<UserEntity> {

    Optional<UserEntity> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("""
        SELECT COUNT(DISTINCT u.id)
        FROM UserEntity u
        JOIN u.roles r
        WHERE r.code = :roleCode AND u.status = :status
        """)
    long countByRoleCodeAndStatus(@Param("roleCode") String roleCode, @Param("status") UserStatus status);

    Page<UserEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
