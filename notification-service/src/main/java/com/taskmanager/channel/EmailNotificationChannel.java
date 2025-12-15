package com.taskmanager.channel;


import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** EMAIL channel implementation (synchronous for now; later async + retry/backoff). */
@Component
public class EmailNotificationChannel implements NotificationChannel {

    private static final Logger logger = LoggerFactory.getLogger(EmailNotificationChannel.class);

    private final JavaMailSender mailSender;

    public EmailNotificationChannel(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public NotificationEventV1.Channel channel() {
        return NotificationEventV1.Channel.EMAIL;
    }

    @Override
    public void send(ResolvedRecipient recipient, NotificationMessage message, NotificationEventV1 event) {
        if (recipient.email() == null || recipient.email().isBlank()) {
            logger.warn("Skipping email send: recipient email is null or blank for userId={}", recipient.userId());
            return;
        }

        logger.info("Preparing email to: {}, subject: {}", recipient.email(), message.subject());

        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setTo(recipient.email());
            mail.setSubject(message.subject());
            mail.setText(message.body());

            mailSender.send(mail);
            logger.info("Successfully sent email to: {}", recipient.email());
        } catch (Exception e) {
            logger.error("Failed to send email to {}: {}", recipient.email(), e.getMessage(), e);
            throw e; // Re-throw to allow retry mechanism
        }
    }
}
