package com.taskmanager.service;

import com.taskmanager.dtos.UpdatePasswordDto;
import com.taskmanager.dtos.UpdateUserInfoDto;
import com.taskmanager.dtos.UserResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {
  Page<UserResponseDto> getAllUsers(Pageable pageable);

  UserResponseDto getUserById(Long id);

  void deleteUser(Long id);

  UserResponseDto updateUserInfo(Long id, UpdateUserInfoDto updateUserInfoDto);

  void updatePassword(Long id, UpdatePasswordDto updatePasswordDto);
}
