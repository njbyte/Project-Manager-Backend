package com.taskmanager.service.template;

import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;
import org.springframework.stereotype.Component;

/**
 * Email template for TASK_COMPLETED notifications.
 */
@Component
public class TaskCompletedTemplate implements EmailTemplate {

    @Override
    public NotificationMessage render(NotificationEventV1.Channel channel,
                                      ResolvedRecipient recipient,
                                      TemplateContext context) {
        String taskName = context.taskName();
        String projectName = context.projectName();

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
}
