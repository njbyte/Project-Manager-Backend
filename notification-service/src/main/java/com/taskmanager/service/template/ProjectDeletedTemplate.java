package com.taskmanager.service.template;

import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;
import org.springframework.stereotype.Component;

/**
 * Email template for PROJECT_DELETED notifications.
 * Sent to all project members when a project is deleted.
 */
@Component
public class ProjectDeletedTemplate implements EmailTemplate {

    @Override
    public NotificationMessage render(NotificationEventV1.Channel channel,
                                      ResolvedRecipient recipient,
                                      TemplateContext context) {
        String projectName = context.projectName();
        String actorName = context.actorName() != null ? context.actorName() : "A project administrator";
        int memberCount = getMemberCount(context);

        String subject = "⚠️ Project Deleted: " + projectName;

        StringBuilder body = new StringBuilder();
        body.append("Dear ").append(recipient.name()).append(",\n\n");
        body.append("We regret to inform you that a project you were part of has been deleted.\n\n");
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        body.append("📁 Project Name: ").append(projectName).append("\n");
        body.append("👤 Deleted By: ").append(actorName).append("\n");
        if (memberCount > 0) {
            body.append("👥 Team Size: ").append(memberCount).append(" member(s)\n");
        }
        body.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");
        body.append("📋 What this means for you:\n");
        body.append("  • All tasks associated with this project have been removed\n");
        body.append("  • You no longer have access to project resources\n");
        body.append("  • Any pending work on this project should be discussed with your team lead\n\n");
        body.append("If you believe this was done in error or have any questions,\n");
        body.append("please contact your project administrator or team lead immediately.\n\n");
        body.append("Thank you for your contributions to this project.\n\n");
        body.append("Best regards,\n");
        body.append("The Task Manager Team\n\n");
        body.append("---\n");
        body.append("This is an automated notification. Please do not reply to this email.");

        return new NotificationMessage(channel, subject, body.toString());
    }

    private int getMemberCount(TemplateContext context) {
        if (context.attributes() == null) return 0;
        Object count = context.attributes().get("memberCount");
        if (count instanceof Number) {
            return ((Number) count).intValue();
        }
        return 0;
    }
}
