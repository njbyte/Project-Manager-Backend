package com.taskmanager.events;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.taskmanager.events.enums.NotificationType;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record NotificationEventV1(
        int schemaVersion,
        String eventId,
        NotificationType type,
        Instant occurredAt,

        Producer producer,
        String correlationId,
        String idempotencyKey,

        Audience audience,
        Entities entities,

        Map<String, Object> attributes,
        Delivery delivery
) {
    public record Producer(String service, String version) {}

    /** WHO should receive it (routing concern) */
    public record Audience(List<Selector> selectors) {
        @JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
        @JsonSubTypes({
                @JsonSubTypes.Type(value = UserIds.class, name = "userIds"),
                @JsonSubTypes.Type(value = ProjectRole.class, name = "projectRole"),
                @JsonSubTypes.Type(value = ProjectOwners.class, name = "projectOwners")
        })
        public sealed interface Selector permits UserIds, ProjectRole, ProjectOwners {}

        /** Direct recipients */
        public record UserIds(List<Long> userIds) implements Selector {}

        /** Dynamic recipients resolved by notification service (or a resolver lib) */
        public record ProjectRole(Long projectId, List<ProjectRoleName> roles) implements Selector {}

        /** Shortcut common case */
        public record ProjectOwners(Long projectId) implements Selector {}
    }

    /** WHAT it’s about (domain context) */
    public record Entities(Long taskId, Long projectId, Long actorUserId, Long targetUserId) {}

    /** HOW to deliver (delivery concern) */
    public record Delivery(List<Channel> channelsHint, Priority priority) {}

    public enum Channel { EMAIL, PUSH_MOBILE }
    public enum Priority { LOW, NORMAL, HIGH }
    public enum ProjectRoleName { OWNER, ADMIN, MEMBER }
}
