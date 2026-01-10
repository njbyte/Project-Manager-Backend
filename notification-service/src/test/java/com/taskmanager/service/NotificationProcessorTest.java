package com.taskmanager.service;

import com.taskmanager.channel.NotificationChannel;
import com.taskmanager.domain.*;
import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.events.enums.NotificationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationProcessor Tests")
class NotificationProcessorTest {

    @Mock
    private AudienceResolverService audienceResolver;

    @Mock
    private TemplateService templateService;

    @Mock
    private NotificationChannel emailChannel;

    private NotificationProcessor processor;

    private String eventId;

    @BeforeEach
    void setUp() {
        eventId = UUID.randomUUID().toString();
        
        // Configure email channel mock
        lenient().when(emailChannel.channel()).thenReturn(NotificationEventV1.Channel.EMAIL);
        
        // Create processor with channel implementations
        processor = new NotificationProcessor(
                audienceResolver,
                templateService,
                List.of(emailChannel)
        );
    }

    @Nested
    @DisplayName("Empty Recipients Tests")
    class EmptyRecipientsTests {

        @Test
        @DisplayName("Should skip notification when no recipients found")
        void shouldSkipWhenNoRecipients() {
            NotificationEventV1 event = createEvent(NotificationType.TASK_ASSIGNED);
            when(audienceResolver.resolve(event))
                    .thenReturn(new ResolvedAudience(List.of(), null));

            processor.process(event);

            verify(audienceResolver).resolve(event);
            verifyNoInteractions(templateService);
            verify(emailChannel, never()).send(any(), any(), any());
        }

        @Test
        @DisplayName("Should skip notification when recipients list is empty")
        void shouldSkipWhenEmptyRecipientsList() {
            NotificationEventV1 event = createEvent(NotificationType.TASK_UPDATED);
            ResolvedAudience emptyAudience = new ResolvedAudience(List.of(), null);
            when(audienceResolver.resolve(event)).thenReturn(emptyAudience);

            processor.process(event);

            verifyNoInteractions(templateService);
            verify(emailChannel, never()).send(any(), any(), any());
        }
    }

    @Nested
    @DisplayName("Single Recipient Processing Tests")
    class SingleRecipientTests {

        @Test
        @DisplayName("Should process notification for single recipient")
        void shouldProcessForSingleRecipient() {
            NotificationEventV1 event = createEvent(NotificationType.TASK_ASSIGNED);
            ResolvedRecipient recipient = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");
            ResolvedAudience audience = new ResolvedAudience(List.of(recipient), null);

            when(audienceResolver.resolve(event)).thenReturn(audience);
            when(templateService.render(eq(event), eq(NotificationEventV1.Channel.EMAIL), eq(recipient), any()))
                    .thenReturn(new NotificationMessage(NotificationEventV1.Channel.EMAIL, "Subject", "Body"));

            processor.process(event);

            verify(audienceResolver).resolve(event);
            verify(templateService).render(eq(event), eq(NotificationEventV1.Channel.EMAIL), eq(recipient), eq(""));
            verify(emailChannel).send(eq(recipient), any(NotificationMessage.class), eq(event));
        }

        @Test
        @DisplayName("Should pass actor name to template service")
        void shouldPassActorNameToTemplateService() {
            NotificationEventV1 event = createEvent(NotificationType.TASK_STATUS_UPDATED);
            ResolvedRecipient recipient = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");
            ResolvedRecipient actor = new ResolvedRecipient(50L, "Admin User", "admin@example.com", "en");
            ResolvedAudience audience = new ResolvedAudience(List.of(recipient), actor);

            when(audienceResolver.resolve(event)).thenReturn(audience);
            when(templateService.render(any(), any(), any(), any()))
                    .thenReturn(new NotificationMessage(NotificationEventV1.Channel.EMAIL, "Subject", "Body"));

            processor.process(event);

            verify(templateService).render(eq(event), eq(NotificationEventV1.Channel.EMAIL), eq(recipient), eq("Admin User"));
        }
    }

    @Nested
    @DisplayName("Multiple Recipients Processing Tests")
    class MultipleRecipientsTests {

        @Test
        @DisplayName("Should process notification for multiple recipients")
        void shouldProcessForMultipleRecipients() {
            NotificationEventV1 event = createEvent(NotificationType.PROJECT_MEMBER_ADDED);
            ResolvedRecipient recipient1 = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");
            ResolvedRecipient recipient2 = new ResolvedRecipient(200L, "Jane Smith", "jane@example.com", "fr");
            ResolvedAudience audience = new ResolvedAudience(List.of(recipient1, recipient2), null);

            when(audienceResolver.resolve(event)).thenReturn(audience);
            when(templateService.render(any(), any(), any(), any()))
                    .thenReturn(new NotificationMessage(NotificationEventV1.Channel.EMAIL, "Subject", "Body"));

            processor.process(event);

            verify(templateService, times(2)).render(any(), any(), any(), any());
            verify(emailChannel, times(2)).send(any(), any(), any());
        }

        @Test
        @DisplayName("Should render template for each recipient individually")
        void shouldRenderTemplateForEachRecipient() {
            NotificationEventV1 event = createEvent(NotificationType.TASK_ASSIGNED);
            ResolvedRecipient recipient1 = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");
            ResolvedRecipient recipient2 = new ResolvedRecipient(200L, "Jane Smith", "jane@example.com", "fr");
            ResolvedAudience audience = new ResolvedAudience(List.of(recipient1, recipient2), null);

            when(audienceResolver.resolve(event)).thenReturn(audience);
            when(templateService.render(any(), any(), any(), any()))
                    .thenReturn(new NotificationMessage(NotificationEventV1.Channel.EMAIL, "Subject", "Body"));

            processor.process(event);

            ArgumentCaptor<ResolvedRecipient> recipientCaptor = ArgumentCaptor.forClass(ResolvedRecipient.class);
            verify(templateService, times(2)).render(any(), any(), recipientCaptor.capture(), any());

            List<ResolvedRecipient> capturedRecipients = recipientCaptor.getAllValues();
            assertEquals(2, capturedRecipients.size());
            assertTrue(capturedRecipients.stream().anyMatch(r -> r.email().equals("john@example.com")));
            assertTrue(capturedRecipients.stream().anyMatch(r -> r.email().equals("jane@example.com")));
        }
    }

    @Nested
    @DisplayName("Delivery Channel Tests")
    class DeliveryChannelTests {

        @Test
        @DisplayName("Should use EMAIL channel by default when no hint provided")
        void shouldUseEmailByDefault() {
            NotificationEventV1 event = createEventWithDelivery(null);
            ResolvedRecipient recipient = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");
            ResolvedAudience audience = new ResolvedAudience(List.of(recipient), null);

            when(audienceResolver.resolve(event)).thenReturn(audience);
            when(templateService.render(any(), eq(NotificationEventV1.Channel.EMAIL), any(), any()))
                    .thenReturn(new NotificationMessage(NotificationEventV1.Channel.EMAIL, "Subject", "Body"));

            processor.process(event);

            verify(templateService).render(any(), eq(NotificationEventV1.Channel.EMAIL), any(), any());
            verify(emailChannel).send(any(), any(), any());
        }

        @Test
        @DisplayName("Should use EMAIL channel when delivery channels hint is empty")
        void shouldUseEmailWhenHintEmpty() {
            NotificationEventV1.Delivery delivery = new NotificationEventV1.Delivery(
                    List.of(), NotificationEventV1.Priority.NORMAL
            );
            NotificationEventV1 event = createEventWithDelivery(delivery);
            ResolvedRecipient recipient = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");
            ResolvedAudience audience = new ResolvedAudience(List.of(recipient), null);

            when(audienceResolver.resolve(event)).thenReturn(audience);
            when(templateService.render(any(), eq(NotificationEventV1.Channel.EMAIL), any(), any()))
                    .thenReturn(new NotificationMessage(NotificationEventV1.Channel.EMAIL, "Subject", "Body"));

            processor.process(event);

            verify(emailChannel).send(any(), any(), any());
        }

        @Test
        @DisplayName("Should skip channel when no implementation found")
        void shouldSkipChannelWithNoImplementation() {
            // Create event with PUSH_MOBILE channel hint (no implementation provided)
            NotificationEventV1.Delivery delivery = new NotificationEventV1.Delivery(
                    List.of(NotificationEventV1.Channel.PUSH_MOBILE),
                    NotificationEventV1.Priority.NORMAL
            );
            NotificationEventV1 event = createEventWithDelivery(delivery);
            ResolvedRecipient recipient = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");
            ResolvedAudience audience = new ResolvedAudience(List.of(recipient), null);

            when(audienceResolver.resolve(event)).thenReturn(audience);
            when(templateService.render(any(), any(), any(), any()))
                    .thenReturn(new NotificationMessage(NotificationEventV1.Channel.PUSH_MOBILE, "Subject", "Body"));

            processor.process(event);

            // Email channel should not be called since we requested PUSH_MOBILE
            verify(emailChannel, never()).send(any(), any(), any());
        }
    }

    @Nested
    @DisplayName("Actor Resolution Tests")
    class ActorResolutionTests {

        @Test
        @DisplayName("Should pass empty string when no actor")
        void shouldPassEmptyStringWhenNoActor() {
            NotificationEventV1 event = createEvent(NotificationType.TASK_ASSIGNED);
            ResolvedRecipient recipient = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");
            ResolvedAudience audience = new ResolvedAudience(List.of(recipient), null);

            when(audienceResolver.resolve(event)).thenReturn(audience);
            when(templateService.render(any(), any(), any(), any()))
                    .thenReturn(new NotificationMessage(NotificationEventV1.Channel.EMAIL, "Subject", "Body"));

            processor.process(event);

            verify(templateService).render(any(), any(), any(), eq(""));
        }

        @Test
        @DisplayName("Should pass actor name from resolved audience")
        void shouldPassActorNameFromResolvedAudience() {
            NotificationEventV1 event = createEvent(NotificationType.TASK_STATUS_UPDATED);
            ResolvedRecipient recipient = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");
            ResolvedRecipient actor = new ResolvedRecipient(50L, "Project Manager", "pm@example.com", "en");
            ResolvedAudience audience = new ResolvedAudience(List.of(recipient), actor);

            when(audienceResolver.resolve(event)).thenReturn(audience);
            when(templateService.render(any(), any(), any(), any()))
                    .thenReturn(new NotificationMessage(NotificationEventV1.Channel.EMAIL, "Subject", "Body"));

            processor.process(event);

            verify(templateService).render(any(), any(), any(), eq("Project Manager"));
        }
    }

    @Nested
    @DisplayName("PASSWORD_RESET Processing Tests")
    class PasswordResetProcessingTests {

        @Test
        @DisplayName("Should process PASSWORD_RESET without calling audienceResolver")
        void shouldProcessPasswordResetWithoutAudienceResolver() {
            NotificationEventV1 event = createPasswordResetEvent(
                    "john@example.com", "John Doe", 1L);

            when(templateService.render(any(), any(), any(), any()))
                    .thenReturn(new NotificationMessage(NotificationEventV1.Channel.EMAIL, "Subject", "Body"));

            processor.process(event);

            // Should NOT call audienceResolver for PASSWORD_RESET
            verifyNoInteractions(audienceResolver);
            verify(templateService).render(eq(event), eq(NotificationEventV1.Channel.EMAIL), any(), isNull());
            verify(emailChannel).send(any(), any(), eq(event));
        }

        @Test
        @DisplayName("Should create recipient from event attributes")
        void shouldCreateRecipientFromEventAttributes() {
            NotificationEventV1 event = createPasswordResetEvent(
                    "test@example.com", "Test User", 42L);

            ArgumentCaptor<ResolvedRecipient> recipientCaptor = ArgumentCaptor.forClass(ResolvedRecipient.class);
            when(templateService.render(any(), any(), recipientCaptor.capture(), any()))
                    .thenReturn(new NotificationMessage(NotificationEventV1.Channel.EMAIL, "Subject", "Body"));

            processor.process(event);

            ResolvedRecipient capturedRecipient = recipientCaptor.getValue();
            assertEquals("test@example.com", capturedRecipient.email());
            assertEquals("Test User", capturedRecipient.name());
            assertEquals(42L, capturedRecipient.userId());
        }

        @Test
        @DisplayName("Should skip PASSWORD_RESET when email is missing")
        void shouldSkipPasswordResetWhenEmailMissing() {
            NotificationEventV1 event = new NotificationEventV1(
                    1, eventId, NotificationType.PASSWORD_RESET, Instant.now(),
                    new NotificationEventV1.Producer("user-service", "1.0.0"),
                    null, UUID.randomUUID().toString(),
                    new NotificationEventV1.Audience(List.of()),
                    new NotificationEventV1.Entities(null, null, null, 1L),
                    Map.of("userName", "John"), // Missing userEmail
                    new NotificationEventV1.Delivery(
                            List.of(NotificationEventV1.Channel.EMAIL),
                            NotificationEventV1.Priority.HIGH
                    )
            );

            processor.process(event);

            verifyNoInteractions(templateService);
            verify(emailChannel, never()).send(any(), any(), any());
        }

        @Test
        @DisplayName("Should skip PASSWORD_RESET when attributes are null")
        void shouldSkipPasswordResetWhenAttributesNull() {
            NotificationEventV1 event = new NotificationEventV1(
                    1, eventId, NotificationType.PASSWORD_RESET, Instant.now(),
                    new NotificationEventV1.Producer("user-service", "1.0.0"),
                    null, UUID.randomUUID().toString(),
                    new NotificationEventV1.Audience(List.of()),
                    new NotificationEventV1.Entities(null, null, null, 1L),
                    null, // null attributes
                    new NotificationEventV1.Delivery(
                            List.of(NotificationEventV1.Channel.EMAIL),
                            NotificationEventV1.Priority.HIGH
                    )
            );

            processor.process(event);

            verifyNoInteractions(templateService);
            verify(emailChannel, never()).send(any(), any(), any());
        }

        @Test
        @DisplayName("Should use default userName when missing")
        void shouldUseDefaultUserNameWhenMissing() {
            NotificationEventV1 event = new NotificationEventV1(
                    1, eventId, NotificationType.PASSWORD_RESET, Instant.now(),
                    new NotificationEventV1.Producer("user-service", "1.0.0"),
                    null, UUID.randomUUID().toString(),
                    new NotificationEventV1.Audience(List.of()),
                    new NotificationEventV1.Entities(null, null, null, 1L),
                    Map.of("userEmail", "test@example.com"), // Missing userName
                    new NotificationEventV1.Delivery(
                            List.of(NotificationEventV1.Channel.EMAIL),
                            NotificationEventV1.Priority.HIGH
                    )
            );

            ArgumentCaptor<ResolvedRecipient> recipientCaptor = ArgumentCaptor.forClass(ResolvedRecipient.class);
            when(templateService.render(any(), any(), recipientCaptor.capture(), any()))
                    .thenReturn(new NotificationMessage(NotificationEventV1.Channel.EMAIL, "Subject", "Body"));

            processor.process(event);

            ResolvedRecipient capturedRecipient = recipientCaptor.getValue();
            assertEquals("User", capturedRecipient.name()); // Default value
        }

        private NotificationEventV1 createPasswordResetEvent(String email, String userName, Long userId) {
            return new NotificationEventV1(
                    1, eventId, NotificationType.PASSWORD_RESET, Instant.now(),
                    new NotificationEventV1.Producer("user-service", "1.0.0"),
                    null, UUID.randomUUID().toString(),
                    new NotificationEventV1.Audience(List.of(
                            new NotificationEventV1.Audience.UserIds(List.of(userId))
                    )),
                    new NotificationEventV1.Entities(null, null, null, userId),
                    Map.of(
                            "userEmail", email,
                            "userName", userName,
                            "resetLink", "http://localhost:3000/reset?token=abc",
                            "expirationMinutes", 30
                    ),
                    new NotificationEventV1.Delivery(
                            List.of(NotificationEventV1.Channel.EMAIL),
                            NotificationEventV1.Priority.HIGH
                    )
            );
        }
    }

    private NotificationEventV1 createEvent(NotificationType type) {
        return new NotificationEventV1(
                1, eventId, type, Instant.now(),
                new NotificationEventV1.Producer("task-service", "1.0.0"),
                null, UUID.randomUUID().toString(),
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

    private NotificationEventV1 createEventWithDelivery(NotificationEventV1.Delivery delivery) {
        return new NotificationEventV1(
                1, eventId, NotificationType.TASK_ASSIGNED, Instant.now(),
                new NotificationEventV1.Producer("task-service", "1.0.0"),
                null, UUID.randomUUID().toString(),
                new NotificationEventV1.Audience(List.of(
                        new NotificationEventV1.Audience.UserIds(List.of(100L))
                )),
                new NotificationEventV1.Entities(1L, 10L, 50L, 100L),
                Map.of("taskName", "Test Task"),
                delivery
        );
    }
}
