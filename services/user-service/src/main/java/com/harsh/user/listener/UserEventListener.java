package com.harsh.user.listener;

import com.harsh.user.domain.ProcessedEvent;
import com.harsh.user.repository.ProcessedEventRepository;
import com.harsh.user.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/**
 * Consumes {@code user.created} events and auto-creates the corresponding profile.
 *
 * Idempotent: duplicate deliveries of the same event (same eventId) are skipped via
 * {@link ProcessedEventRepository}. Retry / DLQ strategy is handled by the
 * {@code DefaultErrorHandler} configured in {@link com.harsh.user.config.KafkaConsumerConfig}:
 *   - Up to 3 delivery attempts with exponential back-off (1 s, 2 s, 4 s).
 *   - After exhausting retries the record is published to {@code <topic>.DLT}
 *     (consumed and recorded by audit-service for operator visibility).
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class UserEventListener {

    private final UserProfileService userProfileService;
    private final ProcessedEventRepository processedEventRepository;

    @KafkaListener(
            topics = "user.created",
            groupId = "user-service",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onUserCreated(
            @Payload Map<String, String> event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.OFFSET) long offset,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(value = "eventId", required = false) String headerEventId) {

        String eventId = (headerEventId != null && !headerEventId.isBlank())
                ? headerEventId
                : topic + "-" + offset + "-" + partition;

        if (processedEventRepository.existsById(eventId)) {
            log.warn("Duplicate user.created event detected — skipping. eventId={}", eventId);
            return;
        }

        log.info("Received user.created event: {}", event);

        String userIdStr = event.get("userId");
        String email = event.get("email");

        if (userIdStr == null || userIdStr.isBlank()) {
            // Let this propagate so the DefaultErrorHandler retries / routes to the DLT —
            // a malformed event should be surfaced, not silently dropped.
            throw new IllegalArgumentException("user.created event is missing 'userId' field. Event: " + event);
        }

        UUID userId = UUID.fromString(userIdStr);

        String displayName = (email != null && email.contains("@"))
                ? email.split("@")[0]
                : email;

        userProfileService.createProfile(userId, displayName);
        log.info("Auto-created profile for userId={} displayName={}", userId, displayName);

        processedEventRepository.save(ProcessedEvent.builder()
                .eventId(eventId)
                .topic(topic)
                .build());
    }
}
