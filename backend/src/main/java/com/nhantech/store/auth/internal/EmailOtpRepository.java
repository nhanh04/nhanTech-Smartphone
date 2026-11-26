package com.nhantech.store.auth.internal;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface EmailOtpRepository extends JpaRepository<EmailOtpEntity, Long> {

    Optional<EmailOtpEntity> findTopByEmailIgnoreCaseAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
        String email,
        OtpPurpose purpose
    );

    List<EmailOtpEntity> findByEmailIgnoreCaseAndPurposeAndUsedAtIsNull(String email, OtpPurpose purpose);

    @Modifying
    @Query("UPDATE EmailOtpEntity o SET o.usedAt = :now WHERE LOWER(o.email) = LOWER(:email) AND o.purpose = :purpose AND o.usedAt IS NULL")
    void invalidateActiveOtps(
        @Param("email") String email,
        @Param("purpose") OtpPurpose purpose,
        @Param("now") Instant now
    );
}
