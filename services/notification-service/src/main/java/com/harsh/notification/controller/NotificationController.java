package com.harsh.notification.controller;

import com.harsh.notification.domain.NotificationLog;
import com.harsh.notification.repository.NotificationLogRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications")
public class NotificationController {

    private final NotificationLogRepository notificationLogRepository;

    @GetMapping("/logs/{email}")
    public ResponseEntity<List<NotificationLog>> getLogsByEmail(@PathVariable String email) {
        List<NotificationLog> logs = notificationLogRepository.findByRecipientEmail(email);
        return ResponseEntity.ok(logs);
    }
}
