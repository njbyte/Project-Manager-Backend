package com.taskmanager.controller;

import com.taskmanager.dtos.MessageResponseDto;
import com.taskmanager.dtos.UpdatePasswordDto;
import com.taskmanager.dtos.UpdateUserInfoDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {
  private final UserService userService;

  @GetMapping
  public ResponseEntity<Page<UserResponseDto>> getAllUsers(
      @PageableDefault(size = 10, page = 0) Pageable pageable) {
    Page<UserResponseDto> users = userService.getAllUsers(pageable);
    return ResponseEntity.ok(users);
  }

  @GetMapping("/{id}")
  public ResponseEntity<UserResponseDto> getUserById(@PathVariable Long id) {
    UserResponseDto user = userService.getUserById(id);
    return ResponseEntity.ok(user);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<?> deleteUser(@PathVariable Long id) {
    userService.deleteUser(id);
    return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
  }

  @PatchMapping("/{id}")
  public ResponseEntity<UserResponseDto> updateUserInfo(
      @PathVariable Long id,
      @Valid @RequestBody UpdateUserInfoDto updateUserInfoDto) {
    UserResponseDto updatedUser = userService.updateUserInfo(id, updateUserInfoDto);
    return ResponseEntity.ok(updatedUser);
  }

  @PutMapping("/{id}/password")
  public ResponseEntity<MessageResponseDto> updatePassword(
      @PathVariable Long id,
      @Valid @RequestBody UpdatePasswordDto updatePasswordDto) {
    userService.updatePassword(id, updatePasswordDto);
    return ResponseEntity.ok(
        MessageResponseDto.builder()
            .message("Password updated successfully")
            .build());
  }
}
