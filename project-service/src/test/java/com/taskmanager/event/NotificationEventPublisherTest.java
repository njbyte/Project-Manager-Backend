package com.taskmanager.event;

import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.events.NotificationEventV1.Audience.UserIds;
import com.taskmanager.events.enums.NotificationType;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationEventPublisher Tests")
class NotificationEventPublisherTest {

    @Mock
    private KafkaTemplate<String, NotificationEventV1> kafkaTemplate;

    @Mock
    private SendResult<String, NotificationEventV1> sendResult;

    @Mock
    private RecordMetadata recordMetadata;

    @Captor
    private ArgumentCaptor<String> topicCaptor;

    @Captor
    private ArgumentCaptor<String> keyCaptor;

    @Captor
    private ArgumentCaptor<NotificationEventV1> eventCaptor;

    private NotificationEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new NotificationEventPublisher(kafkaTemplate);
        ReflectionTestUtils.setField(publisher, "notificationsTopic", "notifications-topic");
        ReflectionTestUtils.setField(publisher, "serviceName", "project-service");
    }

    @Nested
    @DisplayName("Member Removed Event Tests")
    class MemberRemovedEventTests {

        @Test
        @DisplayName("Should publish member removed event with correct audience")
        void shouldPublishMemberRemovedEvent() {
            // Arrange
            Long projectId = 1L;
            Long removedUserId = 100L;
            Long actorUserId = 50L;
            String projectName = "Test Project";

            when(kafkaTemplate.send(anyString(), anyString(), any(NotificationEventV1.class)))
                    .thenReturn(CompletableFuture.completedFuture(sendResult));
            when(sendResult.getRecordMetadata()).thenReturn(recordMetadata);
            when(recordMetadata.topic()).thenReturn("notifications-topic");
            when(recordMetadata.partition()).thenReturn(0);
            when(recordMetadata.offset()).thenReturn(1L);

            // Act
            publisher.publishMemberRemovedEvent(projectId, removedUserId, actorUserId, projectName);

            // Assert
            verify(kafkaTemplate).send(topicCaptor.capture(), keyCaptor.capture(), eventCaptor.capture());

            assertEquals("notifications-topic", topicCaptor.getValue());
            
            NotificationEventV1 event = eventCaptor.getValue();
            assertNotNull(event);
            assertEquals(NotificationType.PROJECT_MEMBER_REMOVED, event.type());
            assertEquals(projectId, event.entities().projectId());
            assertEquals(actorUserId, event.entities().actorUserId());
            assertEquals(removedUserId, event.entities().targetUserId());
            
            // Verify audience is ONLY the removed user
            assertNotNull(event.audience());
            assertEquals(1, event.audience().selectors().size());
            assertTrue(event.audience().selectors().get(0) instanceof UserIds);
            UserIds userIds = (UserIds) event.audience().selectors().get(0);
            assertEquals(1, userIds.userIds().size());
            assertEquals(removedUserId, userIds.userIds().get(0));
            
            // Verify attributes
            assertEquals(projectName, event.attributes().get("projectName"));
            assertEquals("REMOVED", event.attributes().get("action"));
        }

        @Test
        @DisplayName("Should set correct producer info")
        void shouldSetCorrectProducerInfo() {
            // Arrange
            when(kafkaTemplate.send(anyString(), anyString(), any(NotificationEventV1.class)))
                    .thenReturn(CompletableFuture.completedFuture(sendResult));
            when(sendResult.getRecordMetadata()).thenReturn(recordMetadata);
            when(recordMetadata.topic()).thenReturn("notifications-topic");
            when(recordMetadata.partition()).thenReturn(0);
            when(recordMetadata.offset()).thenReturn(1L);

            // Act
            publisher.publishMemberRemovedEvent(1L, 100L, 50L, "Project");

            // Assert
            verify(kafkaTemplate).send(anyString(), anyString(), eventCaptor.capture());
            NotificationEventV1 event = eventCaptor.getValue();
            
            assertEquals("project-service", event.producer().service());
            assertEquals("1.0.0", event.producer().version());
        }
    }

    @Nested
    @DisplayName("Member Added Event Tests")
    class MemberAddedEventTests {

        @Test
        @DisplayName("Should publish member added event with correct audience")
        void shouldPublishMemberAddedEvent() {
            // Arrange
            Long projectId = 1L;
            Long addedUserId = 100L;
            Long actorUserId = 50L;
            String projectName = "New Project";

            when(kafkaTemplate.send(anyString(), anyString(), any(NotificationEventV1.class)))
                    .thenReturn(CompletableFuture.completedFuture(sendResult));
            when(sendResult.getRecordMetadata()).thenReturn(recordMetadata);
            when(recordMetadata.topic()).thenReturn("notifications-topic");
            when(recordMetadata.partition()).thenReturn(0);
            when(recordMetadata.offset()).thenReturn(1L);

            // Act
            publisher.publishMemberAddedEvent(projectId, addedUserId, actorUserId, projectName);

            // Assert
            verify(kafkaTemplate).send(topicCaptor.capture(), keyCaptor.capture(), eventCaptor.capture());

            assertEquals("notifications-topic", topicCaptor.getValue());
            
            NotificationEventV1 event = eventCaptor.getValue();
            assertNotNull(event);
            assertEquals(NotificationType.PROJECT_MEMBER_ADDED, event.type());
            assertEquals(projectId, event.entities().projectId());
            assertEquals(actorUserId, event.entities().actorUserId());
            assertEquals(addedUserId, event.entities().targetUserId());
            
            // Verify audience is ONLY the added user
            assertNotNull(event.audience());
            assertEquals(1, event.audience().selectors().size());
            assertTrue(event.audience().selectors().get(0) instanceof UserIds);
            UserIds userIds = (UserIds) event.audience().selectors().get(0);
            assertEquals(1, userIds.userIds().size());
            assertEquals(addedUserId, userIds.userIds().get(0));
            
            // Verify attributes
            assertEquals(projectName, event.attributes().get("projectName"));
            assertEquals("ADDED", event.attributes().get("action"));
        }
    }

    @Nested
    @DisplayName("Project Deleted Event Tests")
    class ProjectDeletedEventTests {

        @Test
        @DisplayName("Should publish project deleted event with all members as audience")
        void shouldPublishProjectDeletedEventWithAllMembers() {
            // Arrange
            Long projectId = 1L;
            String projectName = "Deleted Project";
            List<Long> memberUserIds = List.of(100L, 200L, 300L);
            Long actorUserId = 50L;

            when(kafkaTemplate.send(anyString(), anyString(), any(NotificationEventV1.class)))
                    .thenReturn(CompletableFuture.completedFuture(sendResult));
            when(sendResult.getRecordMetadata()).thenReturn(recordMetadata);
            when(recordMetadata.topic()).thenReturn("notifications-topic");
            when(recordMetadata.partition()).thenReturn(0);
            when(recordMetadata.offset()).thenReturn(1L);

            // Act
            publisher.publishProjectDeletedEvent(projectId, projectName, memberUserIds, actorUserId);

            // Assert
            verify(kafkaTemplate).send(topicCaptor.capture(), keyCaptor.capture(), eventCaptor.capture());

            assertEquals("notifications-topic", topicCaptor.getValue());
            
            NotificationEventV1 event = eventCaptor.getValue();
            assertNotNull(event);
            assertEquals(NotificationType.PROJECT_DELETED, event.type());
            assertEquals(projectId, event.entities().projectId());
            assertEquals(actorUserId, event.entities().actorUserId());
            assertNull(event.entities().targetUserId()); // No specific target for project deletion
            
            // Verify audience includes ALL members
            assertNotNull(event.audience());
            assertEquals(1, event.audience().selectors().size());
            assertTrue(event.audience().selectors().get(0) instanceof UserIds);
            UserIds userIds = (UserIds) event.audience().selectors().get(0);
            assertEquals(3, userIds.userIds().size());
            assertTrue(userIds.userIds().containsAll(memberUserIds));
            
            // Verify attributes
            assertEquals(projectName, event.attributes().get("projectName"));
            assertEquals("DELETED", event.attributes().get("action"));
            assertEquals(3, event.attributes().get("memberCount"));
            
            // Verify HIGH priority for project deletion
            assertEquals(NotificationEventV1.Priority.HIGH, event.delivery().priority());
        }

        @Test
        @DisplayName("Should not publish event when member list is empty")
        void shouldNotPublishWhenMemberListEmpty() {
            // Arrange
            Long projectId = 1L;
            String projectName = "Empty Project";
            List<Long> memberUserIds = List.of();
            Long actorUserId = 50L;

            // Act
            publisher.publishProjectDeletedEvent(projectId, projectName, memberUserIds, actorUserId);

            // Assert
            verify(kafkaTemplate, never()).send(anyString(), anyString(), any(NotificationEventV1.class));
        }

        @Test
        @DisplayName("Should not publish event when member list is null")
        void shouldNotPublishWhenMemberListNull() {
            // Arrange
            Long projectId = 1L;
            String projectName = "Null Members Project";
            Long actorUserId = 50L;

            // Act
            publisher.publishProjectDeletedEvent(projectId, projectName, null, actorUserId);

            // Assert
            verify(kafkaTemplate, never()).send(anyString(), anyString(), any(NotificationEventV1.class));
        }
    }

    @Nested
    @DisplayName("Event Metadata Tests")
    class EventMetadataTests {

        @Test
        @DisplayName("Should generate unique event IDs")
        void shouldGenerateUniqueEventIds() {
            // Arrange
            when(kafkaTemplate.send(anyString(), anyString(), any(NotificationEventV1.class)))
                    .thenReturn(CompletableFuture.completedFuture(sendResult));
            when(sendResult.getRecordMetadata()).thenReturn(recordMetadata);
            when(recordMetadata.topic()).thenReturn("notifications-topic");
            when(recordMetadata.partition()).thenReturn(0);
            when(recordMetadata.offset()).thenReturn(1L);

            // Act
            publisher.publishMemberAddedEvent(1L, 100L, 50L, "Project1");
            publisher.publishMemberAddedEvent(1L, 100L, 50L, "Project2");

            // Assert
            verify(kafkaTemplate, times(2)).send(anyString(), keyCaptor.capture(), eventCaptor.capture());
            
            List<String> keys = keyCaptor.getAllValues();
            assertNotEquals(keys.get(0), keys.get(1), "Event IDs should be unique");
        }

        @Test
        @DisplayName("Should generate unique idempotency keys")
        void shouldGenerateUniqueIdempotencyKeys() {
            // Arrange
            when(kafkaTemplate.send(anyString(), anyString(), any(NotificationEventV1.class)))
                    .thenReturn(CompletableFuture.completedFuture(sendResult));
            when(sendResult.getRecordMetadata()).thenReturn(recordMetadata);
            when(recordMetadata.topic()).thenReturn("notifications-topic");
            when(recordMetadata.partition()).thenReturn(0);
            when(recordMetadata.offset()).thenReturn(1L);

            // Act
            publisher.publishMemberRemovedEvent(1L, 100L, 50L, "Project");
            publisher.publishMemberRemovedEvent(1L, 100L, 50L, "Project");

            // Assert
            verify(kafkaTemplate, times(2)).send(anyString(), anyString(), eventCaptor.capture());
            
            List<NotificationEventV1> events = eventCaptor.getAllValues();
            assertNotEquals(events.get(0).idempotencyKey(), events.get(1).idempotencyKey(), 
                    "Idempotency keys should be unique");
        }

        @Test
        @DisplayName("Should set schema version to 1")
        void shouldSetSchemaVersion() {
            // Arrange
            when(kafkaTemplate.send(anyString(), anyString(), any(NotificationEventV1.class)))
                    .thenReturn(CompletableFuture.completedFuture(sendResult));
            when(sendResult.getRecordMetadata()).thenReturn(recordMetadata);
            when(recordMetadata.topic()).thenReturn("notifications-topic");
            when(recordMetadata.partition()).thenReturn(0);
            when(recordMetadata.offset()).thenReturn(1L);

            // Act
            publisher.publishMemberAddedEvent(1L, 100L, 50L, "Project");

            // Assert
            verify(kafkaTemplate).send(anyString(), anyString(), eventCaptor.capture());
            assertEquals(1, eventCaptor.getValue().schemaVersion());
        }
    }
}
