package com.harsh.audit.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.harsh.audit.domain.AuditLog;
import com.harsh.audit.domain.ProcessedEvent;
import com.harsh.audit.repository.AuditLogRepository;
import com.harsh.audit.repository.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    /**
     * Processes a Kafka event and persists it as an immutable audit log entry.
     * Idempotent: if the event was already processed (same eventId) it is silently skipped.
     *
     * @param eventId   unique identifier for the event (from header or derived from offset/partition)
     * @param topic     source Kafka topic
     * @param offset    Kafka offset of the record
     * @param partition Kafka partition the record was consumed from
     * @param payload   deserialized event payload as a key-value map
     */
    public void processEvent(String eventId,
                             String topic,
                             long offset,
                             int partition,
                             Map<String, Object> payload) {

        // --- Idempotency guard ---
        if (processedEventRepository.existsById(eventId)) {
            log.warn("Duplicate event detected — skipping. eventId={}, topic={}", eventId, topic);
            return;
        }

        // --- Extract well-known fields from the payload ---
        String eventType = extractString(payload, "eventType", "UNKNOWN");
        String userId    = extractString(payload, "userId", null);

        // --- Serialise the full payload to a JSON string for JSONB storage ---
        String payloadJson;
        try {
            payloadJson = objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialise payload for eventId={}: {}", eventId, e.getMessage(), e);
            payloadJson = "{}";
        }

        // --- Persist audit log ---
        AuditLog auditLog = AuditLog.builder()
                .eventId(eventId)
                .eventType(eventType)
                .userId(userId)
                .payload(payloadJson)
                .topic(topic)
                .kafkaOffset(offset)
                .kafkaPartition(partition)
                .build();

        auditLogRepository.save(auditLog);

        // --- Mark event as processed ---
        ProcessedEvent processed = ProcessedEvent.builder()
                .eventId(eventId)
                .topic(topic)
                .build();

        processedEventRepository.save(processed);

        log.info("Audit log stored: eventId={}, eventType={}", eventId, eventType);
    }

    /**
     * Returns a paginated list of audit logs for a specific user, ordered by creation date descending.
     *
     * @param userId user identifier
     * @param page   zero-based page index
     * @param size   page size
     * @return page of audit logs
     */
    @Transactional(readOnly = true)
    public Page<AuditLog> findByUser(String userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return auditLogRepository.findByUserId(userId, pageable);
    }

    /**
     * Returns the 50 most recent audit log entries across all users and event types.
     *
     * @return list of recent audit logs
     */
    @Transactional(readOnly = true)
    public List<AuditLog> findRecent() {
        return auditLogRepository.findTop50ByOrderByCreatedAtDesc();
    }

    // --- helpers ---

    private String extractString(Map<String, Object> map, String key, String defaultValue) {
        Object value = map.get(key);
        return value != null ? value.toString() : defaultValue;
    }
}
