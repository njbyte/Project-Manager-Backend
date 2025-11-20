package com.taskmanager.dto;

import com.taskmanager.enums.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateTaskRequest {
  @NotBlank(message = "Task name is required")
  private String name;

  private String content;

  private TaskStatus status;

  @NotNull(message = "User ID is required")
  private Long userId;

  @NotNull(message = "Project ID is required")
  private Long projectId;
}
