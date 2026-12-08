package com.cityfix.backend.users.dto;

import com.cityfix.backend.users.entity.User;

public record UserSummaryDto(
        Long id,
        String name,
        String email
) {

    public static UserSummaryDto from(User user) {
        if (user == null) {
            return null;
        }
        return new UserSummaryDto(user.getId(), user.getName(), user.getEmail());
    }
}
