package com.nhantech.store.payment.internal;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface PaymentRepository extends JpaRepository<PaymentEntity, Long> {
    Optional<PaymentEntity> findByVnpTxnRef(String vnpTxnRef);
    List<PaymentEntity> findByOrderIdOrderByCreatedAtDesc(Long orderId);
}
