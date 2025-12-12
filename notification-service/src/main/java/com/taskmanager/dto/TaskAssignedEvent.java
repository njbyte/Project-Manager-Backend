package com.taskmanager.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
/**
 * DTO received from Kafka for a task assignment event.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskAssignedEvent {

    private Long taskId;
    private Long userId;
    private Long projectId;

    private String taskName;
    private String taskContent;
    private String status;

    private Instant createdAt;
}
