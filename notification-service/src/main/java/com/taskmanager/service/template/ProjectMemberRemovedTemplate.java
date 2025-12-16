package com.taskmanager.service.template;

import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;
import org.springframework.stereotype.Component;

/**
 * Email template for PROJECT_MEMBER_REMOVED notifications.
 */
@Component
public class ProjectMemberRemovedTemplate implements EmailTemplate {

    @Override
    public NotificationMessage render(NotificationEventV1.Channel channel,
                                      ResolvedRecipient recipient,
                                      TemplateContext context) {
        String projectName = context.projectName();
        String reason = context.reason();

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
}
