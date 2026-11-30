package com.mahesh.expenses.notification;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Kafka off (AWS, CI, no profile): send straight away, exactly as on Day 3. */

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "false", matchIfMissing = true)
public class DirectNotificationSender implements NotificationSender {

    private final SmtpMailer mailer;

    public DirectNotificationSender(SmtpMailer mailer) {
        this.mailer = mailer;
    }

    @Override
    public void send(NotificationMessage message) {
        try{
            mailer.send(message);
        }catch(Exception e){
            throw new NotificationException("Email to %s failed: %s".formatted(message.to(), e.getMessage()), e);
        }
    }
}
