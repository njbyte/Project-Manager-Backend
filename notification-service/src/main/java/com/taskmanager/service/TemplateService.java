package com.taskmanager.service;


import com.taskmanager.client.ProjectClient;
import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Keep templates separate from delivery.
 * Later: move to Thymeleaf/Freemarker and externalize templates.
 */
@Service
public class TemplateService {

    private final ProjectClient projectClient;

    public TemplateService(ProjectClient projectClient) {
        this.projectClient = projectClient;
    }

    /**
     * Render a notification message for a specific channel and recipient.
     * Actor name is passed in from the processor (resolved in single batch call).
     *
     * @param event the notification event
     * @param channel the delivery channel
     * @param recipient the resolved recipient
     * @param actorName the name of the user who performed the action (pre-resolved)
     * @return rendered notification message
     */
    public NotificationMessage render(NotificationEventV1 event,
                                      NotificationEventV1.Channel channel,
                                      ResolvedRecipient recipient,
                                      String actorName) {

        // Extract attributes safely
        Map<String, Object> attrs = event.attributes() == null ? Map.of() : event.attributes();
        
        // Common attributes
        String taskName = getString(attrs, "taskName", "Unnamed Task");
        String taskDescription = getString(attrs, "taskDescription", "");
        String reason = getString(attrs, "reason", "");
        String assignedBy = getString(attrs, "assignedBy", "");
        String oldStatus = getString(attrs, "oldStatus", "");
        String newStatus = getString(attrs, "newStatus", "");
        
        // Resolve project name: from attributes first, then via gRPC if not provided
        String projectName = getString(attrs, "projectName", null);
        if (projectName == null && event.entities() != null && event.entities().projectId() != null) {
            projectName = projectClient.getProjectName(event.entities().projectId());
        } else if (projectName == null) {
            projectName = "Unknown Project";
        }

        return switch (event.type()) {
            case PROJECT_MEMBER_REMOVED -> buildProjectMemberRemovedEmail(channel, recipient, projectName, reason);
            case PROJECT_MEMBER_ADDED -> buildProjectMemberAddedEmail(channel, recipient, projectName);
            case TASK_ASSIGNED -> buildTaskAssignedEmail(channel, recipient, taskName, taskDescription, projectName, assignedBy);
            case TASK_COMPLETED -> buildTaskCompletedEmail(channel, recipient, taskName, projectName);
            case TASK_STATUS_UPDATED -> buildTaskStatusUpdatedEmail(channel, recipient, taskName, projectName, oldStatus, newStatus, actorName);
            case TASK_UPDATED -> buildTaskUpdatedEmail(channel, recipient, taskName, taskDescription, projectName);
        };
    }

    private NotificationMessage buildTaskAssignedEmail(NotificationEventV1.Channel channel, 
                                                        ResolvedRecipient recipient,
                                                        String taskName, 
                                                        String taskDescription,
                                                        String projectName,
                                                        String assignedBy) {
        String subject = "🎯 New Task Assigned: " + taskName;
        
        StringBuilder body = new StringBuilder();
        body.append("Hey ").append(recipient.name()).append(",\n\n");
        body.append("You have been assigned a new task!\n\n");
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        body.append("📋 Task: ").append(taskName).append("\n");
        if (!taskDescription.isBlank()) {
            body.append("📝 Description: ").append(taskDescription).append("\n");
        }
        body.append("📁 Project: ").append(projectName).append("\n");
        if (!assignedBy.isBlank()) {
            body.append("👤 Assigned by: ").append(assignedBy).append("\n");
        }
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
        body.append("Please log in to view the full details and start working on this task.\n\n");
        body.append("Best regards,\n");
        body.append("The Task Manager Team");

        return new NotificationMessage(channel, subject, body.toString());
    }

    private NotificationMessage buildTaskCompletedEmail(NotificationEventV1.Channel channel,
                                                         ResolvedRecipient recipient,
                                                         String taskName,
                                                         String projectName) {
        String subject = "✅ Task Completed: " + taskName;
        
        StringBuilder body = new StringBuilder();
        body.append("Hey ").append(recipient.name()).append(",\n\n");
        body.append("Great news! A task has been completed.\n\n");
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        body.append("📋 Task: ").append(taskName).append("\n");
        body.append("📁 Project: ").append(projectName).append("\n");
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
        body.append("Best regards,\n");
        body.append("The Task Manager Team");

        return new NotificationMessage(channel, subject, body.toString());
    }

    private NotificationMessage buildProjectMemberAddedEmail(NotificationEventV1.Channel channel,
                                                              ResolvedRecipient recipient,
                                                              String projectName) {
        String subject = "🎉 You've been added to a project: " + projectName;
        
        StringBuilder body = new StringBuilder();
        body.append("Hey ").append(recipient.name()).append(",\n\n");
        body.append("Welcome to the team! You have been added to a new project.\n\n");
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        body.append("📁 Project: ").append(projectName).append("\n");
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
        body.append("Log in to view the project details and start collaborating with your team.\n\n");
        body.append("Best regards,\n");
        body.append("The Task Manager Team");

        return new NotificationMessage(channel, subject, body.toString());
    }

    private NotificationMessage buildProjectMemberRemovedEmail(NotificationEventV1.Channel channel,
                                                                ResolvedRecipient recipient,
                                                                String projectName,
                                                                String reason) {
        String subject = "📢 You've been removed from a project: " + projectName;
        
        StringBuilder body = new StringBuilder();
        body.append("Hey ").append(recipient.name()).append(",\n\n");
        body.append("You have been removed from a project.\n\n");
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        body.append("📁 Project: ").append(projectName).append("\n");
        if (!reason.isBlank()) {
            body.append("📝 Reason: ").append(reason).append("\n");
        }
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
        body.append("If you have any questions, please contact the project administrator.\n\n");
        body.append("Best regards,\n");
        body.append("The Task Manager Team");

        return new NotificationMessage(channel, subject, body.toString());
    }

    private NotificationMessage buildTaskStatusUpdatedEmail(NotificationEventV1.Channel channel,
                                                             ResolvedRecipient recipient,
                                                             String taskName,
                                                             String projectName,
                                                             String oldStatus,
                                                             String newStatus,
                                                             String actorName) {
        String subject = "🔄 Task Status Updated: " + taskName;
        
        StringBuilder body = new StringBuilder();
        body.append("Hey ").append(recipient.name()).append(",\n\n");
        body.append("A task in your project has been updated.\n\n");
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        body.append("📋 Task: ").append(taskName).append("\n");
        body.append("📁 Project: ").append(projectName).append("\n");
        if (!actorName.isBlank()) {
            body.append("👤 Updated by: ").append(actorName).append("\n");
        }
        if (!oldStatus.isBlank() && !newStatus.isBlank()) {
            body.append("📊 Status: ").append(oldStatus).append(" → ").append(newStatus).append("\n");
        } else if (!newStatus.isBlank()) {
            body.append("📊 New Status: ").append(newStatus).append("\n");
        }
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
        body.append("Log in to view the full details of this task.\n\n");
        body.append("Best regards,\n");
        body.append("The Task Manager Team");

        return new NotificationMessage(channel, subject, body.toString());
    }

    private NotificationMessage buildTaskUpdatedEmail(NotificationEventV1.Channel channel,
                                                       ResolvedRecipient recipient,
                                                       String taskName,
                                                       String taskDescription,
                                                       String projectName) {
        String subject = "✏️ Task Updated: " + taskName;
        
        StringBuilder body = new StringBuilder();
        body.append("Hey ").append(recipient.name()).append(",\n\n");
        body.append("A task you're assigned to has been updated.\n\n");
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        body.append("📋 Task: ").append(taskName).append("\n");
        if (!taskDescription.isBlank()) {
            body.append("📝 Description: ").append(taskDescription).append("\n");
        }
        body.append("📁 Project: ").append(projectName).append("\n");
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
        body.append("Log in to view the full details of the updated task.\n\n");
        body.append("Best regards,\n");
        body.append("The Task Manager Team");

        return new NotificationMessage(channel, subject, body.toString());
    }

    /**
     * Safely extract a string attribute from the map.
     */
    private String getString(Map<String, Object> attrs, String key, String defaultValue) {
        Object value = attrs.get(key);
        if (value == null) return defaultValue;
        String str = String.valueOf(value);
        return str.isBlank() ? defaultValue : str;
    }
}
