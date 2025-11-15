package com.taskmanager.mapper;

import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.model.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {
  UserRequestDto toRequestDto(User user);

  UserResponseDto toResponseDto(User user);
}
