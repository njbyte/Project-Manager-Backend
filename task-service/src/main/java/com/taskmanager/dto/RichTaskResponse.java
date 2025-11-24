package com.taskmanager.dto;

import com.taskmanager.enums.TaskStatus;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class RichTaskResponse {
  private Long id;
  private String name;
  private String content;
  private TaskStatus status;
  private Long projectId;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  private AssigneeDto assignee;

  // Group them logically && Builder is not supported for nested non-static classes
  @Data
  @Builder
  public static class AssigneeDto {
    Long id;
    String firstName;
    String lastName;
    String email;
  }
}
