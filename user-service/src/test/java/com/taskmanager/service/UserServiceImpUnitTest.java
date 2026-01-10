package com.taskmanager.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.exceptions.ForbiddenException;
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

@ExtendWith(MockitoExtension.class)
public class UserServiceImpUnitTest {
  @Mock private UserRepository userRepository;
  @Mock private UserMapper userMapper;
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
}
