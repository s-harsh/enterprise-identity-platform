package com.harsh.notification.service;

import com.harsh.notification.domain.NotificationLog;
import com.harsh.notification.domain.ProcessedEvent;
import com.harsh.notification.repository.NotificationLogRepository;
import com.harsh.notification.repository.ProcessedEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class NotificationService {

    private final NotificationLogRepository notificationLogRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final EmailService emailService;
    private final ObjectMapper objectMapper;

    public void processNotification(String eventId, String topic, String eventType, Map<String, Object> payload) {
        // 1. Idempotency check
        if (processedEventRepository.existsById(eventId)) {
            log.warn("Duplicate notification event {}, skipping", eventId);
            return;
        }

        // 2. Extract recipient email
        String recipientEmail = (String) payload.get("email");

        // 3. Handle missing email
        if (recipientEmail == null) {
            log.warn("No email found in payload for event {}, eventType={}", eventId, eventType);
            notificationLogRepository.save(NotificationLog.builder()
                    .eventId(eventId)
                    .recipientEmail("unknown")
                    .notificationType(eventType)
                    .status("SKIPPED")
                    .errorMessage("No recipient email in payload")
                    .build());
            return;
        }

        String status = "SENT";
        String errorMsg = null;

        // 4. Dispatch to correct email handler
        try {
            switch (eventType) {
                case "USER_CREATED" -> emailService.sendWelcomeEmail(recipientEmail, recipientEmail.split("@")[0]);
                case "PASSWORD_CHANGED" -> emailService.sendPasswordChangedAlert(recipientEmail);
                default -> log.debug("No notification template for eventType={}", eventType);
            }
        } catch (RuntimeException e) {
            status = "FAILED";
            errorMsg = e.getMessage();
            // Rethrow so Kafka error handler triggers retry / DLQ
            throw e;
        } finally {
            // 5. Persist idempotency record and audit log only when we exit normally
            //    (the finally block always runs; on exception we still reach here, but
            //     the transaction will be rolled back by the rethrow — so we save only
            //     on the success path by checking status)
            if (!"FAILED".equals(status)) {
                processedEventRepository.save(ProcessedEvent.builder()
                        .eventId(eventId)
                        .topic(topic)
                        .build());

                notificationLogRepository.save(NotificationLog.builder()
                        .eventId(eventId)
                        .recipientEmail(recipientEmail)
                        .notificationType(eventType)
                        .status(status)
                        .errorMessage(errorMsg)
                        .build());
            }
        }
    }
}
