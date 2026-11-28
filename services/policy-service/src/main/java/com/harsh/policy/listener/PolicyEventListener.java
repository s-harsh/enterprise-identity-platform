package com.harsh.policy.listener;

import com.harsh.policy.domain.ProcessedEvent;
import com.harsh.policy.repository.ProcessedEventRepository;
import com.harsh.policy.service.RbacService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Listens for role or policy change events from Kafka and invalidates the entire
 * permission cache so stale entries are not served.
 *
 * Idempotent: duplicate deliveries of the same event (same eventId) are skipped via
 * {@link ProcessedEventRepository}. Retry / DLQ strategy is handled by the
 * {@code DefaultErrorHandler} configured in {@link com.harsh.policy.config.KafkaConsumerConfig}:
 *   - Up to 3 delivery attempts with exponential back-off (1 s, 2 s, 4 s).
 *   - After exhausting retries the record is published to {@code <topic>.DLT}
 *     (consumed and recorded by audit-service for operator visibility).
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class PolicyEventListener {

    private final RbacService rbacService;
    private final ProcessedEventRepository processedEventRepository;

    @KafkaListener(
            topics = {"role.updated", "policy.updated"},
            groupId = "policy-service",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onPolicyChange(
            @Payload Map<String, Object> event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.OFFSET) long offset,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(value = "eventId", required = false) String headerEventId) {

        String eventId = (headerEventId != null && !headerEventId.isBlank())
                ? headerEventId
                : topic + "-" + offset + "-" + partition;

        if (processedEventRepository.existsById(eventId)) {
            log.warn("Duplicate policy/role change event detected — skipping. eventId={}", eventId);
            return;
        }

        log.info("Policy/role change detected on topic [{}], invalidating permission cache. event={}",
                topic, event);

        // Let a failure propagate so the DefaultErrorHandler retries / routes to the DLT
        // instead of silently leaving the permission cache stale.
        rbacService.invalidateAllCache();
        log.info("Permission cache invalidation complete");

        processedEventRepository.save(ProcessedEvent.builder()
                .eventId(eventId)
                .topic(topic)
                .build());
    }
}
