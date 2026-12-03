package com.nhantech.store.order.internal;

import com.nhantech.store.order.OrderStatus;
import com.nhantech.store.order.PaymentMethod;
import com.nhantech.store.order.PaymentStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface OrderRepository extends JpaRepository<OrderEntity, Long>, JpaSpecificationExecutor<OrderEntity> {

    Optional<OrderEntity> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    Page<OrderEntity> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @Query("""
        SELECT o FROM OrderEntity o
        WHERE o.status = :status
          AND o.paymentMethod = :paymentMethod
          AND o.paymentStatus <> :paidStatus
          AND o.reservationExpiresAt IS NOT NULL
          AND o.reservationExpiresAt < :now
        """)
    List<OrderEntity> findExpiredPendingOrders(
        @Param("status") OrderStatus status,
        @Param("paymentMethod") PaymentMethod paymentMethod,
        @Param("paidStatus") PaymentStatus paidStatus,
        @Param("now") Instant now
    );
}
