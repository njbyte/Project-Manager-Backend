package com.taskmanager.service;

import com.taskmanager.client.ProjectClient;
import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.events.enums.NotificationType;
import com.taskmanager.service.template.EmailTemplate;
import com.taskmanager.service.template.TemplateContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Orchestrates template rendering by delegating to specific template implementations.
 * Each notification type has its own template class in the template package.
 */
@Service
public class TemplateService {

    private static final Logger logger = LoggerFactory.getLogger(TemplateService.class);

    private final ProjectClient projectClient;
    private final Map<NotificationType, EmailTemplate> templates;

    public TemplateService(ProjectClient projectClient, List<EmailTemplate> templateImplementations) {
        this.projectClient = projectClient;
        this.templates = templateImplementations.stream()
                .collect(Collectors.toMap(
                        this::getNotificationType,
                        Function.identity()
                ));
        logger.info("Registered {} email templates: {}", templates.size(), templates.keySet());
    }

    /**
     * Render a notification message for a specific channel and recipient.
     *
     * @param event     the notification event
     * @param channel   the delivery channel
     * @param recipient the resolved recipient
     * @param actorName the name of the user who performed the action
     * @return rendered notification message
     */
    public NotificationMessage render(NotificationEventV1 event,
                                      NotificationEventV1.Channel channel,
                                      ResolvedRecipient recipient,
                                      String actorName) {

        EmailTemplate template = templates.get(event.type());
        if (template == null) {
            logger.error("No template found for notification type: {}", event.type());
            throw new IllegalArgumentException("No template registered for type: " + event.type());
        }

        TemplateContext context = buildContext(event, actorName);
        logger.debug("Rendering {} template for recipient: {}", event.type(), recipient.email());

        return template.render(channel, recipient, context);
    }

    /**
     * Build the template context with resolved project name and attributes.
     */
    private TemplateContext buildContext(NotificationEventV1 event, String actorName) {
        Map<String, Object> attrs = event.attributes() == null ? Map.of() : event.attributes();

        // Resolve project name: from attributes first, then via gRPC if not provided
        String projectName = getStringAttribute(attrs, "projectName");
        if (projectName == null && event.entities() != null && event.entities().projectId() != null) {
            projectName = projectClient.getProjectName(event.entities().projectId());
        }
        if (projectName == null) {
            projectName = "Unknown Project";
        }

        return new TemplateContext(attrs, projectName, actorName);
    }

    /**
     * Safely extract a string attribute from the map.
     */
    private String getStringAttribute(Map<String, Object> attrs, String key) {
        Object value = attrs.get(key);
        if (value == null) return null;
        String str = String.valueOf(value);
        return str.isBlank() ? null : str;
    }

    /**
     * Determine the NotificationType for a given template implementation.
     * Uses naming convention: class name matches enum name (e.g., TaskAssignedTemplate -> TASK_ASSIGNED)
     */
    private NotificationType getNotificationType(EmailTemplate template) {
        String className = template.getClass().getSimpleName();
        String typeName = className
                .replace("Template", "")
                .replaceAll("([a-z])([A-Z])", "$1_$2")
                .toUpperCase();
        
        try {
            return NotificationType.valueOf(typeName);
        } catch (IllegalArgumentException e) {
            logger.error("Cannot map template class {} to NotificationType. Expected enum: {}", className, typeName);
            throw new IllegalStateException("Template class naming convention violated: " + className, e);
        }
    }
}
