package com.harsh.user.listener;

import com.harsh.user.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
@Slf4j
@RequiredArgsConstructor
public class UserEventListener {

    private final UserProfileService userProfileService;

    @KafkaListener(topics = "user.created", groupId = "user-service")
    public void onUserCreated(@Payload Map<String, String> event) {
        log.info("Received user.created event: {}", event);
        try {
            String userIdStr = event.get("userId");
            String email = event.get("email");

            if (userIdStr == null || userIdStr.isBlank()) {
                log.error("user.created event is missing 'userId' field. Event: {}", event);
                return;
            }

            UUID userId = UUID.fromString(userIdStr);

            String displayName = (email != null && email.contains("@"))
                    ? email.split("@")[0]
                    : email;

            userProfileService.createProfile(userId, displayName);
            log.info("Auto-created profile for userId={} displayName={}", userId, displayName);
        } catch (IllegalArgumentException e) {
            log.error("Failed to parse userId from user.created event. Event: {}. Error: {}", event, e.getMessage());
        } catch (Exception e) {
            log.error("Unexpected error processing user.created event: {}. Error: {}", event, e.getMessage(), e);
        }
    }
}
