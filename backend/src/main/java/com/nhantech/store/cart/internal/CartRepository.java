package com.nhantech.store.cart.internal;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface CartRepository extends JpaRepository<CartEntity, Long> {
    Optional<CartEntity> findByUserId(Long userId);
}
