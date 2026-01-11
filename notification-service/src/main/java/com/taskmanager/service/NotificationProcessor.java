package com.taskmanager.service;

import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.events.enums.NotificationType;
import com.taskmanager.channel.NotificationChannel;
import com.taskmanager.domain.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Orchestrates the flow:
 * 1) resolve recipients and actor from Audience (single batch gRPC call)
 * 2) decide channels (delivery plan)
 * 3) render template per type/channel
 * 4) send using channel plugins
 */
@Service
public class NotificationProcessor {

    private static final Logger logger = LoggerFactory.getLogger(NotificationProcessor.class);

    private final AudienceResolverService audienceResolver;
    private final TemplateService templateService;
    private final Map<NotificationEventV1.Channel, NotificationChannel> channels;

    public NotificationProcessor(
            AudienceResolverService audienceResolver,
            TemplateService templateService,
            List<NotificationChannel> channelImplementations
    ) {
        this.audienceResolver = audienceResolver;
        this.templateService = templateService;
        this.channels = channelImplementations.stream()
                .collect(Collectors.toMap(NotificationChannel::channel, Function.identity()));
    }

    public void process(NotificationEventV1 event) {
        logger.info("Processing notification event: type={}, eventId={}", event.type(), event.eventId());
        
        // Handle PASSWORD_RESET differently - no gRPC call needed
        if (event.type() == NotificationType.PASSWORD_RESET) {
            processPasswordReset(event);
            return;
        }
        
        // Handle EMAIL_VERIFICATION differently - no gRPC call needed
        if (event.type() == NotificationType.EMAIL_VERIFICATION) {
            processEmailVerification(event);
            return;
        }
        
        // Single batch call to resolve all users (recipients + actor)
        ResolvedAudience resolvedAudience = audienceResolver.resolve(event);
        logger.info("Resolved {} recipients for event {}", resolvedAudience.recipients().size(), event.eventId());
        
        if (resolvedAudience.recipients().isEmpty()) {
            logger.warn("No recipients found for event {}, skipping notification", event.eventId());
            return;
        }

        DeliveryPlan plan = deliveryPlan(event);
        logger.debug("Delivery plan channels: {}", plan.channels());
        
        // Get actor name from resolved audience (no extra gRPC call needed)
        String actorName = resolvedAudience.actorName();
        if (resolvedAudience.hasActor()) {
            logger.debug("Actor for this event: {}", actorName);
        }

        for (ResolvedRecipient recipient : resolvedAudience.recipients()) {
            logger.debug("Processing recipient: userId={}, email={}", recipient.userId(), recipient.email());
            for (NotificationEventV1.Channel ch : plan.channels()) {
                NotificationMessage msg = templateService.render(event, ch, recipient, actorName);
                NotificationChannel sender = channels.get(ch);
                if (sender == null) {
                    logger.warn("No channel implementation found for: {}", ch);
                    continue;
                }
                logger.info("Sending {} notification to {} for event {}", ch, recipient.email(), event.eventId());
                sender.send(recipient, msg, event);
            }
        }
        logger.info("Finished processing event {}", event.eventId());
    }

    /**
     * Process PASSWORD_RESET notifications.
     * These are special because the user email is provided in the event attributes,
     * no need to resolve via gRPC.
     */
    private void processPasswordReset(NotificationEventV1 event) {
        logger.info("Processing PASSWORD_RESET event: {}", event.eventId());
        
        Map<String, Object> attrs = event.attributes();
        if (attrs == null) {
            logger.error("PASSWORD_RESET event missing attributes: {}", event.eventId());
            return;
        }
        
        String userEmail = getStringAttribute(attrs, "userEmail");
        String userName = getStringAttribute(attrs, "userName");
        Long targetUserId = event.entities() != null ? event.entities().targetUserId() : null;
        
        if (userEmail == null || userEmail.isBlank()) {
            logger.error("PASSWORD_RESET event missing userEmail attribute: {}", event.eventId());
            return;
        }
        
        // Create a resolved recipient from the event attributes
        ResolvedRecipient recipient = new ResolvedRecipient(
                targetUserId != null ? targetUserId : 0L,
                userName != null ? userName : "User",
                userEmail,
                "en" // default locale
        );
        
        DeliveryPlan plan = deliveryPlan(event);
        
        for (NotificationEventV1.Channel ch : plan.channels()) {
            NotificationMessage msg = templateService.render(event, ch, recipient, null);
            NotificationChannel sender = channels.get(ch);
            if (sender == null) {
                logger.warn("No channel implementation found for: {}", ch);
                continue;
            }
            logger.info("Sending PASSWORD_RESET {} notification to {} for event {}", ch, recipient.email(), event.eventId());
            sender.send(recipient, msg, event);
        }
        
        logger.info("Finished processing PASSWORD_RESET event {}", event.eventId());
    }

    /**
     * Process EMAIL_VERIFICATION notifications.
     * These are special because the user email is provided in the event attributes,
     * no need to resolve via gRPC.
     */
    private void processEmailVerification(NotificationEventV1 event) {
        logger.info("Processing EMAIL_VERIFICATION event: {}", event.eventId());
        
        Map<String, Object> attrs = event.attributes();
        if (attrs == null) {
            logger.error("EMAIL_VERIFICATION event missing attributes: {}", event.eventId());
            return;
        }
        
        String userEmail = getStringAttribute(attrs, "userEmail");
        String userName = getStringAttribute(attrs, "userName");
        Long targetUserId = event.entities() != null ? event.entities().targetUserId() : null;
        
        if (userEmail == null || userEmail.isBlank()) {
            logger.error("EMAIL_VERIFICATION event missing userEmail attribute: {}", event.eventId());
            return;
        }
        
        // Create a resolved recipient from the event attributes
        ResolvedRecipient recipient = new ResolvedRecipient(
                targetUserId != null ? targetUserId : 0L,
                userName != null ? userName : "User",
                userEmail,
                "en" // default locale
        );
        
        DeliveryPlan plan = deliveryPlan(event);
        
        for (NotificationEventV1.Channel ch : plan.channels()) {
            NotificationMessage msg = templateService.render(event, ch, recipient, null);
            NotificationChannel sender = channels.get(ch);
            if (sender == null) {
                logger.warn("No channel implementation found for: {}", ch);
                continue;
            }
            logger.info("Sending EMAIL_VERIFICATION {} notification to {} for event {}", ch, recipient.email(), event.eventId());
            sender.send(recipient, msg, event);
        }
        
        logger.info("Finished processing EMAIL_VERIFICATION event {}", event.eventId());
    }

    private DeliveryPlan deliveryPlan(NotificationEventV1 event) {
        var hint = event.delivery() != null ? event.delivery().channelsHint() : null;
        if (hint == null || hint.isEmpty()) return new DeliveryPlan(List.of(NotificationEventV1.Channel.EMAIL));
        return new DeliveryPlan(hint);
    }
    
    private String getStringAttribute(Map<String, Object> attrs, String key) {
        if (attrs == null) return null;
        Object value = attrs.get(key);
        if (value == null) return null;
        String str = String.valueOf(value);
        return str.isBlank() ? null : str;
    }
}
