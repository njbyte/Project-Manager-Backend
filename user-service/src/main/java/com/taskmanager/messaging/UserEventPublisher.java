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
public class UserEventPublisher {

    private final KafkaTemplate<String, NotificationEventV1> kafkaTemplate;

    @Value("${app.kafka.topics.notifications}")
    private String notificationsTopic;

    /**
     * Publish a notification event to Kafka.
     * The event type is determined by the event itself (event.type()).
     */
    @Async
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void publish(NotificationEventV1 event) {
        try {
            kafkaTemplate.send(notificationsTopic, event.idempotencyKey(), event)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish {} event: {}", event.type(), event.eventId(), ex);
                        } else {
                            log.info("Successfully published {} event: {} to topic: {}", 
                                    event.type(), event.eventId(), notificationsTopic);
                        }
                    });
        } catch (Exception ex) {
            log.error("Error publishing {} event: {}", event.type(), event.eventId(), ex);
        }
    }
}
