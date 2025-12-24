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

    private String getString(String key, String defaultValue) {
        if (attributes == null) return defaultValue;
        Object value = attributes.get(key);
        if (value == null) return defaultValue;
        String str = String.valueOf(value);
        return str.isBlank() ? defaultValue : str;
    }
}
