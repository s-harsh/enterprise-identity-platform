package com.harsh.user.dto;

import com.harsh.user.domain.UserProfile;

import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        UUID userId,
        String displayName,
        String avatarUrl,
        String phone,
        String timezone,
        String locale
) {
    public static UserProfileResponse from(UserProfile p) {
        return new UserProfileResponse(
                p.getId(),
                p.getUserId(),
                p.getDisplayName(),
                p.getAvatarUrl(),
                p.getPhone(),
                p.getTimezone(),
                p.getLocale()
        );
    }
}
