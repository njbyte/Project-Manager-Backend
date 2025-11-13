package com.taskmanager.service;

import com.taskmanager.dtos.UserResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {
  Page<UserResponseDto> getAllUsers(Pageable pageable);

  UserResponseDto getUserById(Long id);

  UserResponseDto createUser(UserResponseDto userResponseDto);

  UserResponseDto updateUser(Long id, UserResponseDto userResponseDto);

  void deleteUser(Long id);
}
