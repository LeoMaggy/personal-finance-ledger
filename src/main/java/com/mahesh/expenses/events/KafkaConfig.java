package com.mahesh.expenses.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/** Topics (created by Spring's KafkaAdmin at startup) and what a listener does when it keeps failing. */
@Configuration
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaConfig {

    private static final int PARTITIONS = 3;
    private static final int REPLICAS = 1;      // one local broker; production clusters use 3

    @Bean
    NewTopic transactionsTopic(){
        return TopicBuilder.name(KafkaTopics.TRANSACTIONS)
                .partitions(PARTITIONS)
                .replicas(REPLICAS)
                .build();
    }

    @Bean
    NewTopic transactionsDeadLetterTopic(){
        return TopicBuilder.name(KafkaTopics.TRANSACTIONS + KafkaTopics.DLT_SUFFIX)
                .partitions(1)
                .replicas(REPLICAS)
                .build();
    }

    @Bean
    NewTopic notificationsTopic(){
        return TopicBuilder.name(KafkaTopics.NOTIFICATIONS)
                .partitions(PARTITIONS)
                .replicas(REPLICAS)
                .build();
    }

    @Bean
    NewTopic notificationsDeadLetterTopic(){
        return TopicBuilder.name(KafkaTopics.NOTIFICATIONS + KafkaTopics.DLT_SUFFIX)
                .partitions(1)
                .replicas(REPLICAS)
                .build();
    }

    /**
     * Retry a failing record a few times with a pause, then publish it to "<topic>.DLT" with headers
     * describing the error, and move on. Spring Boot plugs this bean into every @KafkaListener.
     * Deserialization errors are not retried: they could never succeed.
     */
    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> template,
                                          @Value("${app.kafka.retry-interval-ms}") long intervalMs,
                                          @Value("${app.kafka.retry-attempts}") long attempts) {
        var recoverer = new DeadLetterPublishingRecoverer(template,
                (record, error) -> new TopicPartition(record.topic() + KafkaTopics.DLT_SUFFIX, -1));
        return new DefaultErrorHandler(recoverer, new FixedBackOff(intervalMs, attempts));
    }

}
