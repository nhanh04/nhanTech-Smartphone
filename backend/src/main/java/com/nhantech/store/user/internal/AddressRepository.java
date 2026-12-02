package com.nhantech.store.user.internal;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface AddressRepository extends JpaRepository<AddressEntity, Long> {

    List<AddressEntity> findByUserIdOrderByDefaultAddressDescIdAsc(Long userId);

    Optional<AddressEntity> findByIdAndUserId(Long id, Long userId);

    @Modifying
    @Query("UPDATE AddressEntity a SET a.defaultAddress = false WHERE a.userId = :userId AND a.defaultAddress = true")
    void clearDefaultForUser(@Param("userId") Long userId);
}
