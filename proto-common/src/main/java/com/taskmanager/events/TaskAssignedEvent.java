package com.taskmanager.events;

import java.time.Instant;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskAssignedEvent {
    private Long taskId;
    private Long userId;
    private Long projectId;
    private String Status;
    private String taskName;
    private String taskContent;
    private Instant createdAt;
}
