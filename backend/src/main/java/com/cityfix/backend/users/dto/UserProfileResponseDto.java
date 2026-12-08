package com.cityfix.backend.users.dto;

import com.cityfix.backend.users.entity.Role;
import com.cityfix.backend.users.entity.User;
import java.time.Instant;

public record UserProfileResponseDto(
        Long id,
        String name,
        String email,
        Role role,
        Instant createdAt
) {

    public static UserProfileResponseDto from(User user) {
        return new UserProfileResponseDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}
