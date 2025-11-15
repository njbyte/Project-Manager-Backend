package com.taskmanager.service;

import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.exceptions.EmailAlreadyExistsException;
import com.taskmanager.exceptions.UserNotFoundException;
import com.taskmanager.mapper.UserMapper;
import com.taskmanager.model.User;
import com.taskmanager.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class UserServiceImp implements UserService {
  private final UserRepository userRepository;
  private final UserMapper userMapper;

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
  public UserResponseDto createUser(UserRequestDto userRequestDto) {
    if (userRequestDto == null) {
      throw new IllegalArgumentException();
    }

    Boolean emailExists = userRepository.existsByEmail(userRequestDto.getEmail());
    if (emailExists) {
      throw new EmailAlreadyExistsException(userRequestDto.getEmail());
    }
    User user = userRepository.save(userMapper.toUser(userRequestDto));

    return userMapper.toResponseDto(user);
  }

  @Override
  public void deleteUser(Long id) {
    if (id == null) {
      throw new IllegalArgumentException();
    }
    User user = userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    userRepository.delete(user);
  }
}
