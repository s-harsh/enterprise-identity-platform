package com.harsh.policy.listener;

import com.harsh.policy.service.RbacService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class PolicyEventListener {

    private final RbacService rbacService;

    /**
     * Listens for role or policy change events from Kafka and invalidates
     * the entire permission cache so stale entries are not served.
     */
    @KafkaListener(
            topics = {"role.updated", "policy.updated"},
            groupId = "policy-service"
    )
    public void onPolicyChange(
            @Payload Map<String, Object> event,
            @Header(name = "kafka_topic", required = false) String topic) {

        log.info("Policy/role change detected on topic [{}], invalidating permission cache. event={}",
                topic, event);

        try {
            rbacService.invalidateAllCache();
            log.info("Permission cache invalidation complete");
        } catch (Exception e) {
            log.error("Failed to invalidate permission cache after policy change event: {}", e.getMessage(), e);
        }
    }
}
