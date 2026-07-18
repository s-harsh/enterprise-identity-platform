package com.harsh.policy.service;

import com.harsh.policy.domain.Role;
import com.harsh.policy.domain.UserRole;
import com.harsh.policy.domain.UserRoleId;
import com.harsh.policy.repository.PermissionRepository;
import com.harsh.policy.repository.RoleRepository;
import com.harsh.policy.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RbacService {

    private static final String PERM_CACHE_PREFIX = "perms:";
    private static final Duration CACHE_TTL = Duration.ofSeconds(300);

    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final StringRedisTemplate redisTemplate;

    /**
     * Returns the full set of permission names for the given user.
     * Results are cached in Redis for 5 minutes.
     */
    @Transactional(readOnly = true)
    public Set<String> getPermissionsForUser(UUID userId) {
        String cacheKey = PERM_CACHE_PREFIX + userId;

        // Check Redis cache first
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null && !cached.isBlank()) {
            log.debug("Permission cache hit for user {}", userId);
            return new HashSet<>(Arrays.asList(cached.split(",")));
        }

        log.debug("Permission cache miss for user {}, loading from DB", userId);

        // Load roles for user
        List<UserRole> userRoles = userRoleRepository.findByUserId(userId);

        // Collect all permission names across every role
        Set<String> permissions = new HashSet<>();
        for (UserRole userRole : userRoles) {
            UUID roleId = userRole.getRole().getId();
            List<String> permNames = permissionRepository.findPermissionNamesByRoleId(roleId);
            permissions.addAll(permNames);
        }

        // Store in Redis
        if (!permissions.isEmpty()) {
            String permString = String.join(",", permissions);
            redisTemplate.opsForValue().set(cacheKey, permString, CACHE_TTL);
        }

        return permissions;
    }

    /**
     * Returns the list of role names assigned to the given user.
     */
    @Transactional(readOnly = true)
    public List<String> getRolesForUser(UUID userId) {
        return userRoleRepository.findByUserId(userId)
                .stream()
                .map(ur -> ur.getRole().getName())
                .collect(Collectors.toList());
    }

    /**
     * Checks whether the user has the permission denoted by resource + action.
     * Also grants access if the user holds a wildcard admin permission for the resource.
     */
    public boolean checkPermission(UUID userId, String resource, String action) {
        String permName = resource + ":" + action;
        Set<String> perms = getPermissionsForUser(userId);
        return perms.contains(permName) || perms.contains(resource + ":admin");
    }

    /**
     * Assigns a named role to the given user. Idempotent — duplicate assignments are ignored.
     */
    @Transactional
    public void assignRole(UUID userId, String roleName) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalArgumentException("Role not found: " + roleName));

        UserRoleId id = new UserRoleId(userId, role.getId());
        if (!userRoleRepository.existsById(id)) {
            UserRole userRole = UserRole.builder()
                    .id(id)
                    .role(role)
                    .build();
            userRoleRepository.save(userRole);
            log.info("Assigned role {} to user {}", roleName, userId);
        } else {
            log.debug("User {} already has role {}, skipping", userId, roleName);
        }

        // Invalidate cached permissions for this user
        invalidateCacheForUser(userId);
    }

    /**
     * Removes a role from the given user.
     */
    @Transactional
    public void revokeRole(UUID userId, String roleName) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalArgumentException("Role not found: " + roleName));

        UserRoleId id = new UserRoleId(userId, role.getId());
        userRoleRepository.deleteById(id);
        invalidateCacheForUser(userId);
        log.info("Revoked role {} from user {}", roleName, userId);
    }

    /**
     * Removes all role assignments for a user (e.g. on account deletion).
     */
    @Transactional
    public void revokeAllRoles(UUID userId) {
        userRoleRepository.deleteByIdUserId(userId);
        invalidateCacheForUser(userId);
        log.info("Revoked all roles from user {}", userId);
    }

    /**
     * Evicts the permission cache entry for a specific user.
     */
    public void invalidateCacheForUser(UUID userId) {
        String cacheKey = PERM_CACHE_PREFIX + userId;
        redisTemplate.delete(cacheKey);
        log.debug("Invalidated permission cache for user {}", userId);
    }

    /**
     * Evicts all permission cache entries (used on broad policy/role changes).
     */
    public void invalidateAllCache() {
        Set<String> keys = redisTemplate.keys(PERM_CACHE_PREFIX + "*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
            log.info("Invalidated {} permission cache entries", keys.size());
        }
    }
}
