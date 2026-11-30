package com.mahesh.expenses.notification;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** The only class that talks to the mail server (Mailpit locally, SES on AWS). */
@Component
public class SmtpMailer {
    private final JavaMailSender mailSender;
    private final String from;

    public SmtpMailer(JavaMailSender mailSender, @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    /** @throws org.springframework.mail.MailException if the mail server refuses or can't be reached */
    public void send(NotificationMessage message) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(from);
        mail.setSubject(message.subject());
        mail.setTo(message.to());
        mail.setText(message.body());
        mailSender.send(mail);
    }

}
