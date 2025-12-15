package com.taskmanager.domain;

import com.taskmanager.events.NotificationEventV1;

/** Rendered message ready to be sent on a specific channel. */
public record NotificationMessage(
        NotificationEventV1.Channel channel,
        String subject,
        String body
) {}
