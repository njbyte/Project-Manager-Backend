package com.taskmanager.service.template;

import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;
import org.springframework.stereotype.Component;

import java.time.Year;

/**
 * Email template for PASSWORD_RESET notifications.
 * Renders a modern, responsive HTML email with password reset link.
 */
@Component
public class PasswordResetTemplate implements EmailTemplate {

    private static final String APP_NAME = "Syncro";

    @Override
    public NotificationMessage render(NotificationEventV1.Channel channel,
                                      ResolvedRecipient recipient,
                                      TemplateContext context) {
        String userName = context.userName();
        String resetLink = context.resetLink();
        int expirationMinutes = context.expirationMinutes();
        int currentYear = Year.now().getValue();

        String subject = "🔐 Reset Your Password - " + APP_NAME;

        String htmlBody = buildHtmlEmail(userName, resetLink, expirationMinutes, currentYear);

        return new NotificationMessage(channel, subject, htmlBody, true);
    }

    private String buildHtmlEmail(String userName, String resetLink, int expirationMinutes, int year) {
        StringBuilder html = new StringBuilder();
        
        html.append("<!DOCTYPE html>\n");
        html.append("<html lang=\"en\">\n");
        html.append("<head>\n");
        html.append("  <meta charset=\"UTF-8\" />\n");
        html.append("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />\n");
        html.append("  <title>Reset Your Password</title>\n");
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
        html.append("            <td style=\"background:linear-gradient(135deg, #667eea 0%, #764ba2 100%); padding:32px;\">\n");
        html.append("              <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\">\n");
        html.append("                <tr>\n");
        html.append("                  <td align=\"center\">\n");
        html.append("                    <div style=\"width:64px; height:64px; background:rgba(255,255,255,0.2); border-radius:50%; margin-bottom:16px; line-height:64px; font-size:28px;\">\n");
        html.append("                      &#128274;\n");
        html.append("                    </div>\n");
        html.append("                    <h1 style=\"margin:0; font-size:24px; color:#ffffff; font-weight:600;\">\n");
        html.append("                      Password Reset Request\n");
        html.append("                    </h1>\n");
        html.append("                    <p style=\"margin:8px 0 0; color:rgba(255,255,255,0.8); font-size:14px;\">\n");
        html.append("                      ").append(APP_NAME).append(" &bull; Project Management Platform\n");
        html.append("                    </p>\n");
        html.append("                  </td>\n");
        html.append("                </tr>\n");
        html.append("              </table>\n");
        html.append("            </td>\n");
        html.append("          </tr>\n");
        html.append("\n");
        html.append("          <!-- Content -->\n");
        html.append("          <tr>\n");
        html.append("            <td style=\"padding:40px 32px; color:#374151; font-size:15px; line-height:1.7;\">\n");
        html.append("\n");
        html.append("              <p style=\"margin-top:0;\">\n");
        html.append("                Hello <strong>").append(escapeHtml(userName)).append("</strong>,\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <p>\n");
        html.append("                We received a request to reset your password. Click the button below to create a new password:\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <!-- CTA Button -->\n");
        html.append("              <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"margin:32px 0;\">\n");
        html.append("                <tr>\n");
        html.append("                  <td align=\"center\">\n");
        html.append("                    <a href=\"").append(escapeHtml(resetLink)).append("\" \n");
        html.append("                       style=\"display:inline-block; background:linear-gradient(135deg, #667eea 0%, #764ba2 100%); \n");
        html.append("                              color:#ffffff; text-decoration:none; padding:16px 40px; \n");
        html.append("                              border-radius:8px; font-weight:600; font-size:16px;\n");
        html.append("                              box-shadow:0 4px 14px rgba(102, 126, 234, 0.4);\">\n");
        html.append("                      Reset My Password\n");
        html.append("                    </a>\n");
        html.append("                  </td>\n");
        html.append("                </tr>\n");
        html.append("              </table>\n");
        html.append("\n");
        html.append("              <!-- Warning Box -->\n");
        html.append("              <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"\n");
        html.append("                     style=\"background:#fef3c7; border-left:4px solid #f59e0b; border-radius:6px; margin:24px 0;\">\n");
        html.append("                <tr>\n");
        html.append("                  <td style=\"padding:16px;\">\n");
        html.append("                    <p style=\"margin:0; color:#92400e; font-size:14px;\">\n");
        html.append("                      <strong>&#9888;&#65039; Important:</strong> This link will expire in <strong>").append(expirationMinutes).append(" minutes</strong>.\n");
        html.append("                    </p>\n");
        html.append("                  </td>\n");
        html.append("                </tr>\n");
        html.append("              </table>\n");
        html.append("\n");
        html.append("              <p style=\"color:#6b7280; font-size:14px;\">\n");
        html.append("                If you didn't request this password reset, you can safely ignore this email. \n");
        html.append("                Your password will remain unchanged.\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <!-- Fallback Link -->\n");
        html.append("              <div style=\"background:#f9fafb; border-radius:8px; padding:16px; margin-top:24px;\">\n");
        html.append("                <p style=\"margin:0 0 8px 0; color:#6b7280; font-size:13px;\">\n");
        html.append("                  If the button doesn't work, copy and paste this link into your browser:\n");
        html.append("                </p>\n");
        html.append("                <p style=\"margin:0; word-break:break-all; color:#667eea; font-size:13px;\">\n");
        html.append("                  ").append(escapeHtml(resetLink)).append("\n");
        html.append("                </p>\n");
        html.append("              </div>\n");
        html.append("\n");
        html.append("            </td>\n");
        html.append("          </tr>\n");
        html.append("\n");
        html.append("          <!-- Security Tips -->\n");
        html.append("          <tr>\n");
        html.append("            <td style=\"padding:0 32px 32px;\">\n");
        html.append("              <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"\n");
        html.append("                     style=\"background:#f0fdf4; border-radius:8px;\">\n");
        html.append("                <tr>\n");
        html.append("                  <td style=\"padding:20px;\">\n");
        html.append("                    <p style=\"margin:0 0 12px 0; color:#166534; font-weight:600; font-size:14px;\">\n");
        html.append("                      &#128737;&#65039; Security Tips\n");
        html.append("                    </p>\n");
        html.append("                    <ul style=\"margin:0; padding-left:20px; color:#15803d; font-size:13px;\">\n");
        html.append("                      <li style=\"margin-bottom:6px;\">Use a strong password with at least 8 characters</li>\n");
        html.append("                      <li style=\"margin-bottom:6px;\">Include uppercase, lowercase, numbers, and symbols</li>\n");
        html.append("                      <li>Never share your password with anyone</li>\n");
        html.append("                    </ul>\n");
        html.append("                  </td>\n");
        html.append("                </tr>\n");
        html.append("              </table>\n");
        html.append("            </td>\n");
        html.append("          </tr>\n");
        html.append("\n");
        html.append("          <!-- Footer -->\n");
        html.append("          <tr>\n");
        html.append("            <td style=\"background:#f9fafb; padding:24px 32px; border-top:1px solid #e5e7eb;\">\n");
        html.append("              <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\">\n");
        html.append("                <tr>\n");
        html.append("                  <td align=\"center\">\n");
        html.append("                    <p style=\"margin:0 0 8px 0; color:#9ca3af; font-size:12px;\">\n");
        html.append("                      This is an automated message from ").append(APP_NAME).append(".\n");
        html.append("                    </p>\n");
        html.append("                    <p style=\"margin:0; color:#9ca3af; font-size:12px;\">\n");
        html.append("                      &copy; ").append(year).append(" ").append(APP_NAME).append(". All rights reserved.\n");
        html.append("                    </p>\n");
        html.append("                  </td>\n");
        html.append("                </tr>\n");
        html.append("              </table>\n");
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

    private String escapeHtml(String input) {
        if (input == null) return "";
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
