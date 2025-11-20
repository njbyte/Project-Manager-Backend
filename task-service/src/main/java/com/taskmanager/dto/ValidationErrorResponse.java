package com.taskmanager.dto;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ValidationErrorResponse {
  private LocalDateTime timestamp;
  private int status;
  private String message;
  @Builder.Default private Map<String, String> validationErrors = new HashMap<>();
}
