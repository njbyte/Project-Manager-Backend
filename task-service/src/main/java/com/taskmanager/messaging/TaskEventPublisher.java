package com.taskmanager.messaging;

import com.taskmanager.events.NotificationEventV1;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskEventPublisher {

    private final KafkaTemplate<String, NotificationEventV1> kafkaTemplate;

    @Value("${app.kafka.topics.notifications}")
    private String notificationsTopic;

    @Async
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void publishTaskAssigned(NotificationEventV1 event) {
        try {
            kafkaTemplate.send(notificationsTopic, event.idempotencyKey(), event)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish task assigned event: {}", event.eventId(), ex);
                        } else {
                            log.info("Successfully published task assigned event: {} to topic: {}", 
                                    event.eventId(), notificationsTopic);
                        }
                    });
        } catch (Exception ex) {
            log.error("Error publishing task assigned event: {}", event.eventId(), ex);
        }
    }

    @Async
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void publishTaskStatusUpdated(NotificationEventV1 event) {
        try {
            kafkaTemplate.send(notificationsTopic, event.idempotencyKey(), event)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish task status updated event: {}", event.eventId(), ex);
                        } else {
                            log.info("Successfully published task status updated event: {} to topic: {}", 
                                    event.eventId(), notificationsTopic);
                        }
                    });
        } catch (Exception ex) {
            log.error("Error publishing task status updated event: {}", event.eventId(), ex);
        }
    }

    @Async
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void publishTaskUpdated(NotificationEventV1 event) {
        try {
            kafkaTemplate.send(notificationsTopic, event.idempotencyKey(), event)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish task updated event: {}", event.eventId(), ex);
                        } else {
                            log.info("Successfully published task updated event: {} to topic: {}", 
                                    event.eventId(), notificationsTopic);
                        }
                    });
        } catch (Exception ex) {
            log.error("Error publishing task updated event: {}", event.eventId(), ex);
        }
    }
}
