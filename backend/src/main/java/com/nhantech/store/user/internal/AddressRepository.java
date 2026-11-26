package com.nhantech.store.user.internal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface AddressRepository extends JpaRepository<AddressEntity, Long> {
    List<AddressEntity> findByUserIdOrderByDefaultAddressDescIdAsc(Long userId);
}
