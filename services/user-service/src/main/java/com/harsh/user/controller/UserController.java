package com.harsh.user.controller;

import com.harsh.user.dto.UpdateProfileRequest;
import com.harsh.user.dto.UserProfileResponse;
import com.harsh.user.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "User Profiles", description = "Endpoints for managing user profile data")
public class UserController {

    private final UserProfileService userProfileService;

    @GetMapping("/{userId}/profile")
    @Operation(
            summary = "Get user profile",
            description = "Retrieves the profile for the specified user ID"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile found and returned"),
            @ApiResponse(responseCode = "404", description = "Profile not found for the given userId")
    })
    public ResponseEntity<UserProfileResponse> getProfile(
            @Parameter(description = "UUID of the user whose profile to retrieve", required = true)
            @PathVariable UUID userId) {
        UserProfileResponse response = userProfileService.getProfile(userId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{userId}/profile")
    @Operation(
            summary = "Update user profile",
            description = "Updates one or more fields on an existing user profile. Only non-null fields in the request body are applied."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile updated successfully"),
            @ApiResponse(responseCode = "404", description = "Profile not found for the given userId"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload")
    })
    public ResponseEntity<UserProfileResponse> updateProfile(
            @Parameter(description = "UUID of the user whose profile to update", required = true)
            @PathVariable UUID userId,
            @RequestBody UpdateProfileRequest request) {
        UserProfileResponse response = userProfileService.updateProfile(userId, request);
        return ResponseEntity.ok(response);
    }
}
