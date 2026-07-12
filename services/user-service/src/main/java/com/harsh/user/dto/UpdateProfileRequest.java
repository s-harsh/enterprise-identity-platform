package com.harsh.user.dto;

public record UpdateProfileRequest(
        String displayName,
        String avatarUrl,
        String phone,
        String timezone,
        String locale
) {
}
