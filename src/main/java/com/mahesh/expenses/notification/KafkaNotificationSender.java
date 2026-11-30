package com.mahesh.expenses.notification;

import com.mahesh.expenses.events.KafkaTopics;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Kafka on: hand the message to Kafka and wait until the broker confirms it is stored (acks=all).
 * "Sent" now means "safely queued": the notification consumer delivers it, retrying if the mail server is down.
 * Callers run in the background (@Async listener, scheduled job), so the short wait never blocks a request.
 */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaNotificationSender implements NotificationSender{

    private final KafkaTemplate<String, Object> kafka;

    public KafkaNotificationSender(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @Override
    public void send(NotificationMessage message) {
        try{
            //key = recipient: one person's emails stay in order on one partition
            kafka.send(KafkaTopics.NOTIFICATIONS, message.to(), message).get(10, TimeUnit.SECONDS);
        }catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NotificationException("Interrupted while queueing notification " + message.id(), e);
        } catch (ExecutionException | TimeoutException | RuntimeException e) {
            throw new NotificationException("Could not queue notification %s: %s".formatted(message.id(), e.getMessage()), e);
        }
    }
}
