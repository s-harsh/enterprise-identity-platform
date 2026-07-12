package com.harsh.audit.controller;

import com.harsh.audit.domain.AuditLog;
import com.harsh.audit.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
@Tag(name = "Audit", description = "Query audit logs")
public class AuditController {

    private final AuditService auditService;

    /**
     * Returns the 50 most recently stored audit log entries.
     *
     * @return list of recent audit logs ordered newest-first
     */
    @GetMapping("/recent")
    @Operation(summary = "Get recent audit logs", description = "Returns the 50 most recent audit log entries across all users.")
    public ResponseEntity<List<AuditLog>> getRecent() {
        return ResponseEntity.ok(auditService.findRecent());
    }

    /**
     * Returns a paginated view of audit logs for a specific user.
     *
     * @param userId user identifier to filter by
     * @param page   zero-based page index (default 0)
     * @param size   number of records per page (default 20)
     * @return paginated audit logs for the requested user
     */
    @GetMapping("/user/{userId}")
    @Operation(summary = "Get audit logs by user", description = "Returns a paginated list of audit logs for the given userId.")
    public ResponseEntity<Page<AuditLog>> getByUser(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(auditService.findByUser(userId, page, size));
    }
}
