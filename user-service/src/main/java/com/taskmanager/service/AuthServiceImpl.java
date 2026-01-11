package com.taskmanager.service;

import com.taskmanager.dtos.AuthResponseDto;
import com.taskmanager.dtos.ForgotPasswordRequestDto;
import com.taskmanager.dtos.LoginRequestDto;
import com.taskmanager.dtos.ResetPasswordRequestDto;
import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.events.NotificationEventV1.Audience;
import com.taskmanager.events.NotificationEventV1.Delivery;
import com.taskmanager.events.NotificationEventV1.Entities;
import com.taskmanager.events.NotificationEventV1.Producer;
import com.taskmanager.events.NotificationEventV1.Channel;
import com.taskmanager.events.NotificationEventV1.Priority;
import com.taskmanager.events.enums.NotificationType;
import com.taskmanager.exceptions.EmailAlreadyExistsException;
import com.taskmanager.exceptions.EmailNotVerifiedException;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

  private final UserRepository userRepository;
  private final PasswordResetTokenRepository passwordResetTokenRepository;
  private final EmailVerificationTokenRepository emailVerificationTokenRepository;
  private final UserMapper userMapper;
  private final PasswordEncoder passwordEncoder;
  private final JwtUtil jwtUtil;
  private final UserEventPublisher userEventPublisher;

  @Value("${app.password-reset.token-expiration-minutes:30}")
  private int tokenExpirationMinutes;

  @Value("${app.password-reset.frontend-url:http://localhost:3000/reset-password}")
  private String frontendResetUrl;

  @Value("${app.email-verification.token-expiration-minutes:1440}")
  private int emailVerificationTokenExpirationMinutes;

  @Value("${app.email-verification.frontend-url:http://localhost:8080/api/v1/auth/verify-email}")
  private String emailVerificationUrl;

  private static final SecureRandom SECURE_RANDOM = new SecureRandom();
  private static final int TOKEN_LENGTH = 32; // 256 bits

  @Override
  @Transactional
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
    // Set email as not verified
    user.setEmailVerified(false);

    User savedUser = userRepository.save(user);

    // Generate and save email verification token
    String plainToken = generateSecureToken();
    String tokenHash = hashToken(plainToken);

    EmailVerificationToken verificationToken = EmailVerificationToken.builder()
            .user(savedUser)
            .tokenHash(tokenHash)
            .expiresAt(LocalDateTime.now().plusMinutes(emailVerificationTokenExpirationMinutes))
            .used(false)
            .build();
    
    emailVerificationTokenRepository.save(verificationToken);

    // Build verification link
    String verificationLink = emailVerificationUrl + "?token=" + plainToken;

    // Send email verification notification via Kafka
    publishEmailVerificationEvent(savedUser, verificationLink, plainToken);

    log.info("User registered and verification email sent for user: {}", savedUser.getId());

    UserResponseDto responseDto = userMapper.toResponseDto(savedUser);
    // Temporary: include verification token in response for development/testing
    responseDto.setVerificationToken(plainToken);
    return responseDto;
  }

  @Override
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

    // Check if email is verified
    if (!Boolean.TRUE.equals(user.getEmailVerified())) {
      throw new EmailNotVerifiedException("Please verify your email before logging in");
    }

    String token = jwtUtil.generateToken(user.getId(), user.getEmail());
    return AuthResponseDto.builder().token(token).userId(user.getId()).build();
  }

  @Override
  @Transactional
  public void forgotPassword(ForgotPasswordRequestDto request) {
    String normalizedEmail = request.getEmail().toLowerCase().trim();
    
    // Always return success to prevent email enumeration attacks
    User user = userRepository.findByEmail(normalizedEmail).orElse(null);
    
    if (user == null) {
      log.info("Password reset requested for non-existent email: {}", normalizedEmail);
      return; // Silently return - don't reveal if email exists
    }

    // Invalidate all existing tokens for this user
    passwordResetTokenRepository.invalidateAllTokensForUser(user.getId());

    // Generate a secure random token
    String plainToken = generateSecureToken();
    String tokenHash = hashToken(plainToken);

    // Create and save the password reset token
    PasswordResetToken resetToken = PasswordResetToken.builder()
            .user(user)
            .tokenHash(tokenHash)
            .expiresAt(LocalDateTime.now().plusMinutes(tokenExpirationMinutes))
            .used(false)
            .build();
    
    passwordResetTokenRepository.save(resetToken);

    // Build reset link
    String resetLink = frontendResetUrl + "?token=" + plainToken;

    // Send notification via Kafka
    publishPasswordResetEvent(user, resetLink, plainToken);

    log.info("Password reset token generated for user: {}", user.getId());
  }

  @Override
  @Transactional
  public void resetPassword(ResetPasswordRequestDto request) {
    String tokenHash = hashToken(request.getToken());
    
    PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new InvalidTokenException("Invalid or expired reset token"));

    if (!resetToken.isValid()) {
      throw new InvalidTokenException("Invalid or expired reset token");
    }

    // Update the user's password
    User user = resetToken.getUser();
    user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
    userRepository.save(user);

    // Mark token as used
    resetToken.setUsed(true);
    passwordResetTokenRepository.save(resetToken);

    // Invalidate all other tokens for this user
    passwordResetTokenRepository.invalidateAllTokensForUser(user.getId());

    log.info("Password reset successful for user: {}", user.getId());
  }

  /**
   * Generate a cryptographically secure random token
   */
  private String generateSecureToken() {
    byte[] tokenBytes = new byte[TOKEN_LENGTH];
    SECURE_RANDOM.nextBytes(tokenBytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
  }

  /**
   * Hash the token using SHA-256
   */
  private String hashToken(String token) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
      StringBuilder hexString = new StringBuilder();
      for (byte b : hash) {
        String hex = Integer.toHexString(0xff & b);
        if (hex.length() == 1) {
          hexString.append('0');
        }
        hexString.append(hex);
      }
      return hexString.toString();
    } catch (NoSuchAlgorithmException e) {
      throw new RuntimeException("SHA-256 algorithm not available", e);
    }
  }

  /**
   * Publish password reset notification to Kafka
   */
  private void publishPasswordResetEvent(User user, String resetLink, String plainToken) {
    NotificationEventV1 event = new NotificationEventV1(
            1, // schemaVersion
            UUID.randomUUID().toString(), // eventId
            NotificationType.PASSWORD_RESET,
            Instant.now(),
            new Producer("user-service", "1.0.0"),
            UUID.randomUUID().toString(), // correlationId
            "password-reset-" + user.getId() + "-" + System.currentTimeMillis(), // idempotencyKey
            new Audience(List.of(new Audience.UserIds(List.of(user.getId())))),
            new Entities(null, null, null, user.getId()),
            Map.of(
                    "resetLink", resetLink,
                    "resetToken", plainToken,
                    "userEmail", user.getEmail(),
                    "userName", user.getFirstName() != null ? user.getFirstName() : "User",
                    "expirationMinutes", tokenExpirationMinutes
            ),
            new Delivery(List.of(Channel.EMAIL), Priority.HIGH)
    );

    userEventPublisher.publish(event);
  }

  @Override
  @Transactional
  public void verifyEmail(String token) {
    String tokenHash = hashToken(token);
    
    EmailVerificationToken verificationToken = emailVerificationTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> new InvalidTokenException("Invalid or expired verification token"));

    if (!verificationToken.isValid()) {
      throw new InvalidTokenException("Invalid or expired verification token");
    }

    // Mark user's email as verified
    User user = verificationToken.getUser();
    user.setEmailVerified(true);
    userRepository.save(user);

    // Mark token as used
    verificationToken.setUsed(true);
    emailVerificationTokenRepository.save(verificationToken);

    // Invalidate all other tokens for this user
    emailVerificationTokenRepository.invalidateAllTokensForUser(user.getId());

    log.info("Email verification successful for user: {}", user.getId());
  }

  /**
   * Publish email verification notification to Kafka
   */
  private void publishEmailVerificationEvent(User user, String verificationLink, String plainToken) {
    NotificationEventV1 event = new NotificationEventV1(
            1, // schemaVersion
            UUID.randomUUID().toString(), // eventId
            NotificationType.EMAIL_VERIFICATION,
            Instant.now(),
            new Producer("user-service", "1.0.0"),
            UUID.randomUUID().toString(), // correlationId
            "email-verification-" + user.getId() + "-" + System.currentTimeMillis(), // idempotencyKey
            new Audience(List.of(new Audience.UserIds(List.of(user.getId())))),
            new Entities(null, null, null, user.getId()),
            Map.of(
                    "verificationLink", verificationLink,
                    "verificationToken", plainToken,
                    "userEmail", user.getEmail(),
                    "userName", user.getFirstName() != null ? user.getFirstName() : "User",
                    "expirationMinutes", emailVerificationTokenExpirationMinutes
            ),
            new Delivery(List.of(Channel.EMAIL), Priority.HIGH)
    );

    userEventPublisher.publish(event);
  }
}
