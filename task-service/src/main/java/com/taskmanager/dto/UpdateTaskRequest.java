package com.taskmanager.dto;

import com.taskmanager.enums.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateTaskRequest {
  private String name;
  private String content;
  private TaskStatus status;
  private Long userId;
  private Long projectId;
}
