package com.taskmanager.service.template;

import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;
import org.springframework.stereotype.Component;

/**
 * Email template for TASK_ASSIGNED notifications.
 */
@Component
public class TaskAssignedTemplate implements EmailTemplate {

    @Override
    public NotificationMessage render(NotificationEventV1.Channel channel,
                                      ResolvedRecipient recipient,
                                      TemplateContext context) {
        String taskName = context.taskName();
        String taskDescription = context.taskDescription();
        String projectName = context.projectName();
        String assignedBy = context.assignedBy();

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
}
