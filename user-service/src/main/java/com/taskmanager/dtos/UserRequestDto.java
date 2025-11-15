package com.taskmanager.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class UserRequestDto {
  @NotBlank private String firstName;
  @NotBlank private String lastName;

  @Email(message = "Email should be valid")
  private String email;

  @NotBlank
  @Size(min = 6, message = "Password must be at least 8 characters long")
  private String passwordHash;
}
