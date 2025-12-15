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
 * 1) resolve recipients from Audience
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
        
        List<ResolvedRecipient> recipients = audienceResolver.resolve(event.audience());
        logger.info("Resolved {} recipients for event {}", recipients.size(), event.eventId());
        
        if (recipients.isEmpty()) {
            logger.warn("No recipients found for event {}, skipping notification", event.eventId());
            return;
        }

        DeliveryPlan plan = deliveryPlan(event);
        logger.debug("Delivery plan channels: {}", plan.channels());

        for (ResolvedRecipient recipient : recipients) {
            logger.debug("Processing recipient: userId={}, email={}", recipient.userId(), recipient.email());
            for (NotificationEventV1.Channel ch : plan.channels()) {
                NotificationMessage msg = templateService.render(event, ch, recipient);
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
