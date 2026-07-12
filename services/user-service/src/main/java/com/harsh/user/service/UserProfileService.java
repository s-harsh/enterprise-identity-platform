package com.harsh.user.service;

import com.harsh.user.domain.UserProfile;
import com.harsh.user.dto.UpdateProfileRequest;
import com.harsh.user.dto.UserProfileResponse;
import com.harsh.user.exception.ResourceNotFoundException;
import com.harsh.user.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserProfileRepository userProfileRepository;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID userId) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("UserProfile", "userId", userId));
        return UserProfileResponse.from(profile);
    }

    @Transactional
    public UserProfileResponse createProfile(UUID userId, String displayName) {
        UserProfile profile = UserProfile.builder()
                .userId(userId)
                .displayName(displayName)
                .timezone("UTC")
                .locale("en")
                .build();
        UserProfile saved = userProfileRepository.save(profile);
        return UserProfileResponse.from(saved);
    }

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("UserProfile", "userId", userId));

        if (request.displayName() != null) {
            profile.setDisplayName(request.displayName());
        }
        if (request.avatarUrl() != null) {
            profile.setAvatarUrl(request.avatarUrl());
        }
        if (request.phone() != null) {
            profile.setPhone(request.phone());
        }
        if (request.timezone() != null) {
            profile.setTimezone(request.timezone());
        }
        if (request.locale() != null) {
            profile.setLocale(request.locale());
        }

        UserProfile saved = userProfileRepository.save(profile);
        return UserProfileResponse.from(saved);
    }
}
