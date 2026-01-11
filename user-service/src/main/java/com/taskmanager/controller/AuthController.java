package com.taskmanager.controller;

import com.taskmanager.dtos.AuthResponseDto;
import com.taskmanager.dtos.ForgotPasswordRequestDto;
import com.taskmanager.dtos.LoginRequestDto;
import com.taskmanager.dtos.MessageResponseDto;
import com.taskmanager.dtos.ResetPasswordRequestDto;
import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

  private final AuthService authService;

  @PostMapping("/register")
  public ResponseEntity<UserResponseDto> register(@Valid @RequestBody UserRequestDto request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(authService.createUser(request));
  }

  @PostMapping("/login")
  public ResponseEntity<AuthResponseDto> login(@Valid @RequestBody LoginRequestDto request) {
    return ResponseEntity.ok(authService.login(request));
  }

  @PostMapping("/forgot-password")
  public ResponseEntity<MessageResponseDto> forgotPassword(
      @Valid @RequestBody ForgotPasswordRequestDto request) {
    authService.forgotPassword(request);
    // Always return success to prevent email enumeration
    return ResponseEntity.ok(
        MessageResponseDto.builder()
            .message("If your email is registered, you will receive a password reset link shortly.")
            .build());
  }

  @PostMapping("/reset-password/{token}")
  public ResponseEntity<MessageResponseDto> resetPassword(
      @PathVariable("token") String token,
      @Valid @RequestBody ResetPasswordRequestDto request) {
    authService.resetPassword(token, request);
    return ResponseEntity.ok(
        MessageResponseDto.builder()
            .message("Password reset successful. You can now login with your new password.")
            .build());
  }

  @GetMapping("/verify-email")
  public ResponseEntity<MessageResponseDto> verifyEmail(@RequestParam("token") String token) {
    authService.verifyEmail(token);
    return ResponseEntity.ok(
        MessageResponseDto.builder()
            .message("Email verified successfully. You can now login to your account.")
            .build());
  }
}
