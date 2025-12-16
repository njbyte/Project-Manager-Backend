package com.taskmanager.service.template;

import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;
import org.springframework.stereotype.Component;

/**
 * Email template for TASK_UPDATED notifications.
 */
@Component
public class TaskUpdatedTemplate implements EmailTemplate {

    @Override
    public NotificationMessage render(NotificationEventV1.Channel channel,
                                      ResolvedRecipient recipient,
                                      TemplateContext context) {
        String taskName = context.taskName();
        String taskDescription = context.taskDescription();
        String projectName = context.projectName();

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
}
