package com.taskmanager.events.enums;

public enum NotificationType {
    TASK_ASSIGNED,
    TASK_STATUS_UPDATED,     // notify project owner when task status changes
    TASK_UPDATED,            // notify assignee when task is edited
    PROJECT_MEMBER_ADDED,
    PROJECT_MEMBER_REMOVED,
    PROJECT_DELETED,         // notify all project members when project is deleted
    PASSWORD_RESET,          // notify user with password reset link
    EMAIL_VERIFICATION       // notify user with email verification link
    // later: COMMENT_ADDED, DEADLINE_SOON, MENTION, ...
}
