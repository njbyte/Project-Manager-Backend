package com.taskmanager.channel;


import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;

/**
 * Channel plugin contract.
 * Add new channels without touching processor logic.
 */
public interface NotificationChannel {
    NotificationEventV1.Channel channel();
    void send(ResolvedRecipient recipient, NotificationMessage message, NotificationEventV1 event);
}
