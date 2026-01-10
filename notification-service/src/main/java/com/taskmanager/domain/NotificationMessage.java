package com.taskmanager.domain;

import com.taskmanager.events.NotificationEventV1;

/** Rendered message ready to be sent on a specific channel. */
public record NotificationMessage(
        NotificationEventV1.Channel channel,
        String subject,
        String body,
        boolean isHtml
) {
    /**
     * Constructor for backward compatibility - defaults to plain text.
     */
    public NotificationMessage(NotificationEventV1.Channel channel, String subject, String body) {
        this(channel, subject, body, false);
    }
}
