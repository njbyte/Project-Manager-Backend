package com.taskmanager.service;

import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {
  Page<UserResponseDto> getAllUsers(Pageable pageable);

  UserResponseDto getUserById(Long id);

  UserResponseDto createUser(UserRequestDto userRequestDto);

  void deleteUser(Long id);
}
