package com.harsh.policy.controller;

import com.harsh.policy.domain.Role;
import com.harsh.policy.repository.RoleRepository;
import com.harsh.policy.service.RbacService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/policies/roles")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Roles", description = "Role management and user-role assignment APIs")
public class RoleController {

    private final RoleRepository roleRepository;
    private final RbacService rbacService;

    @GetMapping
    @Operation(summary = "List all roles")
    public ResponseEntity<List<Role>> getAllRoles() {
        return ResponseEntity.ok(roleRepository.findAll());
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get roles assigned to a user")
    public ResponseEntity<List<String>> getRolesForUser(@PathVariable UUID userId) {
        List<String> roles = rbacService.getRolesForUser(userId);
        return ResponseEntity.ok(roles);
    }

    @PostMapping("/user/{userId}/assign")
    @Operation(summary = "Assign a role to a user")
    public ResponseEntity<Void> assignRole(
            @PathVariable UUID userId,
            @RequestParam String roleName) {
        rbacService.assignRole(userId, roleName);
        log.info("Assigned role {} to user {}", roleName, userId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/user/{userId}/revoke")
    @Operation(summary = "Revoke a role from a user")
    public ResponseEntity<Void> revokeRole(
            @PathVariable UUID userId,
            @RequestParam String roleName) {
        rbacService.revokeRole(userId, roleName);
        log.info("Revoked role {} from user {}", roleName, userId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/user/{userId}/revoke-all")
    @Operation(summary = "Revoke all roles from a user")
    public ResponseEntity<Void> revokeAllRoles(@PathVariable UUID userId) {
        rbacService.revokeAllRoles(userId);
        log.info("Revoked all roles from user {}", userId);
        return ResponseEntity.noContent().build();
    }
}
