package com.harsh.user;

import com.harsh.user.domain.UserProfile;
import com.harsh.user.dto.UpdateProfileRequest;
import com.harsh.user.dto.UserProfileResponse;
import com.harsh.user.exception.ResourceNotFoundException;
import com.harsh.user.repository.UserProfileRepository;
import com.harsh.user.service.UserProfileService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceTest {

    @Mock
    private UserProfileRepository userProfileRepository;

    @InjectMocks
    private UserProfileService userProfileService;

    // ---------------------------------------------------------------------------
    // getProfile
    // ---------------------------------------------------------------------------

    @Test
    @DisplayName("getProfile throws ResourceNotFoundException when profile does not exist")
    void getProfile_throwsWhenNotFound() {
        UUID userId = UUID.randomUUID();
        when(userProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userProfileService.getProfile(userId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(userId.toString());

        verify(userProfileRepository, times(1)).findByUserId(userId);
    }

    @Test
    @DisplayName("getProfile returns UserProfileResponse when profile exists")
    void getProfile_returnsResponseWhenFound() {
        UUID userId = UUID.randomUUID();
        UserProfile profile = buildSampleProfile(userId, "alice", "UTC", "en");
        when(userProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));

        UserProfileResponse response = userProfileService.getProfile(userId);

        assertThat(response).isNotNull();
        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.displayName()).isEqualTo("alice");
        assertThat(response.timezone()).isEqualTo("UTC");
        assertThat(response.locale()).isEqualTo("en");
    }

    // ---------------------------------------------------------------------------
    // createProfile
    // ---------------------------------------------------------------------------

    @Test
    @DisplayName("createProfile saves a new UserProfile and returns the response")
    void createProfile_savesAndReturns() {
        UUID userId = UUID.randomUUID();
        String displayName = "bob";

        UserProfile saved = buildSampleProfile(userId, displayName, "UTC", "en");
        when(userProfileRepository.save(any(UserProfile.class))).thenReturn(saved);

        UserProfileResponse response = userProfileService.createProfile(userId, displayName);

        assertThat(response).isNotNull();
        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.displayName()).isEqualTo(displayName);

        ArgumentCaptor<UserProfile> captor = ArgumentCaptor.forClass(UserProfile.class);
        verify(userProfileRepository, times(1)).save(captor.capture());

        UserProfile captured = captor.getValue();
        assertThat(captured.getUserId()).isEqualTo(userId);
        assertThat(captured.getDisplayName()).isEqualTo(displayName);
        assertThat(captured.getTimezone()).isEqualTo("UTC");
        assertThat(captured.getLocale()).isEqualTo("en");
    }

    // ---------------------------------------------------------------------------
    // updateProfile
    // ---------------------------------------------------------------------------

    @Test
    @DisplayName("updateProfile throws ResourceNotFoundException when profile does not exist")
    void updateProfile_throwsWhenNotFound() {
        UUID userId = UUID.randomUUID();
        when(userProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        UpdateProfileRequest request = new UpdateProfileRequest("NewName", null, null, null, null);

        assertThatThrownBy(() -> userProfileService.updateProfile(userId, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(userId.toString());

        verify(userProfileRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateProfile applies only non-null fields and saves")
    void updateProfile_appliesNonNullFields() {
        UUID userId = UUID.randomUUID();
        UserProfile existing = buildSampleProfile(userId, "oldName", "UTC", "en");
        when(userProfileRepository.findByUserId(userId)).thenReturn(Optional.of(existing));

        UserProfile updated = buildSampleProfile(userId, "newName", "America/New_York", "en");
        when(userProfileRepository.save(any(UserProfile.class))).thenReturn(updated);

        UpdateProfileRequest request = new UpdateProfileRequest("newName", null, null, "America/New_York", null);

        UserProfileResponse response = userProfileService.updateProfile(userId, request);

        assertThat(response.displayName()).isEqualTo("newName");
        assertThat(response.timezone()).isEqualTo("America/New_York");
        // locale was null in request — existing value should be preserved
        assertThat(existing.getLocale()).isEqualTo("en");

        verify(userProfileRepository, times(1)).save(existing);
    }

    @Test
    @DisplayName("updateProfile ignores all-null request and saves unchanged profile")
    void updateProfile_allNullRequestPreservesExistingFields() {
        UUID userId = UUID.randomUUID();
        UserProfile existing = buildSampleProfile(userId, "carol", "Europe/Berlin", "de");
        when(userProfileRepository.findByUserId(userId)).thenReturn(Optional.of(existing));
        when(userProfileRepository.save(any(UserProfile.class))).thenReturn(existing);

        UpdateProfileRequest request = new UpdateProfileRequest(null, null, null, null, null);

        UserProfileResponse response = userProfileService.updateProfile(userId, request);

        assertThat(response.displayName()).isEqualTo("carol");
        assertThat(response.timezone()).isEqualTo("Europe/Berlin");
        assertThat(response.locale()).isEqualTo("de");

        verify(userProfileRepository, times(1)).save(existing);
    }

    // ---------------------------------------------------------------------------
    // helpers
    // ---------------------------------------------------------------------------

    private UserProfile buildSampleProfile(UUID userId, String displayName, String timezone, String locale) {
        return UserProfile.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .displayName(displayName)
                .avatarUrl(null)
                .phone(null)
                .timezone(timezone)
                .locale(locale)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }
}
