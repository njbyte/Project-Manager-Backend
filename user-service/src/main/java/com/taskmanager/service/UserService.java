package com.taskmanager.service;

import com.taskmanager.dtos.UpdatePasswordDto;
import com.taskmanager.dtos.UpdateUserInfoDto;
import com.taskmanager.dtos.UserResponseDto;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

public interface UserService {
  Page<UserResponseDto> getAllUsers(Pageable pageable);

  UserResponseDto getUserById(Long id);

  void deleteUser(Long id);

  UserResponseDto updateUserInfo(Long id, UpdateUserInfoDto updateUserInfoDto);

  void updatePassword(Long id, UpdatePasswordDto updatePasswordDto);

  /**
   * Upload or replace the profile picture for the authenticated user.
   * 
   * @param file the image file to upload
   * @return the updated user with profile picture URL
   */
  UserResponseDto uploadProfilePicture(MultipartFile file);

  /**
   * Delete the profile picture for the authenticated user.
   */
  void deleteProfilePicture();

  /**
   * Get the profile picture file as a Resource.
   * 
   * @param userId the user ID
   * @param filename the filename
   * @return the Resource or null if not found
   */
  Resource getProfilePictureResource(Long userId, String filename);
}
