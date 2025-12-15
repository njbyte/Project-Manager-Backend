package com.taskmanager.domain;

import com.taskmanager.events.NotificationEventV1;

import java.util.List;

/** Final channels to try (hint + future preferences). */
public record DeliveryPlan(List<NotificationEventV1.Channel> channels) {}
