package com.nhantech.store.order.internal;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface OrderItemRepository extends JpaRepository<OrderItemEntity, Long> {
    List<OrderItemEntity> findByOrderIdOrderByIdAsc(Long orderId);
    List<OrderItemEntity> findByOrderIdIn(Collection<Long> orderIds);
}
