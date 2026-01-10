package com.taskmanager.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.dtos.UpdatePasswordDto;
import com.taskmanager.dtos.UpdateUserInfoDto;
import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.exceptions.EmailAlreadyExistsException;
import com.taskmanager.exceptions.ForbiddenException;
import com.taskmanager.exceptions.InvalidCredentialsException;
import com.taskmanager.exceptions.UserNotFoundException;
import com.taskmanager.mapper.UserMapper;
import com.taskmanager.model.User;
import com.taskmanager.repository.UserRepository;
import com.taskmanager.utils.context.UserContextHolder;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
public class UserServiceImpUnitTest {
  @Mock private UserRepository userRepository;
  @Mock private UserMapper userMapper;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private FileStorageService fileStorageService;
  @InjectMocks private UserServiceImp userService;

  private User user;
  private UserRequestDto userRequestDto;
  private UserResponseDto userResponseDto;
  private Pageable pageable;
  
  // Static mock for UserContextHolder
  private MockedStatic<UserContextHolder> userContextHolderMock;

  @BeforeEach
  void setUp() {
    // Initialize Static Mock
    userContextHolderMock = mockStatic(UserContextHolder.class);
    
    user =
        User.builder()
            .id(1L)
            .firstName("test")
            .lastName("user")
            .email("testuser@gmail.com")
            .passwordHash("Test@1234")
            .build();
    userResponseDto =
        UserResponseDto.builder()
            .id(1L)
            .firstName("test")
            .lastName("user")
            .email("testuser@gmail.com")
            .build();
    userRequestDto =
        UserRequestDto.builder()
            .firstName("test")
            .lastName("user")
            .email("testuser@gmail.com")
            .passwordHash("Test@1234")
            .build();
    pageable = PageRequest.of(0, 10);
  }

  @AfterEach
  void tearDown() {
    // Close the static mock after every test to prevent leaks
    userContextHolderMock.close();
  }

  @Test
  void getAllUsers_ShouldReturnPageOfUser_WhenUsersExist() {
    // Arrange
    List<User> users = Arrays.asList(user);
    Page<User> userPage = new PageImpl<>(users, pageable, users.size());

    when(userRepository.findAll(pageable)).thenReturn(userPage);
    when(userMapper.toResponseDto(user)).thenReturn(userResponseDto);

    // act
    Page<UserResponseDto> result = userService.getAllUsers(pageable);

    // assert
    assertNotNull(result);
    assertEquals(1, result.getTotalElements());
    assertEquals(1, result.getContent().size());
    assertEquals(userResponseDto, result.getContent().get(0));
    verify(userRepository, times(1)).findAll(pageable);
  }

  @Test
  void getAllUsers_shouldReturnFixedPageSize() {
    // Arrange
    List<User> users = Arrays.asList(user);
    Pageable requestedPageable = PageRequest.of(0, 5);
    Pageable fixedPageable = PageRequest.of(0, 10);

    Page<User> userPage = new PageImpl<>(users, fixedPageable, users.size());

    when(userRepository.findAll(fixedPageable)).thenReturn(userPage);
    when(userMapper.toResponseDto(user)).thenReturn(userResponseDto);

    // Act
    Page<UserResponseDto> result = userService.getAllUsers(requestedPageable);

    // Assert
    assertNotNull(result, "Result should not be null");
    assertNotNull(result.getContent(), "Content should not be null");
    assertFalse(result.getContent().isEmpty(), "Content should not be empty");
    assertNotNull(result.getContent().get(0), "First user should not be null");
    assertEquals(result.getContent().size(), 1);
    assertEquals(result.getPageable().getPageSize(), 10);
    assertEquals(result.getContent().get(0).getFirstName(), "test");

    verify(userRepository, times(1)).findAll(fixedPageable);
  }

  // Unit tests for getUserById method
  @Test
  void getUserById_ShouldReturnUserResponseDto_WhenUserExists() {
    // Arrange
    Long userId = 1L;

    when(userRepository.findById(userId)).thenReturn(java.util.Optional.ofNullable(user));
    when(userMapper.toResponseDto(user)).thenReturn(userResponseDto);

    // act
    UserResponseDto result = userService.getUserById(userId);

    // assert
    assertNotNull(result);
    assertEquals(1L, result.getId());
    assertEquals("test", result.getFirstName());
    verify(userRepository, times(1)).findById(userId);
  }

  @Test
  void getUserById_ShouldThrowException_WhenUserDoesNotExist() {
    // Arrange
    Long userId = 2L;

    when(userRepository.findById(userId)).thenReturn(Optional.empty());

    // act & assert
    assertThrows(UserNotFoundException.class, () -> userService.getUserById(userId));
    verify(userRepository, times(1)).findById(userId);
  }

  @Test
  void getUserById_ShouldThrowException_WhenIdIsNull() {
    // Arrange
    Long userId = null;

    // act & assert
    assertThrows(IllegalArgumentException.class, () -> userService.getUserById(userId));
  }

  // unit test for deleteUser
  @Test
  void deleteUser_ShouldDeleteUser_WhenUserExists() {
    // Arrange
    Long userId = 1L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);

    when(userRepository.findById(userId)).thenReturn(Optional.ofNullable(user));
    doNothing().when(userRepository).delete(user);

    // act
    userService.deleteUser(userId);

    // assert
    verify(userRepository, times(1)).findById(userId);
    verify(userRepository, times(1)).delete(user);
  }

  @Test
  void deleteUser_ShouldThrowException_WhenUserDoesNotExist() {
    // Arrange
    Long userId = 999L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    when(userRepository.findById(userId)).thenReturn(Optional.empty());

    // Act & Assert
    assertThrows(
        UserNotFoundException.class,
        () -> {
          userService.deleteUser(userId);
        });
    verify(userRepository, times(1)).findById(userId);
    verify(userRepository, never()).delete(any(User.class));
  }

  @Test
  void deleteUser_ShouldThrowException_WhenIdIsNull() {
    // Act & Assert
    assertThrows(
        IllegalArgumentException.class,
        () -> {
          userService.deleteUser(null);
        });
    verify(userRepository, never()).delete(any(User.class));
  }

  @Test
  void deleteUser_ShouldNotThrowException_WhenDeleteIsSuccessful() {
    // Arrange
    Long userId = 1L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    when(userRepository.findById(userId)).thenReturn(Optional.of(user));
    doNothing().when(userRepository).delete(user);

    // Act & Assert
    assertDoesNotThrow(() -> userService.deleteUser(userId));
    verify(userRepository, times(1)).delete(user);
  }

  @Test
  void deleteUser_ShouldThrowForbiddenException_WhenDeletingAnotherUser() {
    // Arrange - User 1 tries to delete User 2
    Long currentUserId = 1L;
    Long targetUserId = 2L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(currentUserId);

    // Act & Assert
    assertThrows(
        ForbiddenException.class,
        () -> {
          userService.deleteUser(targetUserId);
        });
    verify(userRepository, never()).findById(anyLong());
    verify(userRepository, never()).delete(any(User.class));
  }

  // ========== Update User Info Tests ==========

  @Test
  void updateUserInfo_ShouldUpdateAllFields_WhenAllFieldsProvided() {
    // Arrange
    Long userId = 1L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    UpdateUserInfoDto updateDto = UpdateUserInfoDto.builder()
        .firstName("Updated")
        .lastName("Name")
        .email("updated@test.com")
        .build();
    
    User existingUser = User.builder()
        .id(userId)
        .firstName("Old")
        .lastName("User")
        .email("old@test.com")
        .build();
    
    UserResponseDto expectedResponse = UserResponseDto.builder()
        .id(userId)
        .firstName("Updated")
        .lastName("Name")
        .email("updated@test.com")
        .build();
    
    when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
    when(userRepository.existsByEmail("updated@test.com")).thenReturn(false);
    when(userRepository.save(any(User.class))).thenReturn(existingUser);
    when(userMapper.toResponseDto(any(User.class))).thenReturn(expectedResponse);
    
    // Act
    UserResponseDto result = userService.updateUserInfo(userId, updateDto);
    
    // Assert
    assertNotNull(result);
    assertEquals("Updated", result.getFirstName());
    assertEquals("Name", result.getLastName());
    assertEquals("updated@test.com", result.getEmail());
    verify(userRepository).save(any(User.class));
  }

  @Test
  void updateUserInfo_ShouldUpdateOnlyFirstName_WhenOnlyFirstNameProvided() {
    // Arrange
    Long userId = 1L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    UpdateUserInfoDto updateDto = UpdateUserInfoDto.builder()
        .firstName("NewFirstName")
        .build();
    
    User existingUser = User.builder()
        .id(userId)
        .firstName("Old")
        .lastName("User")
        .email("old@test.com")
        .build();
    
    when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
    when(userRepository.save(any(User.class))).thenReturn(existingUser);
    when(userMapper.toResponseDto(any(User.class))).thenReturn(
        UserResponseDto.builder()
            .id(userId)
            .firstName("NewFirstName")
            .lastName("User")
            .email("old@test.com")
            .build()
    );
    
    // Act
    UserResponseDto result = userService.updateUserInfo(userId, updateDto);
    
    // Assert
    assertEquals("NewFirstName", result.getFirstName());
    assertEquals("User", result.getLastName());
  }

  @Test
  void updateUserInfo_ShouldThrowForbiddenException_WhenUpdatingAnotherUser() {
    // Arrange
    Long currentUserId = 1L;
    Long targetUserId = 2L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(currentUserId);
    
    UpdateUserInfoDto updateDto = UpdateUserInfoDto.builder()
        .firstName("Hacker")
        .build();
    
    // Act & Assert
    assertThrows(ForbiddenException.class, () -> userService.updateUserInfo(targetUserId, updateDto));
    verify(userRepository, never()).findById(anyLong());
    verify(userRepository, never()).save(any(User.class));
  }

  @Test
  void updateUserInfo_ShouldThrowUserNotFoundException_WhenUserDoesNotExist() {
    // Arrange
    Long userId = 999L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    UpdateUserInfoDto updateDto = UpdateUserInfoDto.builder()
        .firstName("Test")
        .build();
    
    when(userRepository.findById(userId)).thenReturn(Optional.empty());
    
    // Act & Assert
    assertThrows(UserNotFoundException.class, () -> userService.updateUserInfo(userId, updateDto));
  }

  @Test
  void updateUserInfo_ShouldThrowEmailAlreadyExistsException_WhenEmailTaken() {
    // Arrange
    Long userId = 1L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    UpdateUserInfoDto updateDto = UpdateUserInfoDto.builder()
        .email("taken@test.com")
        .build();
    
    User existingUser = User.builder()
        .id(userId)
        .email("original@test.com")
        .build();
    
    when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
    when(userRepository.existsByEmail("taken@test.com")).thenReturn(true);
    
    // Act & Assert
    assertThrows(EmailAlreadyExistsException.class, () -> userService.updateUserInfo(userId, updateDto));
    verify(userRepository, never()).save(any(User.class));
  }

  @Test
  void updateUserInfo_ShouldNotCheckEmailExists_WhenEmailIsSame() {
    // Arrange
    Long userId = 1L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    UpdateUserInfoDto updateDto = UpdateUserInfoDto.builder()
        .email("same@test.com")
        .build();
    
    User existingUser = User.builder()
        .id(userId)
        .email("same@test.com")
        .build();
    
    when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
    when(userRepository.save(any(User.class))).thenReturn(existingUser);
    when(userMapper.toResponseDto(any(User.class))).thenReturn(
        UserResponseDto.builder().id(userId).email("same@test.com").build()
    );
    
    // Act
    UserResponseDto result = userService.updateUserInfo(userId, updateDto);
    
    // Assert
    verify(userRepository, never()).existsByEmail(anyString());
    verify(userRepository).save(any(User.class));
  }

  @Test
  void updateUserInfo_ShouldNormalizeEmail_ToLowerCase() {
    // Arrange
    Long userId = 1L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    UpdateUserInfoDto updateDto = UpdateUserInfoDto.builder()
        .email("  UPPER@TEST.COM  ")
        .build();
    
    User existingUser = User.builder()
        .id(userId)
        .email("old@test.com")
        .build();
    
    when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
    when(userRepository.existsByEmail("upper@test.com")).thenReturn(false);
    when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
    when(userMapper.toResponseDto(any(User.class))).thenReturn(
        UserResponseDto.builder().id(userId).email("upper@test.com").build()
    );
    
    // Act
    userService.updateUserInfo(userId, updateDto);
    
    // Assert
    verify(userRepository).existsByEmail("upper@test.com");
  }

  @Test
  void updateUserInfo_ShouldThrowIllegalArgumentException_WhenIdIsNull() {
    // Arrange
    UpdateUserInfoDto updateDto = UpdateUserInfoDto.builder()
        .firstName("Test")
        .build();
    
    // Act & Assert
    assertThrows(IllegalArgumentException.class, () -> userService.updateUserInfo(null, updateDto));
  }

  // ========== Update Password Tests ==========

  @Test
  void updatePassword_ShouldUpdatePassword_WhenCurrentPasswordIsCorrect() {
    // Arrange
    Long userId = 1L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    UpdatePasswordDto updateDto = UpdatePasswordDto.builder()
        .currentPassword("oldPassword")
        .newPassword("newPassword123")
        .build();
    
    User existingUser = User.builder()
        .id(userId)
        .passwordHash("encodedOldPassword")
        .build();
    
    when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
    when(passwordEncoder.matches("oldPassword", "encodedOldPassword")).thenReturn(true);
    when(passwordEncoder.encode("newPassword123")).thenReturn("encodedNewPassword");
    when(userRepository.save(any(User.class))).thenReturn(existingUser);
    
    // Act
    assertDoesNotThrow(() -> userService.updatePassword(userId, updateDto));
    
    // Assert
    verify(passwordEncoder).matches("oldPassword", "encodedOldPassword");
    verify(passwordEncoder).encode("newPassword123");
    verify(userRepository).save(any(User.class));
  }

  @Test
  void updatePassword_ShouldThrowForbiddenException_WhenUpdatingAnotherUsersPassword() {
    // Arrange
    Long currentUserId = 1L;
    Long targetUserId = 2L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(currentUserId);
    
    UpdatePasswordDto updateDto = UpdatePasswordDto.builder()
        .currentPassword("password")
        .newPassword("newPassword")
        .build();
    
    // Act & Assert
    assertThrows(ForbiddenException.class, () -> userService.updatePassword(targetUserId, updateDto));
    verify(userRepository, never()).findById(anyLong());
  }

  @Test
  void updatePassword_ShouldThrowInvalidCredentialsException_WhenCurrentPasswordWrong() {
    // Arrange
    Long userId = 1L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    UpdatePasswordDto updateDto = UpdatePasswordDto.builder()
        .currentPassword("wrongPassword")
        .newPassword("newPassword")
        .build();
    
    User existingUser = User.builder()
        .id(userId)
        .passwordHash("encodedCorrectPassword")
        .build();
    
    when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
    when(passwordEncoder.matches("wrongPassword", "encodedCorrectPassword")).thenReturn(false);
    
    // Act & Assert
    assertThrows(InvalidCredentialsException.class, () -> userService.updatePassword(userId, updateDto));
    verify(userRepository, never()).save(any(User.class));
  }

  @Test
  void updatePassword_ShouldThrowUserNotFoundException_WhenUserDoesNotExist() {
    // Arrange
    Long userId = 999L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    UpdatePasswordDto updateDto = UpdatePasswordDto.builder()
        .currentPassword("password")
        .newPassword("newPassword")
        .build();
    
    when(userRepository.findById(userId)).thenReturn(Optional.empty());
    
    // Act & Assert
    assertThrows(UserNotFoundException.class, () -> userService.updatePassword(userId, updateDto));
  }

  @Test
  void updatePassword_ShouldThrowIllegalArgumentException_WhenIdIsNull() {
    // Arrange
    UpdatePasswordDto updateDto = UpdatePasswordDto.builder()
        .currentPassword("password")
        .newPassword("newPassword")
        .build();
    
    // Act & Assert
    assertThrows(IllegalArgumentException.class, () -> userService.updatePassword(null, updateDto));
  }

  // ==================== Profile Picture Tests ====================

  @Test
  void uploadProfilePicture_ShouldUploadSuccessfully_WhenUserHasNoExistingPicture() {
    // Arrange
    Long userId = 1L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    User existingUser = User.builder()
        .id(userId)
        .firstName("John")
        .lastName("Doe")
        .email("john@example.com")
        .profilePictureUrl(null)
        .build();
    
    User savedUser = User.builder()
        .id(userId)
        .firstName("John")
        .lastName("Doe")
        .email("john@example.com")
        .profilePictureUrl("users/1/abc123.jpg")
        .build();
    
    UserResponseDto expectedResponse = UserResponseDto.builder()
        .id(userId)
        .firstName("John")
        .lastName("Doe")
        .email("john@example.com")
        .profilePictureUrl("users/1/abc123.jpg")
        .build();
    
    MockMultipartFile file = new MockMultipartFile(
        "file", "test.jpg", "image/jpeg", "test image content".getBytes());
    
    when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
    when(fileStorageService.storeFile(file, userId)).thenReturn("users/1/abc123.jpg");
    when(userRepository.save(any(User.class))).thenReturn(savedUser);
    when(userMapper.toResponseDto(savedUser)).thenReturn(expectedResponse);
    
    // Act
    UserResponseDto result = userService.uploadProfilePicture(file);
    
    // Assert
    assertNotNull(result);
    assertEquals("users/1/abc123.jpg", result.getProfilePictureUrl());
    verify(fileStorageService, never()).deleteFile(anyString());
    verify(fileStorageService).storeFile(file, userId);
    verify(userRepository).save(any(User.class));
  }

  @Test
  void uploadProfilePicture_ShouldDeleteOldAndUploadNew_WhenUserHasExistingPicture() {
    // Arrange
    Long userId = 1L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    String oldPictureUrl = "users/1/old-picture.jpg";
    User existingUser = User.builder()
        .id(userId)
        .firstName("John")
        .lastName("Doe")
        .email("john@example.com")
        .profilePictureUrl(oldPictureUrl)
        .build();
    
    User savedUser = User.builder()
        .id(userId)
        .firstName("John")
        .lastName("Doe")
        .email("john@example.com")
        .profilePictureUrl("users/1/new-picture.jpg")
        .build();
    
    UserResponseDto expectedResponse = UserResponseDto.builder()
        .id(userId)
        .firstName("John")
        .lastName("Doe")
        .email("john@example.com")
        .profilePictureUrl("users/1/new-picture.jpg")
        .build();
    
    MockMultipartFile file = new MockMultipartFile(
        "file", "new-test.jpg", "image/jpeg", "new test image content".getBytes());
    
    when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
    when(fileStorageService.deleteFile(oldPictureUrl)).thenReturn(true);
    when(fileStorageService.storeFile(file, userId)).thenReturn("users/1/new-picture.jpg");
    when(userRepository.save(any(User.class))).thenReturn(savedUser);
    when(userMapper.toResponseDto(savedUser)).thenReturn(expectedResponse);
    
    // Act
    UserResponseDto result = userService.uploadProfilePicture(file);
    
    // Assert
    assertNotNull(result);
    assertEquals("users/1/new-picture.jpg", result.getProfilePictureUrl());
    verify(fileStorageService).deleteFile(oldPictureUrl);
    verify(fileStorageService).storeFile(file, userId);
    verify(userRepository).save(any(User.class));
  }

  @Test
  void uploadProfilePicture_ShouldThrowForbiddenException_WhenUserNotAuthenticated() {
    // Arrange
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(null);
    
    MockMultipartFile file = new MockMultipartFile(
        "file", "test.jpg", "image/jpeg", "test image content".getBytes());
    
    // Act & Assert
    assertThrows(ForbiddenException.class, () -> userService.uploadProfilePicture(file));
    verify(userRepository, never()).findById(anyLong());
    verify(fileStorageService, never()).storeFile(any(), anyLong());
  }

  @Test
  void uploadProfilePicture_ShouldThrowUserNotFoundException_WhenUserDoesNotExist() {
    // Arrange
    Long userId = 999L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    MockMultipartFile file = new MockMultipartFile(
        "file", "test.jpg", "image/jpeg", "test image content".getBytes());
    
    when(userRepository.findById(userId)).thenReturn(Optional.empty());
    
    // Act & Assert
    assertThrows(UserNotFoundException.class, () -> userService.uploadProfilePicture(file));
    verify(fileStorageService, never()).storeFile(any(), anyLong());
  }

  @Test
  void deleteProfilePicture_ShouldDeleteSuccessfully_WhenUserHasPicture() {
    // Arrange
    Long userId = 1L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    String pictureUrl = "users/1/picture.jpg";
    User existingUser = User.builder()
        .id(userId)
        .firstName("John")
        .lastName("Doe")
        .email("john@example.com")
        .profilePictureUrl(pictureUrl)
        .build();
    
    when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
    when(fileStorageService.deleteFile(pictureUrl)).thenReturn(true);
    when(userRepository.save(any(User.class))).thenReturn(existingUser);
    
    // Act
    assertDoesNotThrow(() -> userService.deleteProfilePicture());
    
    // Assert
    verify(fileStorageService).deleteFile(pictureUrl);
    verify(userRepository).save(any(User.class));
  }

  @Test
  void deleteProfilePicture_ShouldDoNothing_WhenUserHasNoPicture() {
    // Arrange
    Long userId = 1L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    User existingUser = User.builder()
        .id(userId)
        .firstName("John")
        .lastName("Doe")
        .email("john@example.com")
        .profilePictureUrl(null)
        .build();
    
    when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));
    
    // Act
    assertDoesNotThrow(() -> userService.deleteProfilePicture());
    
    // Assert
    verify(fileStorageService, never()).deleteFile(anyString());
    verify(userRepository, never()).save(any(User.class));
  }

  @Test
  void deleteProfilePicture_ShouldThrowForbiddenException_WhenUserNotAuthenticated() {
    // Arrange
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(null);
    
    // Act & Assert
    assertThrows(ForbiddenException.class, () -> userService.deleteProfilePicture());
    verify(userRepository, never()).findById(anyLong());
    verify(fileStorageService, never()).deleteFile(anyString());
  }

  @Test
  void deleteProfilePicture_ShouldThrowUserNotFoundException_WhenUserDoesNotExist() {
    // Arrange
    Long userId = 999L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(userId);
    
    when(userRepository.findById(userId)).thenReturn(Optional.empty());
    
    // Act & Assert
    assertThrows(UserNotFoundException.class, () -> userService.deleteProfilePicture());
    verify(fileStorageService, never()).deleteFile(anyString());
  }
}
