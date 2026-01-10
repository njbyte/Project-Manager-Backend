package com.taskmanager.service;


import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.client.ProjectClient;
import com.taskmanager.client.UserClient;
import com.taskmanager.domain.ResolvedAudience;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.dto.ProjectDto;
import com.taskmanager.dto.UserDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Turns audience selectors into concrete users (emails, locales, etc.).
 * Resolves both recipients and actor in a single batch gRPC call.
 * Later: cache, batching, and preference checks (opt-out, quiet hours).
 */
@Service
public class AudienceResolverService {

    private static final Logger logger = LoggerFactory.getLogger(AudienceResolverService.class);

    private final UserClient userClient;
    private final ProjectClient projectClient;

    public AudienceResolverService(UserClient userClient, ProjectClient projectClient) {
        this.userClient = userClient;
        this.projectClient = projectClient;
    }

    /**
     * Resolve audience including recipients and actor in a single batch gRPC call.
     * This optimizes network calls by fetching all user data at once.
     *
     * @param event the notification event containing audience and entities
     * @return ResolvedAudience with recipients list and optional actor info
     */
    public ResolvedAudience resolve(NotificationEventV1 event) {
        logger.debug("Resolving audience for event: {}", event.eventId());
        
        NotificationEventV1.Audience audience = event.audience();
        if (audience == null || audience.selectors() == null) {
            logger.warn("Audience or selectors is null");
            return new ResolvedAudience(List.of(), null);
        }

        Set<Long> recipientUserIds = new HashSet<>();
        Long actorUserId = event.entities() != null ? event.entities().actorUserId() : null;

        // Collect all recipient user IDs from selectors
        for (var selector : audience.selectors()) {
            logger.debug("Processing selector: {}", selector.getClass().getSimpleName());
            if (selector instanceof NotificationEventV1.Audience.UserIds(List<Long> ids)) {
                if (ids != null) {
                    logger.debug("Adding userIds from selector: {}", ids);
                    recipientUserIds.addAll(ids);
                }
            } else if (selector instanceof NotificationEventV1.Audience.ProjectOwners s) {
                Long ownerId = resolveProjectOwnerId(s.projectId());
                if (ownerId != null) {
                    logger.debug("Adding project owner userId: {} for project: {}", ownerId, s.projectId());
                    recipientUserIds.add(ownerId);
                }
            } else if (selector instanceof NotificationEventV1.Audience.ProjectRole s) {
                logger.warn("ProjectRole selector not yet implemented for project: {}", s.projectId());
            }
        }

        if (recipientUserIds.isEmpty()) {
            logger.warn("No recipient userIds collected from audience selectors");
            return new ResolvedAudience(List.of(), null);
        }
        
        // Combine all user IDs for single batch gRPC call
        Set<Long> allUserIds = new HashSet<>(recipientUserIds);
        if (actorUserId != null) {
            allUserIds.add(actorUserId);
        }
        
        logger.info("Fetching {} users via single gRPC batch call: {}", allUserIds.size(), allUserIds);
        List<UserDto> users = userClient.getUsersByIds(allUserIds);
        logger.info("Received {} users from user-service", users.size());
        
        // Create map for quick lookup
        Map<Long, UserDto> userMap = users.stream()
                .collect(Collectors.toMap(UserDto::id, u -> u, (a, b) -> a));
        
        // Build recipients list
        List<ResolvedRecipient> recipients = recipientUserIds.stream()
                .filter(userMap::containsKey)
                .map(id -> {
                    UserDto u = userMap.get(id);
                    return new ResolvedRecipient(u.id(), u.fullName(), u.email(), u.locale());
                })
                .toList();
        
        // Build actor (if present)
        ResolvedRecipient actor = null;
        if (actorUserId != null && userMap.containsKey(actorUserId)) {
            UserDto actorDto = userMap.get(actorUserId);
            actor = new ResolvedRecipient(actorDto.id(), actorDto.fullName(), actorDto.email(), actorDto.locale());
            logger.debug("Resolved actor: {} (userId: {})", actor.name(), actor.userId());
        }
        
        logger.debug("Resolved {} recipients and actor: {}", recipients.size(), actor != null ? actor.name() : "none");
        return new ResolvedAudience(recipients, actor);
    }

    /**
     * Resolve the owner ID for a given project via gRPC.
     * @param projectId the project ID
     * @return the owner user ID, or null if not found
     */
    private Long resolveProjectOwnerId(Long projectId) {
        if (projectId == null) {
            logger.warn("Cannot resolve project owner: projectId is null");
            return null;
        }

        Optional<ProjectDto> projectOpt = projectClient.getProjectById(projectId);
        if (projectOpt.isPresent()) {
            Long ownerId = projectOpt.get().ownerId();
            logger.info("Resolved project {} owner to userId: {}", projectId, ownerId);
            return ownerId;
        } else {
            logger.warn("Could not resolve project owner: project {} not found", projectId);
            return null;
        }
    }
}
