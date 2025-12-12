package com.taskmanager.service;



import com.taskmanager.exceptions.EmailSendException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Override
    public void sendTaskAssignedEmail(String to, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);

            mailSender.send(message);
            log.info("[EMAIL] Sent task assignment email to {}", to);
        } catch (MailException e) {
            log.error("[EMAIL] Failed to send email to {}: {}", to, e.getMessage(), e);
            throw new EmailSendException("Failed to send email to " + to, e);
        }
    }
}
