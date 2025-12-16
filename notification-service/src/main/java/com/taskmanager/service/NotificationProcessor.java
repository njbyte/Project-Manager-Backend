package com.taskmanager.service;

import com.taskmanager.events.NotificationEventV1;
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

    private DeliveryPlan deliveryPlan(NotificationEventV1 event) {
        var hint = event.delivery() != null ? event.delivery().channelsHint() : null;
        if (hint == null || hint.isEmpty()) return new DeliveryPlan(List.of(NotificationEventV1.Channel.EMAIL));
        return new DeliveryPlan(hint);
    }
}
