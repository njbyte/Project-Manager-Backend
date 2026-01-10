package com.taskmanager.service.template;

import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;
import org.springframework.stereotype.Component;

import java.time.Year;

/**
 * Email template for PROJECT_DELETED notifications.
 * Sent to all project members when a project is deleted.
 * Renders a modern, responsive HTML email.
 */
@Component
public class ProjectDeletedTemplate implements EmailTemplate {

    private static final String APP_URL = "https://syncro.app";

    @Override
    public NotificationMessage render(NotificationEventV1.Channel channel,
                                      ResolvedRecipient recipient,
                                      TemplateContext context) {
        String projectName = context.projectName();
        String actorName = context.actorName() != null && !context.actorName().isBlank() 
                ? context.actorName() : "A project administrator";
        int memberCount = getMemberCount(context);
        String recipientName = recipient.name();
        int currentYear = Year.now().getValue();

        String subject = "⚠️ Project Deleted: " + projectName;

        String htmlBody = buildHtmlEmail(recipientName, projectName, actorName, memberCount, currentYear);

        return new NotificationMessage(channel, subject, htmlBody, true);
    }

    private String buildHtmlEmail(String recipientName, String projectName, String actorName, 
                                   int memberCount, int year) {
        StringBuilder html = new StringBuilder();
        
        html.append("<!DOCTYPE html>\n");
        html.append("<html lang=\"en\">\n");
        html.append("<head>\n");
        html.append("  <meta charset=\"UTF-8\" />\n");
        html.append("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />\n");
        html.append("  <title>Project Deleted</title>\n");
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
        html.append("            <td style=\"background:#dc2626; padding:24px 32px;\">\n");
        html.append("              <h1 style=\"margin:0; font-size:20px; color:#ffffff; font-weight:600;\">\n");
        html.append("                &#9888;&#65039; Project Deleted\n");
        html.append("              </h1>\n");
        html.append("              <p style=\"margin:6px 0 0; color:#fecaca; font-size:13px;\">\n");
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
        html.append("                Dear <strong>").append(escapeHtml(recipientName)).append("</strong>,\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <p>\n");
        html.append("                We regret to inform you that a project you were part of has been deleted.\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <!-- Card -->\n");
        html.append("              <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"\n");
        html.append("                     style=\"background:#fef2f2; border-radius:10px; margin:24px 0; border-left:4px solid #dc2626;\">\n");
        html.append("                <tr>\n");
        html.append("                  <td style=\"padding:20px;\">\n");
        html.append("                    <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\">\n");
        
        // Project name
        html.append("                      <tr>\n");
        html.append("                        <td style=\"padding-bottom:12px;\">\n");
        html.append("                          <strong style=\"color:#991b1b;\">&#128193; Project Name</strong><br />\n");
        html.append("                          <span style=\"color:#7f1d1d;\">").append(escapeHtml(projectName)).append("</span>\n");
        html.append("                        </td>\n");
        html.append("                      </tr>\n");
        
        // Deleted by
        html.append("                      <tr>\n");
        html.append("                        <td style=\"padding-bottom:12px;\">\n");
        html.append("                          <strong style=\"color:#991b1b;\">&#128100; Deleted By</strong><br />\n");
        html.append("                          <span style=\"color:#7f1d1d;\">").append(escapeHtml(actorName)).append("</span>\n");
        html.append("                        </td>\n");
        html.append("                      </tr>\n");
        
        // Member count (if present)
        if (memberCount > 0) {
            html.append("                      <tr>\n");
            html.append("                        <td>\n");
            html.append("                          <strong style=\"color:#991b1b;\">&#128101; Team Size</strong><br />\n");
            html.append("                          <span style=\"color:#7f1d1d;\">").append(memberCount).append(" member(s)</span>\n");
            html.append("                        </td>\n");
            html.append("                      </tr>\n");
        }
        
        html.append("                    </table>\n");
        html.append("                  </td>\n");
        html.append("                </tr>\n");
        html.append("              </table>\n");
        html.append("\n");
        html.append("              <!-- What this means -->\n");
        html.append("              <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"\n");
        html.append("                     style=\"background:#f9fafb; border-radius:10px; margin:24px 0;\">\n");
        html.append("                <tr>\n");
        html.append("                  <td style=\"padding:20px;\">\n");
        html.append("                    <strong style=\"color:#111827;\">&#128203; What this means for you:</strong>\n");
        html.append("                    <ul style=\"color:#4b5563; margin:12px 0 0 0; padding-left:20px;\">\n");
        html.append("                      <li style=\"margin-bottom:8px;\">All tasks associated with this project have been removed</li>\n");
        html.append("                      <li style=\"margin-bottom:8px;\">You no longer have access to project resources</li>\n");
        html.append("                      <li>Any pending work on this project should be discussed with your team lead</li>\n");
        html.append("                    </ul>\n");
        html.append("                  </td>\n");
        html.append("                </tr>\n");
        html.append("              </table>\n");
        html.append("\n");
        html.append("              <p>\n");
        html.append("                If you believe this was done in error or have any questions, please contact your project administrator or team lead immediately.\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <p>\n");
        html.append("                Thank you for your contributions to this project.\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <!-- CTA Button -->\n");
        html.append("              <p style=\"margin:30px 0;\">\n");
        html.append("                <a href=\"").append(APP_URL).append("\"\n");
        html.append("                   style=\"background:#6b7280; color:#ffffff; text-decoration:none;\n");
        html.append("                          padding:12px 24px; border-radius:8px; font-weight:600;\n");
        html.append("                          display:inline-block;\">\n");
        html.append("                  Go to Syncro\n");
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
        html.append("              &copy; ").append(year).append(" Syncro. All rights reserved.<br />\n");
        html.append("              <span style=\"color:#d1d5db;\">This is an automated notification.</span>\n");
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

    private int getMemberCount(TemplateContext context) {
        if (context.attributes() == null) return 0;
        Object count = context.attributes().get("memberCount");
        if (count instanceof Number) {
            return ((Number) count).intValue();
        }
        return 0;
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
