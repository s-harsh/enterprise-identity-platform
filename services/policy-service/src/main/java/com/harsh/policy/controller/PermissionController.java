package com.harsh.policy.controller;

import com.harsh.policy.domain.Permission;
import com.harsh.policy.repository.PermissionRepository;
import com.harsh.policy.service.RbacService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/policies/permissions")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Permissions", description = "Permission query and enforcement APIs")
public class PermissionController {

    private final PermissionRepository permissionRepository;
    private final RbacService rbacService;

    @GetMapping
    @Operation(summary = "List all permissions")
    public ResponseEntity<List<Permission>> getAllPermissions() {
        return ResponseEntity.ok(permissionRepository.findAll());
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get effective permissions for a user")
    public ResponseEntity<Set<String>> getPermissionsForUser(@PathVariable UUID userId) {
        Set<String> permissions = rbacService.getPermissionsForUser(userId);
        return ResponseEntity.ok(permissions);
    }

    @GetMapping("/check")
    @Operation(summary = "Check whether a user has a specific permission")
    public ResponseEntity<Map<String, Object>> checkPermission(
            @RequestParam UUID userId,
            @RequestParam String resource,
            @RequestParam String action) {

        boolean allowed = rbacService.checkPermission(userId, resource, action);
        log.debug("Permission check: userId={} resource={} action={} -> {}", userId, resource, action, allowed);

        return ResponseEntity.ok(Map.of(
                "userId", userId.toString(),
                "resource", resource,
                "action", action,
                "allowed", allowed
        ));
    }

    @GetMapping("/resource/{resource}")
    @Operation(summary = "List all permissions for a specific resource")
    public ResponseEntity<List<Permission>> getPermissionsByResource(@PathVariable String resource) {
        return ResponseEntity.ok(permissionRepository.findByResource(resource));
    }
}
