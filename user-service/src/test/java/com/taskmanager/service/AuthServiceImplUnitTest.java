package com.taskmanager.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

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
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

  @Mock private UserRepository userRepository;
  @Mock private UserMapper userMapper;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private JwtUtil jwtUtil;

  @InjectMocks private AuthServiceImpl authService;

  @Test
  void createUser_ShouldSaveUser_WhenEmailIsUnique() {
    // Arrange
    UserRequestDto req =
        UserRequestDto.builder().email("test@test.com").passwordHash("rawPass").build();
    User mappedUser = new User();
    User savedUser = new User();
    savedUser.setId(1L);

    when(userRepository.existsByEmail(req.getEmail())).thenReturn(false);
    when(userMapper.toUser(req)).thenReturn(mappedUser);
    when(passwordEncoder.encode("rawPass")).thenReturn("encodedPass");
    when(userRepository.save(mappedUser)).thenReturn(savedUser);
    when(userMapper.toResponseDto(savedUser)).thenReturn(UserResponseDto.builder().id(1L).build());

    // Act
    authService.createUser(req);

    // Assert
    verify(passwordEncoder).encode("rawPass");
    verify(userRepository).save(mappedUser);
    assertEquals("encodedPass", mappedUser.getPasswordHash());
  }

  @Test
  void createUser_ShouldThrowException_WhenEmailExists() {
    // Arrange
    UserRequestDto req = UserRequestDto.builder().email("existing@test.com").build();
    when(userRepository.existsByEmail(req.getEmail())).thenReturn(true);

    // Act & Assert
    assertThrows(EmailAlreadyExistsException.class, () -> authService.createUser(req));

    verify(userRepository, never()).save(any()); // Ensure we didn't save
  }

  @Test
  void login_ShouldReturnToken_WhenCredentialsAreValid() {
    // Arrange
    LoginRequestDto req = new LoginRequestDto("user@test.com", "password123");
    User user =
        User.builder().id(1L).email("user@test.com").passwordHash("encodedPassword").build();

    when(userRepository.findByEmail(req.getEmail())).thenReturn(Optional.of(user));
    when(passwordEncoder.matches(req.getPassword(), user.getPasswordHash())).thenReturn(true);
    when(jwtUtil.generateToken(user.getId(), user.getEmail())).thenReturn("jwt-token");

    // Act
    AuthResponseDto result = authService.login(req);

    // Assert
    assertNotNull(result);
    assertEquals("jwt-token", result.getToken());
  }

  @Test
  void login_ShouldThrowUserNotFound_WhenEmailDoesNotExist() {
    // Arrange
    LoginRequestDto req = new LoginRequestDto("unknown@test.com", "pass");
    when(userRepository.findByEmail(req.getEmail())).thenReturn(Optional.empty());

    // Act & Assert
    assertThrows(UserNotFoundException.class, () -> authService.login(req));
  }

  @Test
  void login_ShouldThrowInvalidCredentials_WhenPasswordDoesNotMatch() {
    // Arrange
    LoginRequestDto req = new LoginRequestDto("user@test.com", "wrongPass");
    User user = User.builder().email("user@test.com").passwordHash("encodedPassword").build();

    when(userRepository.findByEmail(req.getEmail())).thenReturn(Optional.of(user));
    when(passwordEncoder.matches(req.getPassword(), user.getPasswordHash())).thenReturn(false);

    // Act & Assert
    assertThrows(InvalidCredentialsException.class, () -> authService.login(req));
  }
}
