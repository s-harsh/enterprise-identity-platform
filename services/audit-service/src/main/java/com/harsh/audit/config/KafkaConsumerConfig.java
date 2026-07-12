package com.harsh.audit.config;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

import java.util.function.BiFunction;

/**
 * Kafka consumer configuration with:
 * - Exponential back-off: 1 s -> 2 s -> 4 s (max 10 s), max 3 retries.
 * - Dead-letter publishing to <original-topic>.DLT on the same partition after exhausted retries.
 */
@Configuration
public class KafkaConsumerConfig {

    /**
     * Builds the {@link DefaultErrorHandler} that backs off exponentially and routes
     * poison-pill messages to a DLT after the third failed attempt.
     *
     * @param template KafkaTemplate used by the {@link DeadLetterPublishingRecoverer} to publish DLT records.
     * @return configured error handler
     */
    @Bean
    public DefaultErrorHandler errorHandler(KafkaTemplate<String, Object> template) {
        // Route failed records to "<topic>.DLT" preserving the original partition
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                template,
                (ConsumerRecord<?, ?> record, Exception ex) ->
                        new org.apache.kafka.common.TopicPartition(
                                record.topic() + ".DLT",
                                record.partition()
                        )
        );

        // Exponential back-off: 1 000 ms initial, x2 multiplier, 10 000 ms ceiling, 3 retries max
        ExponentialBackOff backOff = new ExponentialBackOff(1_000L, 2.0);
        backOff.setMaxInterval(10_000L);
        backOff.setMaxElapsedTime(ExponentialBackOff.DEFAULT_MAX_ELAPSED_TIME); // effectively unlimited — retries cap at 3

        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, backOff);
        // Stop retrying after 3 delivery attempts (initial + 2 retries)
        handler.setBackOffFunction((record, ex) -> backOff);
        handler.setMaxFailures(3);

        return handler;
    }

    /**
     * Creates the {@link ConcurrentKafkaListenerContainerFactory} used by all
     * {@code @KafkaListener} methods in this service.
     *
     * @param consumerFactory auto-configured by Spring Boot from application.yml
     * @param errorHandler    the bean defined above
     * @return configured container factory
     */
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, Object> kafkaListenerContainerFactory(
            ConsumerFactory<String, Object> consumerFactory,
            DefaultErrorHandler errorHandler) {

        ConcurrentKafkaListenerContainerFactory<String, Object> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setCommonErrorHandler(errorHandler);
        return factory;
    }
}
