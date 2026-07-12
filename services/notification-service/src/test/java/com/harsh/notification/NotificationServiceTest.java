package com.harsh.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.harsh.notification.domain.NotificationLog;
import com.harsh.notification.repository.NotificationLogRepository;
import com.harsh.notification.repository.ProcessedEventRepository;
import com.harsh.notification.service.EmailService;
import com.harsh.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private ProcessedEventRepository processedEventRepository;

    @Mock
    private NotificationLogRepository notificationLogRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private NotificationService notificationService;

    // -----------------------------------------------------------------------
    // Test 1: Duplicate event is skipped — EmailService must never be called
    // -----------------------------------------------------------------------
    @Test
    void processNotification_skipsWhenDuplicateEventId() {
        String eventId = "evt-duplicate-001";
        when(processedEventRepository.existsById(eventId)).thenReturn(true);

        Map<String, Object> payload = new HashMap<>();
        payload.put("email", "user@example.com");
        payload.put("eventType", "USER_CREATED");

        notificationService.processNotification(eventId, "user.created", "USER_CREATED", payload);

        verify(emailService, never()).sendWelcomeEmail(anyString(), anyString());
        verify(emailService, never()).sendPasswordChangedAlert(anyString());
        verify(notificationLogRepository, never()).save(any());
        verify(processedEventRepository, never()).save(any());
    }

    // -----------------------------------------------------------------------
    // Test 2: USER_CREATED event sends a welcome email and persists records
    // -----------------------------------------------------------------------
    @Test
    void processNotification_sendsWelcomeForUserCreated() {
        String eventId = "evt-new-user-001";
        when(processedEventRepository.existsById(eventId)).thenReturn(false);

        Map<String, Object> payload = new HashMap<>();
        payload.put("email", "alice@example.com");
        payload.put("eventType", "USER_CREATED");

        notificationService.processNotification(eventId, "user.created", "USER_CREATED", payload);

        verify(emailService, times(1)).sendWelcomeEmail("alice@example.com", "alice");
        verify(processedEventRepository, times(1)).save(any());
        verify(notificationLogRepository, times(1)).save(any());
    }

    // -----------------------------------------------------------------------
    // Test 3: Missing email in payload results in a SKIPPED log, no email sent
    // -----------------------------------------------------------------------
    @Test
    void processNotification_skipsWhenEmailNull() {
        String eventId = "evt-no-email-001";
        when(processedEventRepository.existsById(eventId)).thenReturn(false);

        Map<String, Object> payload = new HashMap<>();
        payload.put("eventType", "USER_CREATED");
        // deliberately no "email" key

        notificationService.processNotification(eventId, "user.created", "USER_CREATED", payload);

        verify(emailService, never()).sendWelcomeEmail(anyString(), anyString());
        verify(emailService, never()).sendPasswordChangedAlert(anyString());

        ArgumentCaptor<NotificationLog> logCaptor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository, times(1)).save(logCaptor.capture());
        assertThat(logCaptor.getValue().getStatus()).isEqualTo("SKIPPED");
    }
}
