package com.taskmanager.dto;

import com.taskmanager.enums.TaskStatus;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TaskResponse {
  Long id;
  String name;
  String content;
  TaskStatus status;
  // TODO:  replace userId and projectId with UserResponse and ProjectResponse DTOs
  Long userId;
  Long projectId;
  LocalDateTime createdAt;
  LocalDateTime updatedAt;
}
