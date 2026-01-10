package com.taskmanager.utils.context;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserContext {
  private Long userId;
  private String email;

  public boolean isAuthenticated() {
    return userId != null && email != null;
  }
}
