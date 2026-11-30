package com.mahesh.expenses.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class TransactionEventPublisher {
    private static final Logger logger = LoggerFactory.getLogger(TransactionEventPublisher.class);
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public TransactionEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishTransactionEvent(TransactionEvent event) {
        logger.info("Publishing transaction event: {}", event);
        kafkaTemplate.send(KafkaTopics.TRANSACTIONS, event.userId().toString(), event)
                .whenComplete((result, error) -> {
                    if (error != null) {
                        logger.warn("Could not publish transaction event: {}", event, error.getMessage());
                    } else {
                        logger.info("Published {} for transaction {} to partition {}, offset {}", event.kind(),
                                event.transactionId(), result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset());
                    }
                });
    }
}
