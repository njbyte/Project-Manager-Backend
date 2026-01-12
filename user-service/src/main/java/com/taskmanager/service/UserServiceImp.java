package com.taskmanager.service;

import com.taskmanager.dtos.UpdatePasswordDto;
import com.taskmanager.dtos.UpdateUserInfoDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.exceptions.EmailAlreadyExistsException;
import com.taskmanager.exceptions.ForbiddenException;
import com.taskmanager.exceptions.InvalidCredentialsException;
import com.taskmanager.exceptions.UserNotFoundException;
import com.taskmanager.mapper.UserMapper;
import com.taskmanager.model.User;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.utils.context.UserContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

@RequiredArgsConstructor
@Service
@Slf4j
public class UserServiceImp implements UserService {
  private final UserRepository userRepository;
  private final UserMapper userMapper;
  private final PasswordEncoder passwordEncoder;
  private final FileStorageService fileStorageService;

  @Override
  public Page<UserResponseDto> getAllUsers(Pageable pageable) {
    Pageable fixedPageable = PageRequest.of(pageable.getPageNumber(), 10, pageable.getSort());
    Page<User> usersPage = userRepository.findAll(fixedPageable);
    return usersPage.map(userMapper::toResponseDto);
  }

  @Override
  public UserResponseDto getUserById(Long id) {
    if (id == null) {
      throw new IllegalArgumentException();
    }
    User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    return userMapper.toResponseDto(user);
  }

  @Override
  public void deleteUser(Long id) {
    if (id == null) {
      throw new IllegalArgumentException();
    }
    
    // Check if the current user is trying to delete their own account
    Long currentUserId = UserContextHolder.getUserId();
    if (currentUserId == null || !currentUserId.equals(id)) {
      throw new ForbiddenException("You can only delete your own account");
    }
    
    User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    userRepository.delete(user);
  }

  @Override
  @Transactional
  public UserResponseDto updateUserInfo(Long id, UpdateUserInfoDto updateUserInfoDto) {
    if (id == null) {
      throw new IllegalArgumentException("User ID cannot be null");
    }
    
    // Check if the current user is trying to update their own account
    Long currentUserId = UserContextHolder.getUserId();
    if (currentUserId == null || !currentUserId.equals(id)) {
      throw new ForbiddenException("You can only update your own account");
    }
    
    User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    
    // Update first name if provided
    if (updateUserInfoDto.getFirstName() != null && !updateUserInfoDto.getFirstName().isBlank()) {
      user.setFirstName(updateUserInfoDto.getFirstName().trim());
    }
    
    // Update last name if provided
    if (updateUserInfoDto.getLastName() != null && !updateUserInfoDto.getLastName().isBlank()) {
      user.setLastName(updateUserInfoDto.getLastName().trim());
    }
    
    // Update email if provided
    if (updateUserInfoDto.getEmail() != null && !updateUserInfoDto.getEmail().isBlank()) {
      String normalizedEmail = updateUserInfoDto.getEmail().toLowerCase().trim();
      
      // Check if email is different from current and already exists
      if (!normalizedEmail.equals(user.getEmail()) && userRepository.existsByEmail(normalizedEmail)) {
        throw new EmailAlreadyExistsException(normalizedEmail);
      }
      
      user.setEmail(normalizedEmail);
    }
    
    User savedUser = userRepository.save(user);
    return userMapper.toResponseDto(savedUser);
  }

  @Override
  @Transactional
  public void updatePassword(Long id, UpdatePasswordDto updatePasswordDto) {
    if (id == null) {
      throw new IllegalArgumentException("User ID cannot be null");
    }
    
    // Check if the current user is trying to update their own password
    Long currentUserId = UserContextHolder.getUserId();
    if (currentUserId == null || !currentUserId.equals(id)) {
      throw new ForbiddenException("You can only update your own password");
    }
    
    User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    
    // Verify current password
    if (!passwordEncoder.matches(updatePasswordDto.getCurrentPassword(), user.getPasswordHash())) {
      throw new InvalidCredentialsException("Current password is incorrect");
    }
    
    // Update to new password
    user.setPasswordHash(passwordEncoder.encode(updatePasswordDto.getNewPassword()));
    userRepository.save(user);
  }

  @Override
  @Transactional
  public UserResponseDto uploadProfilePicture(MultipartFile file) {
    Long currentUserId = UserContextHolder.getUserId();
    if (currentUserId == null) {
      throw new ForbiddenException("User must be authenticated to upload profile picture");
    }

    User user = userRepository.findById(currentUserId)
        .orElseThrow(() -> new UserNotFoundException(currentUserId));

    // Delete old profile picture if exists
    if (user.getProfilePictureUrl() != null && !user.getProfilePictureUrl().isBlank()) {
      boolean deleted = fileStorageService.deleteFile(user.getProfilePictureUrl());
      if (deleted) {
        log.info("Deleted old profile picture for user: {}", currentUserId);
      }
    }

    // Store the new file
    String fileKey = fileStorageService.storeFile(file, currentUserId);
    user.setProfilePictureUrl(fileKey);

    User savedUser = userRepository.save(user);
    log.info("Updated profile picture for user: {} with key: {}", currentUserId, fileKey);

    return userMapper.toResponseDto(savedUser);
  }

  @Override
  @Transactional
  public void deleteProfilePicture() {
    Long currentUserId = UserContextHolder.getUserId();
    if (currentUserId == null) {
      throw new ForbiddenException("User must be authenticated to delete profile picture");
    }

    User user = userRepository.findById(currentUserId)
        .orElseThrow(() -> new UserNotFoundException(currentUserId));

    if (user.getProfilePictureUrl() == null || user.getProfilePictureUrl().isBlank()) {
      log.info("No profile picture to delete for user: {}", currentUserId);
      return;
    }

    // Delete the file from storage
    boolean deleted = fileStorageService.deleteFile(user.getProfilePictureUrl());
    if (deleted) {
      log.info("Deleted profile picture file for user: {}", currentUserId);
    }

    // Set profile picture URL to null
    user.setProfilePictureUrl(null);
    userRepository.save(user);
    log.info("Removed profile picture URL for user: {}", currentUserId);
  }

  @Override
  public Resource getProfilePictureResource(Long userId, String filename) {
    try {
      String fileKey = "users/" + userId + "/" + filename;
      Path filePath = fileStorageService.getFilePath(fileKey);
      
      if (filePath == null || !Files.exists(filePath)) {
        log.warn("Profile picture not found: {}", fileKey);
        return null;
      }
      
      return new UrlResource(filePath.toUri());
    } catch (Exception e) {
      log.error("Error loading profile picture for user {}: {}", userId, e.getMessage());
      return null;
    }
  }
}
