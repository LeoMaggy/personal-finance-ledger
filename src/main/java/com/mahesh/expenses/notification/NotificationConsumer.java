package com.mahesh.expenses.notification;

import com.mahesh.expenses.events.KafkaTopics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The notification service: reads ledger.notifications.v1 and sends the emails.
 * Idempotent: the id is recorded in the same database transaction; a redelivered message is skipped.
 * If the mail server fails, the exception rolls the record back and the error handler retries,
 * then parks the message in ledger.notifications.v1.DLT.
 */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    private final ProcessedNotifications processed;
    private final SmtpMailer mailer;

    public NotificationConsumer(ProcessedNotifications processed, SmtpMailer mailer) {
        this.processed = processed;
        this.mailer = mailer;
    }

    @KafkaListener(topics = KafkaTopics.NOTIFICATIONS, groupId = "notification-service")
    @Transactional
    public void onNotification(NotificationMessage message) {
        if(!processed.markProcessed(message.id())){
            log.info("Notification {} was already sent; skipping the duplicate", message.id());
            return;
        }
        mailer.send(message);        // MailException -> rollback -> retry, then dead-letter topic
        log.info("Notification {} sent to {}: {}", message.id(), message.to(), message.subject());
    }
}
