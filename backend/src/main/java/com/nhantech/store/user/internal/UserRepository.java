package com.nhantech.store.user.internal;

import com.nhantech.store.user.UserStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("""
        SELECT COUNT(DISTINCT u.id)
        FROM UserEntity u
        JOIN u.roles r
        WHERE r.code = :roleCode AND u.status = :status
        """)
    long countByRoleCodeAndStatus(@Param("roleCode") String roleCode, @Param("status") UserStatus status);

    @Query("""
        SELECT u FROM UserEntity u
        WHERE LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
           OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
        ORDER BY u.createdAt DESC
        """)
    Page<UserEntity> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    Page<UserEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
