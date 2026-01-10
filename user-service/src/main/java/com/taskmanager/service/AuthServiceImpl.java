package com.taskmanager.service;

import com.taskmanager.dtos.AuthResponseDto;
import com.taskmanager.dtos.LoginRequestDto;
import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.exceptions.EmailAlreadyExistsException;
import com.taskmanager.exceptions.InvalidCredentialsException;
import com.taskmanager.exceptions.UserNotFoundException;
import com.taskmanager.mapper.UserMapper;
import com.taskmanager.model.User;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

  private final UserRepository userRepository;
  private final UserMapper userMapper;
  private final PasswordEncoder passwordEncoder;
  private final JwtUtil jwtUtil;

  @Override
  public UserResponseDto createUser(UserRequestDto userRequestDto) {
    if (userRequestDto == null) {
      throw new IllegalArgumentException();
    }

    // Normalize email to lowercase
    String normalizedEmail = userRequestDto.getEmail().toLowerCase().trim();
    userRequestDto.setEmail(normalizedEmail);

    if (userRepository.existsByEmail(normalizedEmail)) {
      throw new EmailAlreadyExistsException(normalizedEmail);
    }
    User user = userMapper.toUser(userRequestDto);
    // hash the password before saving
    user.setPasswordHash(passwordEncoder.encode(userRequestDto.getPasswordHash()));

    User savedUser = userRepository.save(user);
    return userMapper.toResponseDto(savedUser);
  }

  public AuthResponseDto login(LoginRequestDto loginRequest) {
    // Normalize email to lowercase
    String normalizedEmail = loginRequest.getEmail().toLowerCase().trim();
    
    User user =
        userRepository
            .findByEmail(normalizedEmail)
            .orElseThrow(
                () -> new UserNotFoundException("Email not found: " + normalizedEmail));

    if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPasswordHash())) {
      throw new InvalidCredentialsException("Invalid credentials");
    }

    String token = jwtUtil.generateToken(user.getId(), user.getEmail());
    return AuthResponseDto.builder().token(token).userId(user.getId()).build();
  }
}
