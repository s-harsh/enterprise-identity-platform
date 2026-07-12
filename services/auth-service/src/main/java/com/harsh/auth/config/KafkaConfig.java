package com.harsh.auth.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic userLoginTopic() {
        return TopicBuilder.name("user.login")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic userLogoutTopic() {
        return TopicBuilder.name("user.logout")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic userCreatedTopic() {
        return TopicBuilder.name("user.created")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic passwordChangedTopic() {
        return TopicBuilder.name("password.changed")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic notificationSendTopic() {
        return TopicBuilder.name("notification.send")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic analyticsEventTopic() {
        return TopicBuilder.name("analytics.event")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic auditCreatedTopic() {
        return TopicBuilder.name("audit.created")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic roleUpdatedTopic() {
        return TopicBuilder.name("role.updated")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic policyUpdatedTopic() {
        return TopicBuilder.name("policy.updated")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
