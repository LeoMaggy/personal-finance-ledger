package com.mahesh.expenses.events;

import static org.assertj.core.api.Assertions.assertThat;

import com.mahesh.expenses.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = {"app.kafka.enabled=true", "app.kafka.retry-interval-ms=100", "app.kafka.retry-attempts=2"})
@EmbeddedKafka(bootstrapServersProperty = "spring.kafka.bootstrap-servers")
class TransactionEventPublisherTest {

    @Autowired ApplicationEventPublisher events;
    @Autowired TransactionTemplate tx;
    @Autowired EmbeddedKafkaBroker broker;

    @Test
    void aCommittedChangeIsPublishedKeyedByUser() {
        TransactionEvent event = sampleEvent(42L);

        tx.executeWithoutResult(status -> events.publishEvent(event));

        var records = KafkaTestSupport.readUntil(broker, KafkaTopics.TRANSACTIONS,
                r -> r.value().contains(event.eventId().toString()), Duration.ofSeconds(20));
        assertThat(records).filteredOn(r -> r.value().contains(event.eventId().toString()))
                .singleElement()
                .satisfies(r -> assertThat(r.key()).isEqualTo("42"));
    }

    @Test
    void aRolledBackChangeIsNeverPublished() {
        TransactionEvent event = sampleEvent(43L);

        tx.executeWithoutResult(status -> {
            events.publishEvent(event);
            status.setRollbackOnly();
        });

        var records = KafkaTestSupport.readUntil(broker, KafkaTopics.TRANSACTIONS,
                r -> r.value().contains(event.eventId().toString()), Duration.ofSeconds(3));
        assertThat(records).noneMatch(r -> r.value().contains(event.eventId().toString()));
    }

    private static TransactionEvent sampleEvent(Long userId) {
        return new TransactionEvent(UUID.randomUUID(), TransactionEvent.Kind.RECORDED, 1L, userId, TransactionType.EXPENSE,
                new BigDecimal("10.00"), 1L, null, 1L, LocalDate.of(2026, 11, 18), Instant.now());
    }
}