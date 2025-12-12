package com.taskmanager.listener;

import com.taskmanager.dto.TaskAssignedEvent;
import com.taskmanager.grpc.ProjectInfosResponse;
import com.taskmanager.service.EmailService;
import com.taskmanager.client.ProjectServiceClient;
import com.taskmanager.client.UserServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskAssignedListener {

    private final EmailService emailService;
    private final UserServiceClient userServiceClient;
    private final ProjectServiceClient projectServiceClient;

    @KafkaListener(
            topics = "${app.kafka.task-assigned-topic}",
            containerFactory = "taskAssignedKafkaListenerContainerFactory",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void handleTaskAssigned(TaskAssignedEvent event) {
        log.info("Received TaskAssignedEvent: taskId={}, userId={}, projectId={}",
                event.getTaskId(), event.getUserId(), event.getProjectId());

        try {
            Long userId = event.getUserId();
            Long projectId = event.getProjectId();

            String email = userServiceClient.getUserEmail(userId);
            ProjectInfosResponse projectInfos = projectServiceClient.getProjectInfos(projectId);

            String subject = "New task in project: " + projectInfos.getName();
            String body = String.format(
                    "Hello,\n\n" +
                            "You have been assigned a new task in project: %s\n\n" +
                            "Task: %s\n" +
                            "Details: %s\n\n" +
                            "Project description: %s\n" +
                            "Status: %s\n" +
                            "Created at: %s\n\n" +
                            "Best regards,\n" +
                            "Project Manager System",
                    projectInfos.getName(),
                    event.getTaskName(),
                    event.getTaskContent(),
                    projectInfos.getDescription(),
                    event.getStatus(),
                    event.getCreatedAt()
            );

            emailService.sendTaskAssignedEmail(email, subject, body);
            log.info("[SUCCESS] Notification email sent to {} for task {}", email, event.getTaskId());

        } catch (Exception e) {
            log.error("[ERROR] Failed to process TaskAssignedEvent: taskId={}, error={}",
                    event.getTaskId(), e.getMessage(), e);
        }
    }
}
