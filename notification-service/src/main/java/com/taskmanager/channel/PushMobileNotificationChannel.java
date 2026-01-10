package com.taskmanager.channel;


import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import org.springframework.stereotype.Component;

/**
 * Placeholder for future mobile push.
 * implemented the shape so the processor can route without code changes later.
 */
@Component
public class PushMobileNotificationChannel implements NotificationChannel {
    @Override
    public NotificationEventV1.Channel channel() {
        return NotificationEventV1.Channel.PUSH_MOBILE;
    }

    @Override
    public void send(ResolvedRecipient recipient, NotificationMessage message, NotificationEventV1 event) {
        // TODO integrate with FCM/APNs + device tokens + user preferences
    }
}
