package com.taskmanager.event;

import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.events.NotificationEventV1.Audience;
import com.taskmanager.events.NotificationEventV1.Audience.UserIds;
import com.taskmanager.events.NotificationEventV1.Channel;
import com.taskmanager.events.NotificationEventV1.Delivery;
import com.taskmanager.events.NotificationEventV1.Entities;
import com.taskmanager.events.NotificationEventV1.Priority;
import com.taskmanager.events.NotificationEventV1.Producer;
import com.taskmanager.events.enums.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationEventPublisher {

    private final KafkaTemplate<String, NotificationEventV1> kafkaTemplate;

    @Value("${app.kafka.topics.notifications}")
    private String notificationsTopic;

    @Value("${spring.application.name}")
    private String serviceName;

    private static final String SERVICE_VERSION = "1.0.0";
    private static final int SCHEMA_VERSION = 1;

    /**
     * Publishes a member removed event to Kafka.
     * The audience is ONLY the user that has been removed.
     *
     * @param projectId    the project from which the member was removed
     * @param removedUserId the user ID of the removed member
     * @param actorUserId   the user who performed the removal action (e.g., project owner/admin)
     * @param projectName   the name of the project (for notification content)
     */
    public void publishMemberRemovedEvent(Long projectId, Long removedUserId, Long actorUserId, String projectName) {
        String eventId = UUID.randomUUID().toString();
        String idempotencyKey = "member-removed:" + projectId + ":" + removedUserId + ":" + Instant.now().toEpochMilli();
        String correlationId = UUID.randomUUID().toString();

        // Audience: ONLY the removed user
        Audience audience = new Audience(List.of(new UserIds(List.of(removedUserId))));

        // Entities: context about what happened
        Entities entities = new Entities(
                null,           // no task involved
                projectId,      // the project
                actorUserId,    // who performed the action
                removedUserId   // the affected user
        );

        // Delivery preferences
        Delivery delivery = new Delivery(
                List.of(Channel.EMAIL, Channel.PUSH_MOBILE),
                Priority.NORMAL
        );

        // Custom attributes for notification content
        Map<String, Object> attributes = Map.of(
                "projectName", projectName,
                "action", "REMOVED"
        );

        NotificationEventV1 event = new NotificationEventV1(
                SCHEMA_VERSION,
                eventId,
                NotificationType.PROJECT_MEMBER_REMOVED,
                Instant.now(),
                new Producer(serviceName, SERVICE_VERSION),
                correlationId,
                idempotencyKey,
                audience,
                entities,
                attributes,
                delivery
        );

        CompletableFuture<SendResult<String, NotificationEventV1>> future = 
                kafkaTemplate.send(notificationsTopic, eventId, event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to send member removed event for userId={} from projectId={}: {}",
                        removedUserId, projectId, ex.getMessage());
            } else {
                log.info("Member removed event sent successfully: topic={}, partition={}, offset={}, userId={}, projectId={}",
                        result.getRecordMetadata().topic(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset(),
                        removedUserId,
                        projectId);
            }
        });
    }

    /**
     * Publishes a member added event to Kafka.
     * The audience is ONLY the user that has been added.
     *
     * @param projectId    the project to which the member was added
     * @param addedUserId  the user ID of the added member
     * @param actorUserId  the user who performed the add action (e.g., project owner/admin)
     * @param projectName  the name of the project (for notification content)
     */
    public void publishMemberAddedEvent(Long projectId, Long addedUserId, Long actorUserId, String projectName) {
        String eventId = UUID.randomUUID().toString();
        String idempotencyKey = "member-added:" + projectId + ":" + addedUserId + ":" + Instant.now().toEpochMilli();
        String correlationId = UUID.randomUUID().toString();

        // Audience: ONLY the added user
        Audience audience = new Audience(List.of(new UserIds(List.of(addedUserId))));

        // Entities: context about what happened
        Entities entities = new Entities(
                null,           // no task involved
                projectId,      // the project
                actorUserId,    // who performed the action
                addedUserId     // the affected user
        );

        // Delivery preferences
        Delivery delivery = new Delivery(
                List.of(Channel.EMAIL, Channel.PUSH_MOBILE),
                Priority.NORMAL
        );

        // Custom attributes for notification content
        Map<String, Object> attributes = Map.of(
                "projectName", projectName,
                "action", "ADDED"
        );

        NotificationEventV1 event = new NotificationEventV1(
                SCHEMA_VERSION,
                eventId,
                NotificationType.PROJECT_MEMBER_ADDED,
                Instant.now(),
                new Producer(serviceName, SERVICE_VERSION),
                correlationId,
                idempotencyKey,
                audience,
                entities,
                attributes,
                delivery
        );

        sendEvent(eventId, event, "member added", addedUserId, projectId);
    }

    /**
     * Publishes a project deleted event to Kafka.
     * The audience is ALL members of the project.
     *
     * @param projectId    the project that was deleted
     * @param projectName  the name of the project (for notification content)
     * @param memberUserIds list of all member user IDs in the project
     * @param actorUserId  the user who performed the delete action (e.g., project owner)
     */
    public void publishProjectDeletedEvent(Long projectId, String projectName, List<Long> memberUserIds, Long actorUserId) {
        if (memberUserIds == null || memberUserIds.isEmpty()) {
            log.info("No members to notify for project deletion: projectId={}", projectId);
            return;
        }

        String eventId = UUID.randomUUID().toString();
        String idempotencyKey = "project-deleted:" + projectId + ":" + Instant.now().toEpochMilli();
        String correlationId = UUID.randomUUID().toString();

        // Audience: ALL members of the project
        Audience audience = new Audience(List.of(new UserIds(memberUserIds)));

        // Entities: context about what happened
        Entities entities = new Entities(
                null,           // no task involved
                projectId,      // the project
                actorUserId,    // who performed the action
                null            // no specific target user
        );

        // Delivery preferences - HIGH priority for project deletion
        Delivery delivery = new Delivery(
                List.of(Channel.EMAIL, Channel.PUSH_MOBILE),
                Priority.HIGH
        );

        // Custom attributes for notification content
        Map<String, Object> attributes = Map.of(
                "projectName", projectName,
                "action", "DELETED",
                "memberCount", memberUserIds.size()
        );

        NotificationEventV1 event = new NotificationEventV1(
                SCHEMA_VERSION,
                eventId,
                NotificationType.PROJECT_DELETED,
                Instant.now(),
                new Producer(serviceName, SERVICE_VERSION),
                correlationId,
                idempotencyKey,
                audience,
                entities,
                attributes,
                delivery
        );

        sendEvent(eventId, event, "project deleted", null, projectId);
    }

    private void sendEvent(String eventId, NotificationEventV1 event, String eventType, Long userId, Long projectId) {
        CompletableFuture<SendResult<String, NotificationEventV1>> future =
                kafkaTemplate.send(notificationsTopic, eventId, event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to send {} event for projectId={}: {}", eventType, projectId, ex.getMessage());
            } else {
                log.info("{} event sent successfully: topic={}, partition={}, offset={}, projectId={}",
                        eventType,
                        result.getRecordMetadata().topic(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset(),
                        projectId);
            }
        });
    }
}
