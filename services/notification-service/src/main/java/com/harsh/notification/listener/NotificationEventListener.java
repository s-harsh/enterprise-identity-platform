package com.harsh.notification.listener;

import com.harsh.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationService notificationService;

    @KafkaListener(
            topics = {"user.created", "password.changed", "notification.send"},
            groupId = "notification-service",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onEvent(
            @Payload Map<String, Object> event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.OFFSET) long offset,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(value = "eventId", required = false) String headerEventId) {

        String eventId = headerEventId != null
                ? headerEventId
                : topic + "-" + offset + "-" + partition;

        String eventType = (String) event.getOrDefault("eventType", "UNKNOWN");

        log.info("Received notification event: eventId={}, topic={}, eventType={}", eventId, topic, eventType);
        notificationService.processNotification(eventId, topic, eventType, event);
    }

    @KafkaListener(
            topics = {"user.created.DLT", "password.changed.DLT", "notification.send.DLT"},
            groupId = "notification-service-dlt"
    )
    public void onDeadLetter(
            @Payload Map<String, Object> event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {

        log.error("Notification dead letter on {}: {}", topic, event);
    }
}
