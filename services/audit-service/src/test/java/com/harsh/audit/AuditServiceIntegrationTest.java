package com.harsh.audit;

import com.harsh.audit.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class AuditServiceIntegrationTest {

    // ---------------------------------------------------------------------------
    // Testcontainers — one PostgreSQL and one Kafka instance shared across tests
    // ---------------------------------------------------------------------------

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("identity_db")
                    .withUsername("postgres")
                    .withPassword("postgres");

    @Container
    static KafkaContainer kafka =
            new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.0"));

    /**
     * Wire the dynamically allocated container ports to the Spring Boot
     * {@code spring.datasource.*} and {@code spring.kafka.*} properties so that
     * the application context connects to the correct containers.
     */
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        // PostgreSQL
        registry.add("spring.datasource.url",      postgres::getJdbcUrl);
        registry.add("spring.datasource.username",  postgres::getUsername);
        registry.add("spring.datasource.password",  postgres::getPassword);

        // Flyway needs the same overrides (Spring Boot auto-configures it from datasource)
        // No extra config required.

        // Kafka
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);

        // Skip DDL validation — Flyway will create the schema
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    }

    // ---------------------------------------------------------------------------
    // Autowired beans
    // ---------------------------------------------------------------------------

    @Autowired
    KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    AuditLogRepository auditLogRepository;

    // ---------------------------------------------------------------------------
    // Tests
    // ---------------------------------------------------------------------------

    /**
     * Publishes a single {@code USER_LOGIN} event and verifies that the consumer
     * persisted exactly one audit log entry with the correct event type.
     */
    @Test
    void publishEventAndVerifyAuditLog() throws InterruptedException {
        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "USER_LOGIN");
        event.put("userId", "test-user-123");
        event.put("timestamp", System.currentTimeMillis());

        kafkaTemplate.send("user.login", event);

        // Allow time for the consumer to process the message
        Thread.sleep(3_000L);

        var logs = auditLogRepository.findAll();

        assertThat(logs).hasSizeGreaterThanOrEqualTo(1);
        assertThat(logs.get(0).getEventType()).isEqualTo("USER_LOGIN");
    }

    /**
     * Verifies that sending the same event twice (with the same {@code eventId} header)
     * results in only ONE audit log being stored — demonstrating idempotent consumption.
     */
    @Test
    void idempotencyTest() throws InterruptedException {
        String idempotentUserId = "idempotent-user-456";
        String sharedEventId   = "fixed-event-id-for-idempotency-test";

        Map<String, Object> event = new HashMap<>();
        event.put("eventType", "USER_LOGIN");
        event.put("userId", idempotentUserId);
        event.put("timestamp", System.currentTimeMillis());

        // Send the same logical event twice with an identical eventId header
        org.springframework.kafka.support.KafkaHeaders.class.getName(); // warm up
        var producerRecord1 = new org.apache.kafka.clients.producer.ProducerRecord<String, Object>("user.login", event);
        producerRecord1.headers().add("eventId", sharedEventId.getBytes());

        var producerRecord2 = new org.apache.kafka.clients.producer.ProducerRecord<String, Object>("user.login", event);
        producerRecord2.headers().add("eventId", sharedEventId.getBytes());

        kafkaTemplate.send(producerRecord1);
        kafkaTemplate.send(producerRecord2);

        // Allow time for both messages to be consumed
        Thread.sleep(3_000L);

        // Only one entry should be stored for this userId due to idempotency guard
        var logsForUser = auditLogRepository.findByUserId(
                idempotentUserId,
                org.springframework.data.domain.PageRequest.of(0, 10)
        );

        assertThat(logsForUser.getTotalElements()).isEqualTo(1L);
    }
}
