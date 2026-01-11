package com.taskmanager.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserResponseDto {
  private Long id;
  private String firstName;
  private String lastName;
  private String email;
  private String profilePictureUrl;
  
  // Temporary field for development - will be removed later
  private String verificationToken;
}
