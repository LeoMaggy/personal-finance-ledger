package com.mahesh.expenses.notification;

import java.time.Instant;
import java.util.UUID;

/** One email to send. The id makes it idempotent: the consumer sends each id at most once. */
public record NotificationMessage (UUID id, String to, String subject, String body, Instant createdAt) {

    public static NotificationMessage of(String id, String subject, String body) {
        return new NotificationMessage(UUID.randomUUID(), id, subject, body, Instant.now());
    }
}