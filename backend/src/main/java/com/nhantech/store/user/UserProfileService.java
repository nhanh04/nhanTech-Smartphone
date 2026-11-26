package com.nhantech.store.user;

public interface UserProfileService {

    UserProfileDto getMyProfile(Long userId);

    UserProfileDto updateMyProfile(Long userId, String fullName, String phone);
}
