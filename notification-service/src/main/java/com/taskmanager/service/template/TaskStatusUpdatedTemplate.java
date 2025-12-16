package com.taskmanager.service.template;

import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;
import org.springframework.stereotype.Component;

/**
 * Email template for TASK_STATUS_UPDATED notifications.
 */
@Component
public class TaskStatusUpdatedTemplate implements EmailTemplate {

    @Override
    public NotificationMessage render(NotificationEventV1.Channel channel,
                                      ResolvedRecipient recipient,
                                      TemplateContext context) {
        String taskName = context.taskName();
        String projectName = context.projectName();
        String oldStatus = context.oldStatus();
        String newStatus = context.newStatus();
        String actorName = context.actorName();

        String subject = "🔄 Task Status Updated: " + taskName;

        StringBuilder body = new StringBuilder();
        body.append("Hey ").append(recipient.name()).append(",\n\n");
        body.append("A task in your project has been updated.\n\n");
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        body.append("📋 Task: ").append(taskName).append("\n");
        body.append("📁 Project: ").append(projectName).append("\n");
        if (actorName != null && !actorName.isBlank()) {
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
}
