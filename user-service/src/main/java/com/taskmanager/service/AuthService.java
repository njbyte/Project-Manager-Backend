package com.taskmanager.service;

import com.taskmanager.dtos.AuthResponseDto;
import com.taskmanager.dtos.ForgotPasswordRequestDto;
import com.taskmanager.dtos.LoginRequestDto;
import com.taskmanager.dtos.ResetPasswordRequestDto;
import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;

public interface AuthService {
  UserResponseDto createUser(UserRequestDto userRequestDto);

  AuthResponseDto login(LoginRequestDto loginRequest);

  void forgotPassword(ForgotPasswordRequestDto request);

  void resetPassword(String token, ResetPasswordRequestDto request);

  void verifyEmail(String token);
}
