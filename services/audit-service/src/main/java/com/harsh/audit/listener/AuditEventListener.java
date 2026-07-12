package com.harsh.audit.listener;

import com.harsh.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Consumes domain events from all relevant Kafka topics and delegates to
 * {@link AuditService} for idempotent persistence.
 *
 * Retry / DLQ strategy is handled by the {@code DefaultErrorHandler} configured
 * in {@link com.harsh.audit.config.KafkaConsumerConfig}:
 *   - Up to 3 delivery attempts with exponential back-off (1 s, 2 s, 4 s).
 *   - After exhausting retries the record is published to {@code <topic>.DLT}.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class AuditEventListener {

    private final AuditService auditService;

    /**
     * Main listener — consumes all domain events that should be audited.
     *
     * @param event          deserialized event payload
     * @param topic          source Kafka topic (injected from record header)
     * @param offset         Kafka record offset (used as fallback event-id component)
     * @param partition      Kafka partition (used as fallback event-id component)
     * @param headerEventId  optional {@code eventId} header set by producers;
     *                       when absent, a deterministic surrogate is derived from
     *                       topic + offset + partition.
     */
    @KafkaListener(
            topics = {
                "user.login",
                "user.logout",
                "user.created",
                "password.changed",
                "role.updated",
                "policy.updated"
            },
            groupId = "audit-service",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onEvent(
            @Payload Map<String, Object> event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.OFFSET) long offset,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(value = "eventId", required = false) String headerEventId) {

        log.debug("Received event on topic={} offset={} partition={}", topic, offset, partition);

        // Derive a stable event-id: prefer the producer-supplied header, fall back to
        // a composite key that is unique within the topic log.
        String eventId = (headerEventId != null && !headerEventId.isBlank())
                ? headerEventId
                : topic + "-" + offset + "-" + partition;

        auditService.processEvent(eventId, topic, offset, partition, event);
    }

    /**
     * Dead-letter listener — consumes records that failed after all retry attempts.
     * The record is still persisted to the audit log (with eventType {@code DLT_RECEIVED})
     * so operators have full visibility of processing failures.
     *
     * @param event deserialized (possibly malformed) event payload
     * @param topic DLT topic name (e.g. {@code user.login.DLT})
     */
    @KafkaListener(
            topics = {
                "user.login.DLT",
                "user.logout.DLT",
                "user.created.DLT",
                "password.changed.DLT",
                "role.updated.DLT",
                "policy.updated.DLT"
            },
            groupId = "audit-service-dlt"
    )
    public void onDeadLetter(
            @Payload Map<String, Object> event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {

        log.error("Dead letter received on {}: {}", topic, event);

        // Stamp the payload with the DLT event type so it is easily queryable
        event.put("eventType", "DLT_RECEIVED");
        event.put("dltSourceTopic", topic);

        // Use a synthetic event-id to avoid clashing with a previously stored entry
        String dltEventId = "DLT-" + topic + "-" + System.currentTimeMillis();

        auditService.processEvent(dltEventId, topic, -1L, -1, event);
    }
}
