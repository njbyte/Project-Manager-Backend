package com.taskmanager.service.template;

import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;

import java.util.Map;

/**
 * Contract for email templates.
 * Each notification type has its own template implementation.
 */
public interface EmailTemplate {

    /**
     * Render the email notification message.
     *
     * @param channel   the delivery channel
     * @param recipient the resolved recipient
     * @param context   template context containing all resolved attributes
     * @return rendered notification message
     */
    NotificationMessage render(NotificationEventV1.Channel channel,
                               ResolvedRecipient recipient,
                               TemplateContext context);

    /**
     * Helper method to safely extract a string from context.
     */
    default String getString(Map<String, Object> attrs, String key, String defaultValue) {
        if (attrs == null) return defaultValue;
        Object value = attrs.get(key);
        if (value == null) return defaultValue;
        String str = String.valueOf(value);
        return str.isBlank() ? defaultValue : str;
    }
}
