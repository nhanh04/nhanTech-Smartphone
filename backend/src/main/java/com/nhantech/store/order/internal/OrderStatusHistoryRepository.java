package com.nhantech.store.order.internal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistoryEntity, Long> {
    List<OrderStatusHistoryEntity> findByOrderIdOrderByCreatedAtAsc(Long orderId);
}
