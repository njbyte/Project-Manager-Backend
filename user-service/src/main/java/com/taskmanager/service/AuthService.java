package com.taskmanager.service;

import com.taskmanager.dtos.AuthResponseDto;
import com.taskmanager.dtos.LoginRequestDto;
import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;

public interface AuthService {
  public UserResponseDto createUser(UserRequestDto userRequestDto);

  public AuthResponseDto login(LoginRequestDto loginRequest);
}
