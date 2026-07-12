package com.harsh.auth.event;

import com.harsh.auth.domain.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class AuthEventPublisher {

    private static final String TOPIC_USER_LOGIN   = "user.login";
    private static final String TOPIC_USER_LOGOUT  = "user.logout";
    private static final String TOPIC_USER_CREATED = "user.created";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishUserLogin(User user) {
        Map<String, Object> payload = Map.of(
                "userId",    user.getId().toString(),
                "email",     user.getEmail(),
                "timestamp", Instant.now().toString(),
                "eventType", "USER_LOGIN"
        );
        kafkaTemplate.send(TOPIC_USER_LOGIN, user.getId().toString(), payload)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish USER_LOGIN event for userId={}: {}",
                                user.getId(), ex.getMessage());
                    } else {
                        log.info("Published USER_LOGIN event for userId={} to partition {}",
                                user.getId(),
                                result.getRecordMetadata().partition());
                    }
                });
    }

    public void publishUserLogout(String userId) {
        Map<String, Object> payload = Map.of(
                "userId",    userId,
                "timestamp", Instant.now().toString(),
                "eventType", "USER_LOGOUT"
        );
        kafkaTemplate.send(TOPIC_USER_LOGOUT, userId, payload)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish USER_LOGOUT event for userId={}: {}",
                                userId, ex.getMessage());
                    } else {
                        log.info("Published USER_LOGOUT event for userId={} to partition {}",
                                userId,
                                result.getRecordMetadata().partition());
                    }
                });
    }

    public void publishUserCreated(User user) {
        Map<String, Object> payload = Map.of(
                "userId",    user.getId().toString(),
                "email",     user.getEmail(),
                "timestamp", Instant.now().toString(),
                "eventType", "USER_CREATED"
        );
        kafkaTemplate.send(TOPIC_USER_CREATED, user.getId().toString(), payload)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish USER_CREATED event for userId={}: {}",
                                user.getId(), ex.getMessage());
                    } else {
                        log.info("Published USER_CREATED event for userId={} to partition {}",
                                user.getId(),
                                result.getRecordMetadata().partition());
                    }
                });
    }
}
