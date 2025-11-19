package com.taskmanager.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateProjectRequest {
  @NotBlank(message = "Project name is required")
  private String name;

  private String description;

  @NotBlank(message = "Project owner id is required")
  private Long ownerId;
}
