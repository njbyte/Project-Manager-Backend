package com.taskmanager.messaging;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.events.enums.NotificationType;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("TaskEventPublisher Tests")
class TaskEventPublisherTest {

    @Mock
    private KafkaTemplate<String, NotificationEventV1> kafkaTemplate;

    private TaskEventPublisher taskEventPublisher;

    private static final String NOTIFICATIONS_TOPIC = "notifications-topic";

    @BeforeEach
    void setUp() {
        taskEventPublisher = new TaskEventPublisher(kafkaTemplate);
        ReflectionTestUtils.setField(taskEventPublisher, "notificationsTopic", NOTIFICATIONS_TOPIC);
    }

    private NotificationEventV1 createTestEvent(NotificationType type) {
        return new NotificationEventV1(
            1,
            UUID.randomUUID().toString(),
            type,
            Instant.now(),
            new NotificationEventV1.Producer("task-service", "1.0"),
            UUID.randomUUID().toString(),
            "test-idempotency-key-" + UUID.randomUUID(),
            new NotificationEventV1.Audience(
                List.of(new NotificationEventV1.Audience.UserIds(List.of(1L)))
            ),
            new NotificationEventV1.Entities(1L, 1L, null, 1L),
            Map.of("taskName", "Test Task"),
            new NotificationEventV1.Delivery(
                List.of(NotificationEventV1.Channel.EMAIL),
                NotificationEventV1.Priority.NORMAL
            )
        );
    }

    @Nested
    @DisplayName("publish() method tests")
    class PublishTests {

        @Test
        @DisplayName("Should send event to Kafka with correct topic and key")
        void publish_ShouldSendToKafka_WithCorrectTopicAndKey() {
            // Arrange
            NotificationEventV1 event = createTestEvent(NotificationType.TASK_ASSIGNED);
            CompletableFuture<SendResult<String, NotificationEventV1>> future = new CompletableFuture<>();
            when(kafkaTemplate.send(eq(NOTIFICATIONS_TOPIC), eq(event.idempotencyKey()), eq(event)))
                .thenReturn(future);

            // Act
            taskEventPublisher.publish(event);

            // Assert
            verify(kafkaTemplate).send(NOTIFICATIONS_TOPIC, event.idempotencyKey(), event);
        }

        @Test
        @DisplayName("Should handle TASK_ASSIGNED event type")
        void publish_ShouldHandle_TaskAssignedEvent() {
            // Arrange
            NotificationEventV1 event = createTestEvent(NotificationType.TASK_ASSIGNED);
            CompletableFuture<SendResult<String, NotificationEventV1>> future = new CompletableFuture<>();
            when(kafkaTemplate.send(any(String.class), any(String.class), any(NotificationEventV1.class)))
                .thenReturn(future);

            // Act
            taskEventPublisher.publish(event);

            // Assert
            verify(kafkaTemplate).send(NOTIFICATIONS_TOPIC, event.idempotencyKey(), event);
        }

        @Test
        @DisplayName("Should handle TASK_STATUS_UPDATED event type")
        void publish_ShouldHandle_TaskStatusUpdatedEvent() {
            // Arrange
            NotificationEventV1 event = createTestEvent(NotificationType.TASK_STATUS_UPDATED);
            CompletableFuture<SendResult<String, NotificationEventV1>> future = new CompletableFuture<>();
            when(kafkaTemplate.send(any(String.class), any(String.class), any(NotificationEventV1.class)))
                .thenReturn(future);

            // Act
            taskEventPublisher.publish(event);

            // Assert
            verify(kafkaTemplate).send(NOTIFICATIONS_TOPIC, event.idempotencyKey(), event);
        }

        @Test
        @DisplayName("Should handle TASK_UPDATED event type")
        void publish_ShouldHandle_TaskUpdatedEvent() {
            // Arrange
            NotificationEventV1 event = createTestEvent(NotificationType.TASK_UPDATED);
            CompletableFuture<SendResult<String, NotificationEventV1>> future = new CompletableFuture<>();
            when(kafkaTemplate.send(any(String.class), any(String.class), any(NotificationEventV1.class)))
                .thenReturn(future);

            // Act
            taskEventPublisher.publish(event);

            // Assert
            verify(kafkaTemplate).send(NOTIFICATIONS_TOPIC, event.idempotencyKey(), event);
        }

        @Test
        @DisplayName("Should not throw exception when Kafka send fails")
        void publish_ShouldNotThrow_WhenKafkaSendFails() {
            // Arrange
            NotificationEventV1 event = createTestEvent(NotificationType.TASK_ASSIGNED);
            when(kafkaTemplate.send(any(String.class), any(String.class), any(NotificationEventV1.class)))
                .thenThrow(new RuntimeException("Kafka error"));

            // Act & Assert - should not throw
            taskEventPublisher.publish(event);
        }
    }
}
