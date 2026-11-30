package com.mahesh.expenses.notification;

/** A notification could not be sent (directly) or queued (through Kafka). */
public class NotificationException extends RuntimeException {
    public NotificationException(String message, Throwable cause) {
        super(message, cause);
    }
}
