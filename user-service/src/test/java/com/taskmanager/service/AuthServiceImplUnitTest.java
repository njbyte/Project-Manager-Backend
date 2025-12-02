package com.taskmanager.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.taskmanager.dtos.*;
import com.taskmanager.mapper.UserMapper;
import com.taskmanager.model.User;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.util.JwtUtil;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceImpTest {

  @Mock private UserRepository userRepository;
  @Mock private UserMapper userMapper;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private JwtUtil jwtUtil;

  @InjectMocks private AuthServiceImpl authSerivce;

  @Test
  void createUser_ShouldHashPassword() {
    // Arrange
    UserRequestDto request =
        UserRequestDto.builder().email("test@test.com").passwordHash("rawPassword123").build();

    User mappedUser = User.builder().passwordHash("rawPassword123").build();
    User savedUser = User.builder().passwordHash("encoded_secret").build();
    savedUser.setId(1L);

    when(userRepository.existsByEmail(any())).thenReturn(false);
    when(userMapper.toUser(request)).thenReturn(mappedUser);
    when(passwordEncoder.encode("rawPassword123")).thenReturn("encoded_secret");
    when(userRepository.save(any(User.class))).thenReturn(savedUser);
    when(userMapper.toResponseDto(savedUser)).thenReturn(UserResponseDto.builder().id(1L).build());

    // Act
    authSerivce.createUser(request);

    // Assert
    // Verify that the encoder was actually called
    verify(passwordEncoder).encode("rawPassword123");
    // Verify that the user passed to save() has the encoded password
    assertEquals("encoded_secret", savedUser.getPasswordHash());
  }

  @Test
  void login_ShouldReturnToken_WhenCredentialsValid() {
    // Arrange
    LoginRequestDto loginReq = new LoginRequestDto("test@test.com", "rawPass");
    User user = User.builder().id(1L).email("test@test.com").passwordHash("encodedPass").build();

    when(userRepository.findByEmail(loginReq.getEmail())).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("rawPass", "encodedPass")).thenReturn(true);
    when(jwtUtil.generateToken(1L, "test@test.com")).thenReturn("jwt_token_123");

    // Act
    AuthResponseDto response = authSerivce.login(loginReq);

    // Assert
    assertNotNull(response);
    assertEquals("jwt_token_123", response.getToken());
  }

  @Test
  void login_ShouldThrowException_WhenPasswordInvalid() {
    // Arrange
    LoginRequestDto loginReq = new LoginRequestDto("test@test.com", "wrongPass");
    User user = User.builder().passwordHash("encodedPass").build();

    when(userRepository.findByEmail(any())).thenReturn(Optional.of(user));
    when(passwordEncoder.matches("wrongPass", "encodedPass")).thenReturn(false);

    // Act & Assert
    assertThrows(RuntimeException.class, () -> authSerivce.login(loginReq));
  }
}
