package com.taskmanager.channel;

import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.events.enums.NotificationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("EmailNotificationChannel Tests")
class EmailNotificationChannelTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailNotificationChannel emailChannel;

    private ResolvedRecipient recipient;
    private NotificationMessage message;
    private NotificationEventV1 event;

    @BeforeEach
    void setUp() {
        recipient = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");
        message = new NotificationMessage(
                NotificationEventV1.Channel.EMAIL,
                "Test Subject",
                "Test Body Content"
        );
        event = createEvent();
    }

    @Nested
    @DisplayName("Channel Type Tests")
    class ChannelTypeTests {

        @Test
        @DisplayName("Should return EMAIL channel type")
        void shouldReturnEmailChannelType() {
            assertEquals(NotificationEventV1.Channel.EMAIL, emailChannel.channel());
        }
    }

    @Nested
    @DisplayName("Email Sending Tests")
    class EmailSendingTests {

        @Test
        @DisplayName("Should send email with correct recipient")
        void shouldSendEmailToCorrectRecipient() {
            emailChannel.send(recipient, message, event);

            ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
            verify(mailSender).send(captor.capture());

            SimpleMailMessage sentMail = captor.getValue();
            assertNotNull(sentMail.getTo());
            assertEquals(1, sentMail.getTo().length);
            assertEquals("john@example.com", sentMail.getTo()[0]);
        }

        @Test
        @DisplayName("Should send email with correct subject")
        void shouldSendEmailWithCorrectSubject() {
            emailChannel.send(recipient, message, event);

            ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
            verify(mailSender).send(captor.capture());

            assertEquals("Test Subject", captor.getValue().getSubject());
        }

        @Test
        @DisplayName("Should send email with correct body")
        void shouldSendEmailWithCorrectBody() {
            emailChannel.send(recipient, message, event);

            ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
            verify(mailSender).send(captor.capture());

            assertEquals("Test Body Content", captor.getValue().getText());
        }

        @Test
        @DisplayName("Should send email successfully")
        void shouldSendEmailSuccessfully() {
            doNothing().when(mailSender).send(any(SimpleMailMessage.class));

            assertDoesNotThrow(() -> emailChannel.send(recipient, message, event));

            verify(mailSender).send(any(SimpleMailMessage.class));
        }
    }

    @Nested
    @DisplayName("Null/Blank Email Tests")
    class NullBlankEmailTests {

        @Test
        @DisplayName("Should skip sending when email is null")
        void shouldSkipWhenEmailIsNull() {
            ResolvedRecipient recipientWithNullEmail = new ResolvedRecipient(100L, "John Doe", null, "en");

            emailChannel.send(recipientWithNullEmail, message, event);

            verifyNoInteractions(mailSender);
        }

        @Test
        @DisplayName("Should skip sending when email is empty")
        void shouldSkipWhenEmailIsEmpty() {
            ResolvedRecipient recipientWithEmptyEmail = new ResolvedRecipient(100L, "John Doe", "", "en");

            emailChannel.send(recipientWithEmptyEmail, message, event);

            verifyNoInteractions(mailSender);
        }

        @Test
        @DisplayName("Should skip sending when email is blank")
        void shouldSkipWhenEmailIsBlank() {
            ResolvedRecipient recipientWithBlankEmail = new ResolvedRecipient(100L, "John Doe", "   ", "en");

            emailChannel.send(recipientWithBlankEmail, message, event);

            verifyNoInteractions(mailSender);
        }
    }

    @Nested
    @DisplayName("Error Handling Tests")
    class ErrorHandlingTests {

        @Test
        @DisplayName("Should rethrow exception when mail sending fails")
        void shouldRethrowExceptionOnFailure() {
            MailSendException expectedException = new MailSendException("SMTP server unavailable");
            doThrow(expectedException).when(mailSender).send(any(SimpleMailMessage.class));

            MailSendException thrown = assertThrows(MailSendException.class,
                    () -> emailChannel.send(recipient, message, event));

            assertEquals("SMTP server unavailable", thrown.getMessage());
        }

        @Test
        @DisplayName("Should propagate RuntimeException for retry mechanism")
        void shouldPropagateExceptionForRetry() {
            doThrow(new RuntimeException("Connection timeout")).when(mailSender).send(any(SimpleMailMessage.class));

            assertThrows(RuntimeException.class,
                    () -> emailChannel.send(recipient, message, event));
        }
    }

    @Nested
    @DisplayName("Multiple Recipients Tests")
    class MultipleRecipientsTests {

        @Test
        @DisplayName("Should send separate emails for each recipient")
        void shouldSendSeparateEmails() {
            ResolvedRecipient recipient1 = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");
            ResolvedRecipient recipient2 = new ResolvedRecipient(200L, "Jane Smith", "jane@example.com", "fr");

            emailChannel.send(recipient1, message, event);
            emailChannel.send(recipient2, message, event);

            ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
            verify(mailSender, times(2)).send(captor.capture());

            List<SimpleMailMessage> sentMails = captor.getAllValues();
            assertEquals("john@example.com", sentMails.get(0).getTo()[0]);
            assertEquals("jane@example.com", sentMails.get(1).getTo()[0]);
        }
    }

    @Nested
    @DisplayName("Message Content Tests")
    class MessageContentTests {

        @Test
        @DisplayName("Should handle long subject lines")
        void shouldHandleLongSubject() {
            String longSubject = "A".repeat(200);
            NotificationMessage longSubjectMessage = new NotificationMessage(
                    NotificationEventV1.Channel.EMAIL, longSubject, "Body"
            );

            emailChannel.send(recipient, longSubjectMessage, event);

            ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
            verify(mailSender).send(captor.capture());
            assertEquals(longSubject, captor.getValue().getSubject());
        }

        @Test
        @DisplayName("Should handle multiline body")
        void shouldHandleMultilineBody() {
            String multilineBody = "Line 1\nLine 2\nLine 3";
            NotificationMessage multilineMessage = new NotificationMessage(
                    NotificationEventV1.Channel.EMAIL, "Subject", multilineBody
            );

            emailChannel.send(recipient, multilineMessage, event);

            ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
            verify(mailSender).send(captor.capture());
            assertTrue(captor.getValue().getText().contains("Line 1"));
            assertTrue(captor.getValue().getText().contains("Line 2"));
            assertTrue(captor.getValue().getText().contains("Line 3"));
        }

        @Test
        @DisplayName("Should handle special characters in body")
        void shouldHandleSpecialCharacters() {
            String specialBody = "Hello! 🎉 <html> & more $$$";
            NotificationMessage specialMessage = new NotificationMessage(
                    NotificationEventV1.Channel.EMAIL, "Subject", specialBody
            );

            emailChannel.send(recipient, specialMessage, event);

            ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
            verify(mailSender).send(captor.capture());
            assertEquals(specialBody, captor.getValue().getText());
        }
    }

    private NotificationEventV1 createEvent() {
        return new NotificationEventV1(
                1,
                UUID.randomUUID().toString(),
                NotificationType.TASK_ASSIGNED,
                Instant.now(),
                new NotificationEventV1.Producer("task-service", "1.0.0"),
                null,
                UUID.randomUUID().toString(),
                new NotificationEventV1.Audience(List.of(
                        new NotificationEventV1.Audience.UserIds(List.of(100L))
                )),
                new NotificationEventV1.Entities(1L, 10L, 50L, 100L),
                Map.of("taskName", "Test Task"),
                new NotificationEventV1.Delivery(
                        List.of(NotificationEventV1.Channel.EMAIL),
                        NotificationEventV1.Priority.NORMAL
                )
        );
    }
}
