package com.taskmanager.service;


import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.client.UserClient;
import com.taskmanager.domain.ResolvedRecipient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Turns audience selectors into concrete users (emails, locales, etc.).
 * Later: cache, batching, and preference checks (opt-out, quiet hours).
 */
@Service
public class AudienceResolverService {

    private static final Logger logger = LoggerFactory.getLogger(AudienceResolverService.class);

    private final UserClient userClient;

    public AudienceResolverService(UserClient userClient) {
        this.userClient = userClient;
    }

    public List<ResolvedRecipient> resolve(NotificationEventV1.Audience audience) {
        logger.debug("Resolving audience: {}", audience);
        
        if (audience == null || audience.selectors() == null) {
            logger.warn("Audience or selectors is null");
            return List.of();
        }

        Set<Long> userIds = new HashSet<>();

        for (var selector : audience.selectors()) {
            logger.debug("Processing selector: {}", selector.getClass().getSimpleName());
            if (selector instanceof NotificationEventV1.Audience.UserIds(List<Long> ids)) {
                if (ids != null) {
                    logger.debug("Adding userIds from selector: {}", ids);
                    userIds.addAll(ids);
                }
            } else if (selector instanceof NotificationEventV1.Audience.ProjectOwners s) {
                // TODO: resolve owners via Project service (kept as extension point)
                // userIds.addAll(projectClient.getOwnerIds(s.projectId()));
            } else if (selector instanceof NotificationEventV1.Audience.ProjectRole s) {
                // TODO: resolve role-based recipients via Project service
                // userIds.addAll(projectClient.getUserIdsByRoles(s.projectId(), s.roles()));
            }
        }

        if (userIds.isEmpty()) {
            logger.warn("No userIds collected from audience selectors");
            return List.of();
        }
        
        logger.info("Fetching {} users via gRPC: {}", userIds.size(), userIds);
        var users = userClient.getUsersByIds(userIds);
        logger.info("Received {} users from user-service", users.size());
        
        var recipients = users.stream()
                .map(u -> new ResolvedRecipient(u.id(), u.fullName(), u.email(), u.locale()))
                .toList();
        
        logger.debug("Resolved recipients: {}", recipients);
        return recipients;
    }
}
