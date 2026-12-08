package com.cityfix.backend.users.service;

import com.cityfix.backend.users.dto.UserProfileResponseDto;

public interface UserService {

    UserProfileResponseDto getProfile(Long userId);
}
