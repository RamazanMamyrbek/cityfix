package com.cityfix.backend.users.service;

import com.cityfix.backend.auth.security.AuthenticatedUser;
import com.cityfix.backend.common.dto.PageResponseDto;
import com.cityfix.backend.users.dto.CreateUserRequestDto;
import com.cityfix.backend.users.dto.ResetUserPasswordRequestDto;
import com.cityfix.backend.users.dto.UpdateUserRequestDto;
import com.cityfix.backend.users.dto.UserProfileResponseDto;
import com.cityfix.backend.users.entity.Role;

public interface AdminUserService {

    PageResponseDto<UserProfileResponseDto> listUsers(
            Role role,
            String search,
            int page,
            int size,
            AuthenticatedUser currentUser
    );

    UserProfileResponseDto createUser(CreateUserRequestDto request, AuthenticatedUser currentUser);

    UserProfileResponseDto updateUser(Long id, UpdateUserRequestDto request, AuthenticatedUser currentUser);

    void resetPassword(Long id, ResetUserPasswordRequestDto request, AuthenticatedUser currentUser);

    void deleteUser(Long id, AuthenticatedUser currentUser);
}
