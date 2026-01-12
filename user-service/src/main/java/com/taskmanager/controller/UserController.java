package com.taskmanager.controller;

import com.taskmanager.dtos.MessageResponseDto;
import com.taskmanager.dtos.UpdatePasswordDto;
import com.taskmanager.dtos.UpdateUserInfoDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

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

  @PostMapping(value = "/me/profile-picture", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<UserResponseDto> uploadProfilePicture(
      @RequestParam("file") MultipartFile file) {
    UserResponseDto updatedUser = userService.uploadProfilePicture(file);
    return ResponseEntity.ok(updatedUser);
  }

  @DeleteMapping("/me/profile-picture")
  public ResponseEntity<MessageResponseDto> deleteProfilePicture() {
    userService.deleteProfilePicture();
    return ResponseEntity.ok(
        MessageResponseDto.builder()
            .message("Profile picture deleted successfully")
            .build());
  }

  @GetMapping("/files/{userId}/{filename}")
  public ResponseEntity<Resource> serveProfilePicture(
      @PathVariable Long userId,
      @PathVariable String filename) {
    Resource resource = userService.getProfilePictureResource(userId, filename);
    
    if (resource == null || !resource.exists()) {
      return ResponseEntity.notFound().build();
    }
    
    MediaType mediaType = getMediaType(filename);
    return ResponseEntity.ok()
        .contentType(mediaType)
        .body(resource);
  }

  private MediaType getMediaType(String filename) {
    if (filename == null) {
      return MediaType.APPLICATION_OCTET_STREAM;
    }
    String ext = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    return switch (ext) {
      case "jpg", "jpeg" -> MediaType.IMAGE_JPEG;
      case "png" -> MediaType.IMAGE_PNG;
      case "gif" -> MediaType.IMAGE_GIF;
      case "webp" -> MediaType.parseMediaType("image/webp");
      default -> MediaType.APPLICATION_OCTET_STREAM;
    };
  }
}
