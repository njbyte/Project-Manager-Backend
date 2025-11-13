package com.taskmanager.service;

import com.taskmanager.dtos.UserResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public class UserServiceImp implements UserService {
  @Override
  public Page<UserResponseDto> getAllUsers(Pageable pageable) {
    return null;
  }

  @Override
  public UserResponseDto getUserById(Long id) {
    return null;
  }

  @Override
  public UserResponseDto createUser(UserResponseDto userResponseDto) {
    return null;
  }

  @Override
  public UserResponseDto updateUser(Long id, UserResponseDto userResponseDto) {
    return null;
  }

  @Override
  public void deleteUser(Long id) {}
}
