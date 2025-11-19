package com.taskmanager.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ProjectMemberResponse {
  private Long userId;
  private Long projectId;
  private LocalDateTime addedAt;
}
