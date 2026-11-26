package com.nhantech.store.user;

import java.util.Optional;

/**
 * Public user access contract used by Authentication module.
 */
public interface UserAccessService {

    Optional<UserAuthView> findAuthByEmail(String email);

    Optional<UserAuthView> findAuthById(Long userId);

    UserAuthView createCustomerUser(String email, String passwordHash, String fullName, String phone);

    void markEmailVerified(Long userId);

    void updatePasswordHash(Long userId, String newPasswordHash);
}
