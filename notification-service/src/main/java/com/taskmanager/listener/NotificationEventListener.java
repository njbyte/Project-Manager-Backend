package com.taskmanager.listener;

import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.service.IdempotencyService;
import com.taskmanager.service.NotificationProcessor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

/**
 * Thin listener:
 * - validate minimal invariants
 * - idempotency guard
 * - delegate to processor
 */
@Component
public class NotificationEventListener {

    private final IdempotencyService idempotency;
    private final NotificationProcessor processor;

    public NotificationEventListener(IdempotencyService idempotency, NotificationProcessor processor) {
        this.idempotency = idempotency;
        this.processor = processor;
    }

//groupID: Each message is processed by only ONE consumer in the same group, messages are load-balanced across instances
//containerFactory: It defines HOW the listener runs:Ack mode/Error handling/Retry behavior/Deserialization/Concurrency/DLQ strategy
    @KafkaListener(
            topics = "${app.kafka.topics.notifications}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onMessage(NotificationEventV1 event, Acknowledgment ack) {
        // Minimal validations (reject poison messages early)
        if (event == null || event.type() == null || event.eventId() == null || event.idempotencyKey() == null) {
            // In production: send to DLQ and ack to avoid infinite retry loops (It’s where poison messages go to die safely without blocking the system.)
            ack.acknowledge(); //by default kafka retries infinitely, so we need to move the offset in case a broken message
            return;
        }

        // Inbox pattern: ensure exactly-once side effects per idempotencyKey
        if (!idempotency.tryStart(event.idempotencyKey(), event.eventId())) {
            // Already processed (or currently processing in another instance)
            ack.acknowledge();
            return;
        }

        try {
            processor.process(event);
            idempotency.markSucceeded(event.idempotencyKey());
            ack.acknowledge();
        } catch (Exception ex) {
            idempotency.markFailed(event.idempotencyKey(), ex.getMessage());
            // Let Kafka retry (do NOT ack). With retries you’ll want backoff/DLQ config.
            throw ex;
        }
    }
}
