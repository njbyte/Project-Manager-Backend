package com.taskmanager.messaging;

import com.taskmanager.events.NotificationEventV1;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class TaskEventPublisher {

    private final KafkaTemplate<String, NotificationEventV1> kafkaTemplate;

    @Value("${app.kafka.task-assigned-topic}")
    private String taskAssignedTopic;

    @Async
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void publishTaskAssigned(NotificationEventV1 event) throws Exception {
        var result = kafkaTemplate
                .send(taskAssignedTopic, event.getTaskId().toString(), event)
                .get(); // throws ExecutionException / InterruptedException
    }


}
