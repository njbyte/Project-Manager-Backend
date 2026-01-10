package com.taskmanager.listener;

import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.events.enums.NotificationType;
import com.taskmanager.service.IdempotencyService;
import com.taskmanager.service.NotificationProcessor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationEventListener Tests")
class NotificationEventListenerTest {

    @Mock
    private IdempotencyService idempotencyService;

    @Mock
    private NotificationProcessor processor;

    @Mock
    private Acknowledgment acknowledgment;

    @InjectMocks
    private NotificationEventListener listener;

    private NotificationEventV1 validEvent;
    private String idempotencyKey;
    private String eventId;

    @BeforeEach
    void setUp() {
        idempotencyKey = UUID.randomUUID().toString();
        eventId = UUID.randomUUID().toString();
        validEvent = createValidEvent();
    }

    @Nested
    @DisplayName("Validation Tests")
    class ValidationTests {

        @Test
        @DisplayName("Should acknowledge and skip when event is null")
        void shouldAckWhenEventIsNull() {
            listener.onMessage(null, acknowledgment);

            verify(acknowledgment).acknowledge();
            verifyNoInteractions(idempotencyService);
            verifyNoInteractions(processor);
        }

        @Test
        @DisplayName("Should acknowledge and skip when event type is null")
        void shouldAckWhenTypeIsNull() {
            NotificationEventV1 eventWithNullType = new NotificationEventV1(
                    1, eventId, null, Instant.now(),
                    new NotificationEventV1.Producer("task-service", "1.0.0"),
                    null, idempotencyKey,
                    new NotificationEventV1.Audience(List.of()),
                    null, Map.of(), null
            );

            listener.onMessage(eventWithNullType, acknowledgment);

            verify(acknowledgment).acknowledge();
            verifyNoInteractions(idempotencyService);
            verifyNoInteractions(processor);
        }

        @Test
        @DisplayName("Should acknowledge and skip when eventId is null")
        void shouldAckWhenEventIdIsNull() {
            NotificationEventV1 eventWithNullEventId = new NotificationEventV1(
                    1, null, NotificationType.TASK_ASSIGNED, Instant.now(),
                    new NotificationEventV1.Producer("task-service", "1.0.0"),
                    null, idempotencyKey,
                    new NotificationEventV1.Audience(List.of()),
                    null, Map.of(), null
            );

            listener.onMessage(eventWithNullEventId, acknowledgment);

            verify(acknowledgment).acknowledge();
            verifyNoInteractions(idempotencyService);
            verifyNoInteractions(processor);
        }

        @Test
        @DisplayName("Should acknowledge and skip when idempotencyKey is null")
        void shouldAckWhenIdempotencyKeyIsNull() {
            NotificationEventV1 eventWithNullKey = new NotificationEventV1(
                    1, eventId, NotificationType.TASK_ASSIGNED, Instant.now(),
                    new NotificationEventV1.Producer("task-service", "1.0.0"),
                    null, null,
                    new NotificationEventV1.Audience(List.of()),
                    null, Map.of(), null
            );

            listener.onMessage(eventWithNullKey, acknowledgment);

            verify(acknowledgment).acknowledge();
            verifyNoInteractions(idempotencyService);
            verifyNoInteractions(processor);
        }
    }

    @Nested
    @DisplayName("Idempotency Tests")
    class IdempotencyTests {

        @Test
        @DisplayName("Should acknowledge and skip when event was already processed")
        void shouldAckWhenEventAlreadyProcessed() {
            when(idempotencyService.tryStart(idempotencyKey, eventId)).thenReturn(false);

            listener.onMessage(validEvent, acknowledgment);

            verify(idempotencyService).tryStart(idempotencyKey, eventId);
            verify(acknowledgment).acknowledge();
            verifyNoInteractions(processor);
            verify(idempotencyService, never()).markSucceeded(any());
            verify(idempotencyService, never()).markFailed(any(), any());
        }

        @Test
        @DisplayName("Should start processing when idempotency check passes")
        void shouldStartProcessingWhenIdempotencyPasses() {
            when(idempotencyService.tryStart(idempotencyKey, eventId)).thenReturn(true);

            listener.onMessage(validEvent, acknowledgment);

            verify(idempotencyService).tryStart(idempotencyKey, eventId);
            verify(processor).process(validEvent);
        }
    }

    @Nested
    @DisplayName("Success Processing Tests")
    class SuccessProcessingTests {

        @Test
        @DisplayName("Should process event and mark as succeeded when processing completes")
        void shouldProcessAndMarkSucceeded() {
            when(idempotencyService.tryStart(idempotencyKey, eventId)).thenReturn(true);
            doNothing().when(processor).process(validEvent);

            listener.onMessage(validEvent, acknowledgment);

            verify(processor).process(validEvent);
            verify(idempotencyService).markSucceeded(idempotencyKey);
            verify(acknowledgment).acknowledge();
            verify(idempotencyService, never()).markFailed(any(), any());
        }

        @Test
        @DisplayName("Should acknowledge after successful processing")
        void shouldAcknowledgeAfterSuccess() {
            when(idempotencyService.tryStart(idempotencyKey, eventId)).thenReturn(true);

            listener.onMessage(validEvent, acknowledgment);

            var inOrder = inOrder(processor, idempotencyService, acknowledgment);
            inOrder.verify(processor).process(validEvent);
            inOrder.verify(idempotencyService).markSucceeded(idempotencyKey);
            inOrder.verify(acknowledgment).acknowledge();
        }
    }

    @Nested
    @DisplayName("Failure Processing Tests")
    class FailureProcessingTests {

        @Test
        @DisplayName("Should mark as failed and rethrow exception when processing fails")
        void shouldMarkFailedAndRethrow() {
            when(idempotencyService.tryStart(idempotencyKey, eventId)).thenReturn(true);
            RuntimeException expectedException = new RuntimeException("Processing failed");
            doThrow(expectedException).when(processor).process(validEvent);

            RuntimeException thrown = assertThrows(RuntimeException.class,
                    () -> listener.onMessage(validEvent, acknowledgment));

            assertEquals("Processing failed", thrown.getMessage());
            verify(idempotencyService).markFailed(idempotencyKey, "Processing failed");
            verify(idempotencyService, never()).markSucceeded(any());
            verify(acknowledgment, never()).acknowledge();
        }

        @Test
        @DisplayName("Should not acknowledge when processing fails (allow Kafka retry)")
        void shouldNotAckOnFailure() {
            when(idempotencyService.tryStart(idempotencyKey, eventId)).thenReturn(true);
            doThrow(new RuntimeException("Error")).when(processor).process(validEvent);

            assertThrows(RuntimeException.class,
                    () -> listener.onMessage(validEvent, acknowledgment));

            verify(acknowledgment, never()).acknowledge();
        }
    }

    private NotificationEventV1 createValidEvent() {
        return new NotificationEventV1(
                1, eventId, NotificationType.TASK_ASSIGNED, Instant.now(),
                new NotificationEventV1.Producer("task-service", "1.0.0"),
                null, idempotencyKey,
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
