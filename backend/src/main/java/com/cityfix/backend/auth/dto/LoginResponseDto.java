package com.cityfix.backend.auth.dto;

import com.cityfix.backend.users.dto.UserProfileResponseDto;

public record LoginResponseDto(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UserProfileResponseDto user
) {
}
