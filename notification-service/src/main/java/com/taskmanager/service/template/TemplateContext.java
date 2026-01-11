package com.taskmanager.service.template;

import java.util.Map;

/**
 * Context object containing all resolved data for template rendering.
 * This decouples templates from the resolution logic.
 */
public record TemplateContext(
        Map<String, Object> attributes,
        String projectName,
        String actorName
) {
    public String taskName() {
        return getString("taskName", "Unnamed Task");
    }

    public String taskDescription() {
        return getString("taskDescription", "");
    }

    public String reason() {
        return getString("reason", "");
    }

    public String assignedBy() {
        return getString("assignedBy", "");
    }

    public String oldStatus() {
        return formatStatus(getString("oldStatus", ""));
    }

    public String newStatus() {
        return formatStatus(getString("newStatus", ""));
    }

    /**
     * Converts raw status enum values to user-friendly display names.
     * TODO -> Open
     * IN_PROGRESS -> In Progress
     * DONE -> Closed
     * ARCHIVED -> Archived
     */
    private String formatStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            return "";
        }
        return switch (rawStatus.toUpperCase()) {
            case "TODO" -> "Open";
            case "IN_PROGRESS" -> "In Progress";
            case "DONE" -> "Closed";
            case "ARCHIVED" -> "Archived";
            default -> rawStatus;
        };
    }

    // Password reset specific accessors
    public String userName() {
        return getString("userName", "User");
    }

    public String resetLink() {
        return getString("resetLink", "");
    }

    public String resetToken() {
        return getString("resetToken", "");
    }

    public String userEmail() {
        return getString("userEmail", "");
    }

    // Email verification specific accessors
    public String verificationLink() {
        return getString("verificationLink", "");
    }

    public String verificationToken() {
        return getString("verificationToken", "");
    }

    public int expirationMinutes() {
        Object value = attributes != null ? attributes.get("expirationMinutes") : null;
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return 30; // default
    }

    private String getString(String key, String defaultValue) {
        if (attributes == null) return defaultValue;
        Object value = attributes.get(key);
        if (value == null) return defaultValue;
        String str = String.valueOf(value);
        return str.isBlank() ? defaultValue : str;
    }
}
