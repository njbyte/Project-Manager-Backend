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
        return getString("oldStatus", "");
    }

    public String newStatus() {
        return getString("newStatus", "");
    }

    private String getString(String key, String defaultValue) {
        if (attributes == null) return defaultValue;
        Object value = attributes.get(key);
        if (value == null) return defaultValue;
        String str = String.valueOf(value);
        return str.isBlank() ? defaultValue : str;
    }
}
