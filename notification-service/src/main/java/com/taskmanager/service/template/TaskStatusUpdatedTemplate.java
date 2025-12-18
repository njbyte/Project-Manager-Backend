package com.taskmanager.service.template;

import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;
import org.springframework.stereotype.Component;

import java.time.Year;

/**
 * Email template for TASK_STATUS_UPDATED notifications.
 * Renders a modern, responsive HTML email.
 */
@Component
public class TaskStatusUpdatedTemplate implements EmailTemplate {

    private static final String APP_URL = "https://syncro.app";

    @Override
    public NotificationMessage render(NotificationEventV1.Channel channel,
                                      ResolvedRecipient recipient,
                                      TemplateContext context) {
        String taskName = context.taskName();
        String projectName = context.projectName();
        String oldStatus = context.oldStatus();
        String newStatus = context.newStatus();
        String actorName = context.actorName();
        String recipientName = recipient.name();
        int currentYear = Year.now().getValue();

        String subject = "🔄 Task Status Updated: " + taskName;

        String htmlBody = buildHtmlEmail(recipientName, taskName, projectName, oldStatus, newStatus, actorName, currentYear);

        return new NotificationMessage(channel, subject, htmlBody, true);
    }

    private String buildHtmlEmail(String recipientName, String taskName, String projectName,
                                   String oldStatus, String newStatus, String actorName, int year) {
        StringBuilder html = new StringBuilder();
        
        html.append("<!DOCTYPE html>\n");
        html.append("<html lang=\"en\">\n");
        html.append("<head>\n");
        html.append("  <meta charset=\"UTF-8\" />\n");
        html.append("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />\n");
        html.append("  <title>Task Status Updated</title>\n");
        html.append("</head>\n");
        html.append("<body style=\"margin:0; padding:0; background-color:#f4f6fb; font-family:Arial, Helvetica, sans-serif;\">\n");
        html.append("\n");
        html.append("  <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"background-color:#f4f6fb; padding:40px 0;\">\n");
        html.append("    <tr>\n");
        html.append("      <td align=\"center\">\n");
        html.append("\n");
        html.append("        <!-- Container -->\n");
        html.append("        <table width=\"600\" cellpadding=\"0\" cellspacing=\"0\"\n");
        html.append("               style=\"background:#ffffff; border-radius:12px; overflow:hidden; box-shadow:0 10px 30px rgba(0,0,0,0.08);\">\n");
        html.append("\n");
        html.append("          <!-- Header -->\n");
        html.append("          <tr>\n");
        html.append("            <td style=\"background:#0891b2; padding:24px 32px;\">\n");
        html.append("              <h1 style=\"margin:0; font-size:20px; color:#ffffff; font-weight:600;\">\n");
        html.append("                &#128260; Task Status Updated\n");
        html.append("              </h1>\n");
        html.append("              <p style=\"margin:6px 0 0; color:#a5f3fc; font-size:13px;\">\n");
        html.append("                Syncro &bull; Project Management Platform\n");
        html.append("              </p>\n");
        html.append("            </td>\n");
        html.append("          </tr>\n");
        html.append("\n");
        html.append("          <!-- Content -->\n");
        html.append("          <tr>\n");
        html.append("            <td style=\"padding:32px; color:#374151; font-size:15px; line-height:1.6;\">\n");
        html.append("\n");
        html.append("              <p style=\"margin-top:0;\">\n");
        html.append("                Hey <strong>").append(escapeHtml(recipientName)).append("</strong>,\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <p>\n");
        html.append("                A task in your project has had its status updated. Here are the details:\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <!-- Card -->\n");
        html.append("              <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"\n");
        html.append("                     style=\"background:#f9fafb; border-radius:10px; margin:24px 0;\">\n");
        html.append("                <tr>\n");
        html.append("                  <td style=\"padding:20px;\">\n");
        html.append("                    <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\">\n");
        
        // Task name
        html.append("                      <tr>\n");
        html.append("                        <td style=\"padding-bottom:12px;\">\n");
        html.append("                          <strong style=\"color:#111827;\">&#128203; Task</strong><br />\n");
        html.append("                          <span style=\"color:#4b5563;\">").append(escapeHtml(taskName)).append("</span>\n");
        html.append("                        </td>\n");
        html.append("                      </tr>\n");
        
        // Project name
        html.append("                      <tr>\n");
        html.append("                        <td style=\"padding-bottom:12px;\">\n");
        html.append("                          <strong style=\"color:#111827;\">&#128193; Project</strong><br />\n");
        html.append("                          <span style=\"color:#4b5563;\">").append(escapeHtml(projectName)).append("</span>\n");
        html.append("                        </td>\n");
        html.append("                      </tr>\n");
        
        // Status change
        if (oldStatus != null && !oldStatus.isBlank() && newStatus != null && !newStatus.isBlank()) {
            html.append("                      <tr>\n");
            html.append("                        <td style=\"padding-bottom:12px;\">\n");
            html.append("                          <strong style=\"color:#111827;\">&#128202; Status Change</strong><br />\n");
            html.append("                          <span style=\"color:#6b7280; text-decoration:line-through;\">").append(escapeHtml(oldStatus)).append("</span>\n");
            html.append("                          <span style=\"color:#4b5563;\"> &rarr; </span>\n");
            html.append("                          <span style=\"color:#059669; font-weight:600;\">").append(escapeHtml(newStatus)).append("</span>\n");
            html.append("                        </td>\n");
            html.append("                      </tr>\n");
        } else if (newStatus != null && !newStatus.isBlank()) {
            html.append("                      <tr>\n");
            html.append("                        <td style=\"padding-bottom:12px;\">\n");
            html.append("                          <strong style=\"color:#111827;\">&#128202; New Status</strong><br />\n");
            html.append("                          <span style=\"color:#059669; font-weight:600;\">").append(escapeHtml(newStatus)).append("</span>\n");
            html.append("                        </td>\n");
            html.append("                      </tr>\n");
        }
        
        // Updated by (if present)
        if (actorName != null && !actorName.isBlank()) {
            html.append("                      <tr>\n");
            html.append("                        <td>\n");
            html.append("                          <strong style=\"color:#111827;\">&#128100; Updated by</strong><br />\n");
            html.append("                          <span style=\"color:#4b5563;\">").append(escapeHtml(actorName)).append("</span>\n");
            html.append("                        </td>\n");
            html.append("                      </tr>\n");
        }
        
        html.append("                    </table>\n");
        html.append("                  </td>\n");
        html.append("                </tr>\n");
        html.append("              </table>\n");
        html.append("\n");
        html.append("              <p>\n");
        html.append("                Log in to Syncro to view the full details of this task.\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <!-- CTA Button -->\n");
        html.append("              <p style=\"margin:30px 0;\">\n");
        html.append("                <a href=\"").append(APP_URL).append("\"\n");
        html.append("                   style=\"background:#0891b2; color:#ffffff; text-decoration:none;\n");
        html.append("                          padding:12px 24px; border-radius:8px; font-weight:600;\n");
        html.append("                          display:inline-block;\">\n");
        html.append("                  View Task\n");
        html.append("                </a>\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <p style=\"margin-bottom:0;\">\n");
        html.append("                Best regards,<br />\n");
        html.append("                <strong>The Syncro Team</strong>\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("            </td>\n");
        html.append("          </tr>\n");
        html.append("\n");
        html.append("          <!-- Footer -->\n");
        html.append("          <tr>\n");
        html.append("            <td style=\"background:#f9fafb; padding:16px 32px; font-size:12px; color:#9ca3af; text-align:center;\">\n");
        html.append("              &copy; ").append(year).append(" Syncro. All rights reserved.\n");
        html.append("            </td>\n");
        html.append("          </tr>\n");
        html.append("\n");
        html.append("        </table>\n");
        html.append("\n");
        html.append("      </td>\n");
        html.append("    </tr>\n");
        html.append("  </table>\n");
        html.append("\n");
        html.append("</body>\n");
        html.append("</html>");
        
        return html.toString();
    }

    /**
     * Escapes HTML special characters to prevent XSS.
     */
    private String escapeHtml(String text) {
        if (text == null) return "";
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
