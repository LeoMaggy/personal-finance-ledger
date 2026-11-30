package com.mahesh.expenses.notification;

/**
 * How notifications leave the application. Exactly one implementation exists at runtime:
 * DirectNotificationSender (Kafka off) or KafkaNotificationSender (Kafka on).
 */
public interface NotificationSender {
    /** @throws NotificationException if the message could not be sent or queued */
    void send(NotificationMessage message);
}
