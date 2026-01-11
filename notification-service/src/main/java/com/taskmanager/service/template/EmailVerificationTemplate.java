package com.taskmanager.service.template;

import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;
import org.springframework.stereotype.Component;

import java.time.Year;

/**
 * Email template for EMAIL_VERIFICATION notifications.
 * Renders a modern, responsive HTML email with email verification link.
 */
@Component
public class EmailVerificationTemplate implements EmailTemplate {

    private static final String APP_NAME = "Syncro";

    @Override
    public NotificationMessage render(NotificationEventV1.Channel channel,
                                      ResolvedRecipient recipient,
                                      TemplateContext context) {
        String userName = context.userName();
        String verificationLink = context.verificationLink();
        int expirationMinutes = context.expirationMinutes();
        int currentYear = Year.now().getValue();

        String subject = "✉️ Verify Your Email - " + APP_NAME;

        String htmlBody = buildHtmlEmail(userName, verificationLink, expirationMinutes, currentYear);

        return new NotificationMessage(channel, subject, htmlBody, true);
    }

    private String buildHtmlEmail(String userName, String verificationLink, int expirationMinutes, int year) {
        StringBuilder html = new StringBuilder();
        
        html.append("<!DOCTYPE html>\n");
        html.append("<html lang=\"en\">\n");
        html.append("<head>\n");
        html.append("  <meta charset=\"UTF-8\" />\n");
        html.append("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\" />\n");
        html.append("  <title>Verify Your Email</title>\n");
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
        html.append("            <td style=\"background:linear-gradient(135deg, #10b981 0%, #059669 100%); padding:32px;\">\n");
        html.append("              <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\">\n");
        html.append("                <tr>\n");
        html.append("                  <td align=\"center\">\n");
        html.append("                    <div style=\"width:64px; height:64px; background:rgba(255,255,255,0.2); border-radius:50%; margin-bottom:16px; line-height:64px; font-size:28px;\">\n");
        html.append("                      &#9989;\n");
        html.append("                    </div>\n");
        html.append("                    <h1 style=\"margin:0; font-size:24px; color:#ffffff; font-weight:600;\">\n");
        html.append("                      Verify Your Email Address\n");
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
        html.append("                Hi <strong>").append(escapeHtml(userName)).append("</strong>,\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <p>\n");
        html.append("                Welcome to <strong>").append(APP_NAME).append("</strong>! To complete your registration\n");
        html.append("                and start using your account, please verify your email address by clicking the button below:\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <!-- CTA Button -->\n");
        html.append("              <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"margin:32px 0;\">\n");
        html.append("                <tr>\n");
        html.append("                  <td align=\"center\">\n");
        html.append("                    <a href=\"").append(escapeHtml(verificationLink)).append("\"\n");
        html.append("                       style=\"display:inline-block; background:linear-gradient(135deg, #10b981 0%, #059669 100%);\n");
        html.append("                              color:#ffffff; text-decoration:none; padding:14px 40px; border-radius:8px;\n");
        html.append("                              font-weight:600; font-size:15px; box-shadow:0 4px 14px rgba(16,185,129,0.4);\">\n");
        html.append("                      Verify Email Address\n");
        html.append("                    </a>\n");
        html.append("                  </td>\n");
        html.append("                </tr>\n");
        html.append("              </table>\n");
        html.append("\n");
        html.append("              <!-- Warning Box -->\n");
        html.append("              <table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"\n");
        html.append("                     style=\"background:#fef3c7; border-left:4px solid #f59e0b; border-radius:0 6px 6px 0; margin:24px 0;\">\n");
        html.append("                <tr>\n");
        html.append("                  <td style=\"padding:16px;\">\n");
        html.append("                    <p style=\"margin:0; color:#92400e; font-size:14px;\">\n");
        html.append("                      <strong>&#9888; Important:</strong> This verification link will expire in\n");
        html.append("                      <strong>").append(formatExpiration(expirationMinutes)).append("</strong>.\n");
        html.append("                      After that, you'll need to request a new verification email.\n");
        html.append("                    </p>\n");
        html.append("                  </td>\n");
        html.append("                </tr>\n");
        html.append("              </table>\n");
        html.append("\n");
        html.append("              <p style=\"color:#6b7280; font-size:13px;\">\n");
        html.append("                If the button doesn't work, copy and paste the following link into your browser:\n");
        html.append("              </p>\n");
        html.append("              <p style=\"word-break:break-all; color:#6366f1; font-size:13px; background:#f3f4f6;\n");
        html.append("                         padding:12px; border-radius:6px; margin:12px 0;\">\n");
        html.append("                ").append(escapeHtml(verificationLink)).append("\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("              <hr style=\"border:none; border-top:1px solid #e5e7eb; margin:24px 0;\" />\n");
        html.append("\n");
        html.append("              <p style=\"color:#9ca3af; font-size:13px; margin-bottom:0;\">\n");
        html.append("                If you didn't create an account with ").append(APP_NAME).append(",\n");
        html.append("                you can safely ignore this email.\n");
        html.append("              </p>\n");
        html.append("\n");
        html.append("            </td>\n");
        html.append("          </tr>\n");
        html.append("\n");
        html.append("          <!-- Footer -->\n");
        html.append("          <tr>\n");
        html.append("            <td style=\"background:#f9fafb; padding:24px 32px; text-align:center; border-top:1px solid #e5e7eb;\">\n");
        html.append("              <p style=\"margin:0; color:#9ca3af; font-size:12px;\">\n");
        html.append("                &copy; ").append(year).append(" ").append(APP_NAME).append(". All rights reserved.\n");
        html.append("              </p>\n");
        html.append("              <p style=\"margin:8px 0 0; font-size:12px;\">\n");
        html.append("                <a href=\"#\" style=\"color:#6b7280; text-decoration:none;\">Privacy Policy</a>\n");
        html.append("                &nbsp;&bull;&nbsp;\n");
        html.append("                <a href=\"#\" style=\"color:#6b7280; text-decoration:none;\">Terms of Service</a>\n");
        html.append("              </p>\n");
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
     * Format expiration time in a human-readable format
     */
    private String formatExpiration(int minutes) {
        if (minutes < 60) {
            return minutes + " minute" + (minutes != 1 ? "s" : "");
        }
        int hours = minutes / 60;
        if (hours < 24) {
            return hours + " hour" + (hours != 1 ? "s" : "");
        }
        int days = hours / 24;
        return days + " day" + (days != 1 ? "s" : "");
    }

    /**
     * Escape HTML special characters
     */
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
