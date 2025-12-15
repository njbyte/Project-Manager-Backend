package com.taskmanager.events.enums;

public enum NotificationType {
    TASK_ASSIGNED,
    TASK_COMPLETED,          // notify project owner, watchers, etc
    PROJECT_MEMBER_ADDED,
    PROJECT_MEMBER_REMOVED
    // later: COMMENT_ADDED, DEADLINE_SOON, MENTION, ...
}
