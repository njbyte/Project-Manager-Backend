package com.taskmanager.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import com.taskmanager.dtos.AuthResponseDto;
import com.taskmanager.dtos.ForgotPasswordRequestDto;
import com.taskmanager.dtos.LoginRequestDto;
import com.taskmanager.dtos.ResetPasswordRequestDto;
import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.exceptions.EmailAlreadyExistsException;
import com.taskmanager.exceptions.InvalidCredentialsException;
import com.taskmanager.exceptions.InvalidTokenException;
import com.taskmanager.exceptions.UserNotFoundException;
import com.taskmanager.mapper.UserMapper;
import com.taskmanager.messaging.UserEventPublisher;
import com.taskmanager.model.EmailVerificationToken;
import com.taskmanager.model.PasswordResetToken;
import com.taskmanager.model.User;
import com.taskmanager.repository.EmailVerificationTokenRepository;
import com.taskmanager.repository.PasswordResetTokenRepository;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.util.JwtUtil;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

  @Mock private UserRepository userRepository;
  @Mock private PasswordResetTokenRepository passwordResetTokenRepository;
  @Mock private EmailVerificationTokenRepository emailVerificationTokenRepository;
  @Mock private UserMapper userMapper;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private JwtUtil jwtUtil;
  @Mock private UserEventPublisher userEventPublisher;

  @InjectMocks private AuthServiceImpl authService;

  @Test
  void createUser_ShouldSaveUser_WhenEmailIsUnique() {
    // Arrange
    ReflectionTestUtils.setField(authService, "emailVerificationTokenExpirationMinutes", 1440);
    ReflectionTestUtils.setField(authService, "emailVerificationUrl", "http://localhost:8080/api/v1/auth/verify-email");
    
    UserRequestDto req =
        UserRequestDto.builder().email("test@test.com").passwordHash("rawPass").build();
    User mappedUser = new User();
    User savedUser = new User();
    savedUser.setId(1L);
    savedUser.setEmail("test@test.com");

    when(userRepository.existsByEmail(req.getEmail())).thenReturn(false);
    when(userMapper.toUser(req)).thenReturn(mappedUser);
    when(passwordEncoder.encode("rawPass")).thenReturn("encodedPass");
    when(userRepository.save(mappedUser)).thenReturn(savedUser);
    when(emailVerificationTokenRepository.save(any(EmailVerificationToken.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    when(userMapper.toResponseDto(savedUser)).thenReturn(UserResponseDto.builder().id(1L).build());

    // Act
    UserResponseDto result = authService.createUser(req);

    // Assert
    verify(passwordEncoder).encode("rawPass");
    verify(userRepository).save(mappedUser);
    verify(emailVerificationTokenRepository).save(any(EmailVerificationToken.class));
    verify(userEventPublisher).publish(any());
    assertEquals("encodedPass", mappedUser.getPasswordHash());
    assertEquals(false, mappedUser.getEmailVerified());
    // Temporary: verification token should be included in response
    assertNotNull(result.getVerificationToken());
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
        User.builder().id(1L).email("user@test.com").passwordHash("encodedPassword").emailVerified(true).build();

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

  // ========== Forgot Password Tests ==========

  @Test
  void forgotPassword_ShouldCreateTokenAndPublishEvent_WhenEmailExists() {
    // Arrange
    ReflectionTestUtils.setField(authService, "tokenExpirationMinutes", 30);
    ReflectionTestUtils.setField(authService, "frontendResetUrl", "http://localhost:5173/reset-password");
    
    ForgotPasswordRequestDto req = new ForgotPasswordRequestDto("user@test.com");
    User user = User.builder().id(1L).email("user@test.com").firstName("John").build();
    
    when(userRepository.findByEmail(req.getEmail())).thenReturn(Optional.of(user));
    when(passwordResetTokenRepository.save(any(PasswordResetToken.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    
    // Act
    authService.forgotPassword(req);
    
    // Assert
    verify(passwordResetTokenRepository).invalidateAllTokensForUser(user.getId());
    verify(passwordResetTokenRepository).save(any(PasswordResetToken.class));
    verify(userEventPublisher).publish(any());
  }

  @Test
  void forgotPassword_ShouldNotThrow_WhenEmailDoesNotExist() {
    // Arrange - This tests the anti-enumeration behavior
    ForgotPasswordRequestDto req = new ForgotPasswordRequestDto("nonexistent@test.com");
    when(userRepository.findByEmail(req.getEmail())).thenReturn(Optional.empty());
    
    // Act & Assert - Should not throw, to prevent email enumeration
    assertDoesNotThrow(() -> authService.forgotPassword(req));
    
    verify(passwordResetTokenRepository, never()).save(any());
    verify(userEventPublisher, never()).publish(any());
  }

  @Test
  void forgotPassword_ShouldNormalizeEmail_ToLowerCase() {
    // Arrange
    ReflectionTestUtils.setField(authService, "tokenExpirationMinutes", 30);
    ReflectionTestUtils.setField(authService, "frontendResetUrl", "http://localhost:5173/reset-password");
    
    ForgotPasswordRequestDto req = new ForgotPasswordRequestDto("USER@TEST.COM");
    User user = User.builder().id(1L).email("user@test.com").firstName("John").build();
    
    when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
    when(passwordResetTokenRepository.save(any(PasswordResetToken.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    
    // Act
    authService.forgotPassword(req);
    
    // Assert
    verify(userRepository).findByEmail("user@test.com");
  }

  // ========== Reset Password Tests ==========

  @Test
  void resetPassword_ShouldUpdatePassword_WhenTokenIsValid() {
    // Arrange
    String token = "valid-token";
    ResetPasswordRequestDto req = new ResetPasswordRequestDto("newPassword123");
    User user = User.builder().id(1L).email("user@test.com").build();
    PasswordResetToken resetToken = PasswordResetToken.builder()
        .id(1L)
        .user(user)
        .tokenHash(anyValidTokenHash())
        .expiresAt(LocalDateTime.now().plusMinutes(30))
        .used(false)
        .build();
    
    when(passwordResetTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(resetToken));
    when(passwordEncoder.encode("newPassword123")).thenReturn("encodedNewPassword");
    
    // Act
    authService.resetPassword(token, req);
    
    // Assert
    verify(userRepository).save(user);
    verify(passwordResetTokenRepository).save(resetToken);
    verify(passwordResetTokenRepository).invalidateAllTokensForUser(user.getId());
    assertEquals("encodedNewPassword", user.getPasswordHash());
    assertTrue(resetToken.getUsed());
  }

  @Test
  void resetPassword_ShouldThrowInvalidTokenException_WhenTokenNotFound() {
    // Arrange
    String token = "invalid-token";
    ResetPasswordRequestDto req = new ResetPasswordRequestDto("newPassword123");
    when(passwordResetTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());
    
    // Act & Assert
    assertThrows(InvalidTokenException.class, () -> authService.resetPassword(token, req));
    
    verify(userRepository, never()).save(any());
  }

  @Test
  void resetPassword_ShouldThrowInvalidTokenException_WhenTokenIsExpired() {
    // Arrange
    String token = "expired-token";
    ResetPasswordRequestDto req = new ResetPasswordRequestDto("newPassword123");
    User user = User.builder().id(1L).email("user@test.com").build();
    PasswordResetToken resetToken = PasswordResetToken.builder()
        .id(1L)
        .user(user)
        .tokenHash(anyValidTokenHash())
        .expiresAt(LocalDateTime.now().minusMinutes(1)) // Expired
        .used(false)
        .build();
    
    when(passwordResetTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(resetToken));
    
    // Act & Assert
    assertThrows(InvalidTokenException.class, () -> authService.resetPassword(token, req));
    
    verify(userRepository, never()).save(any());
  }

  @Test
  void resetPassword_ShouldThrowInvalidTokenException_WhenTokenAlreadyUsed() {
    // Arrange
    String token = "used-token";
    ResetPasswordRequestDto req = new ResetPasswordRequestDto("newPassword123");
    User user = User.builder().id(1L).email("user@test.com").build();
    PasswordResetToken resetToken = PasswordResetToken.builder()
        .id(1L)
        .user(user)
        .tokenHash(anyValidTokenHash())
        .expiresAt(LocalDateTime.now().plusMinutes(30))
        .used(true) // Already used
        .build();
    
    when(passwordResetTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(resetToken));
    
    // Act & Assert
    assertThrows(InvalidTokenException.class, () -> authService.resetPassword(token, req));
    
    verify(userRepository, never()).save(any());
  }

  // ========== Email Verification Tests ==========

  @Test
  void login_ShouldThrowEmailNotVerifiedException_WhenEmailNotVerified() {
    // Arrange
    LoginRequestDto req = new LoginRequestDto("user@test.com", "password123");
    User user = User.builder()
        .id(1L)
        .email("user@test.com")
        .passwordHash("encodedPassword")
        .emailVerified(false)
        .build();

    when(userRepository.findByEmail(req.getEmail())).thenReturn(Optional.of(user));
    when(passwordEncoder.matches(req.getPassword(), user.getPasswordHash())).thenReturn(true);

    // Act & Assert
    com.taskmanager.exceptions.EmailNotVerifiedException exception = assertThrows(
        com.taskmanager.exceptions.EmailNotVerifiedException.class,
        () -> authService.login(req)
    );
    assertEquals("Please verify your email before logging in", exception.getMessage());
  }

  @Test
  void verifyEmail_ShouldMarkEmailAsVerified_WhenTokenIsValid() {
    // Arrange
    String plainToken = "valid-verification-token";
    User user = User.builder()
        .id(1L)
        .email("user@test.com")
        .emailVerified(false)
        .build();
    EmailVerificationToken token = EmailVerificationToken.builder()
        .id(1L)
        .user(user)
        .tokenHash(anyValidTokenHash())
        .expiresAt(LocalDateTime.now().plusMinutes(30))
        .used(false)
        .build();

    when(emailVerificationTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token));

    // Act
    authService.verifyEmail(plainToken);

    // Assert
    verify(userRepository).save(user);
    verify(emailVerificationTokenRepository).save(token);
    verify(emailVerificationTokenRepository).invalidateAllTokensForUser(user.getId());
    assertTrue(user.getEmailVerified());
    assertTrue(token.getUsed());
  }

  @Test
  void verifyEmail_ShouldThrowInvalidTokenException_WhenTokenNotFound() {
    // Arrange
    String plainToken = "invalid-token";
    when(emailVerificationTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

    // Act & Assert
    assertThrows(InvalidTokenException.class, () -> authService.verifyEmail(plainToken));

    verify(userRepository, never()).save(any());
  }

  @Test
  void verifyEmail_ShouldThrowInvalidTokenException_WhenTokenIsExpired() {
    // Arrange
    String plainToken = "expired-token";
    User user = User.builder()
        .id(1L)
        .email("user@test.com")
        .emailVerified(false)
        .build();
    EmailVerificationToken token = EmailVerificationToken.builder()
        .id(1L)
        .user(user)
        .tokenHash(anyValidTokenHash())
        .expiresAt(LocalDateTime.now().minusMinutes(1)) // Expired
        .used(false)
        .build();

    when(emailVerificationTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token));

    // Act & Assert
    assertThrows(InvalidTokenException.class, () -> authService.verifyEmail(plainToken));

    verify(userRepository, never()).save(any());
  }

  @Test
  void verifyEmail_ShouldThrowInvalidTokenException_WhenTokenAlreadyUsed() {
    // Arrange
    String plainToken = "used-token";
    User user = User.builder()
        .id(1L)
        .email("user@test.com")
        .emailVerified(false)
        .build();
    EmailVerificationToken token = EmailVerificationToken.builder()
        .id(1L)
        .user(user)
        .tokenHash(anyValidTokenHash())
        .expiresAt(LocalDateTime.now().plusMinutes(30))
        .used(true) // Already used
        .build();

    when(emailVerificationTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token));

    // Act & Assert
    assertThrows(InvalidTokenException.class, () -> authService.verifyEmail(plainToken));

    verify(userRepository, never()).save(any());
  }

  private String anyValidTokenHash() {
    return "0".repeat(64); // Valid SHA-256 hash length
  }
}
