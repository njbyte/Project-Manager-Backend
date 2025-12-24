package com.taskmanager.domain;

import java.util.List;

/**
 * Contains resolved audience data including recipients and optional actor info.
 * This allows single gRPC batch call to fetch all user data needed for notification.
 */
public record ResolvedAudience(
        List<ResolvedRecipient> recipients,
        ResolvedRecipient actor  // nullable - the user who performed the action
) {
    public ResolvedAudience(List<ResolvedRecipient> recipients) {
        this(recipients, null);
    }
    
    public boolean hasActor() {
        return actor != null;
    }
    
    public String actorName() {
        return actor != null ? actor.name() : "";
    }
}
