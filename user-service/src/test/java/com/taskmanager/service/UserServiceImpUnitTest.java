package com.taskmanager.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.exceptions.EmailAlreadyExistsException;
import com.taskmanager.exceptions.UserNotFoundException;
import com.taskmanager.mapper.UserMapper;
import com.taskmanager.model.User;
import com.taskmanager.repository.UserRepository;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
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

  @BeforeEach
  void setUp() {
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

  // unit test for createUser
  @Test
  void createUser_ShouldReturnUserResponseDto_WhenValidDataProvided() {
    // Arrange
    when(userMapper.toUser(userRequestDto)).thenReturn(user);
    when(userRepository.existsByEmail(user.getEmail())).thenReturn(false);
    when(userRepository.save(user)).thenReturn(user);
    when(userMapper.toResponseDto(user)).thenReturn(userResponseDto);

    // act
    UserResponseDto result = userService.createUser(userRequestDto);

    // assert
    assertNotNull(result);
    assertEquals("test", result.getFirstName());
    verify(userRepository, times(1)).save(user);
    verify(userRepository, times(1)).existsByEmail(user.getEmail());
  }

  @Test
  void createUser_ShouldThrowException_WhenUserRequestDtoIsNull() {
    // Arrange
    UserRequestDto userRequestDto = null;

    // act & assert
    assertThrows(IllegalArgumentException.class, () -> userService.createUser(userRequestDto));
  }

  @Test
  void createUser_ShouldThrowException_WhenEmailAlreadyExists() {
    // Arrange
    when(userRepository.existsByEmail(userRequestDto.getEmail())).thenReturn(true);

    // Act & Assert
    assertThrows(
        EmailAlreadyExistsException.class,
        () -> {
          userService.createUser(userRequestDto);
        });

    verify(userRepository, never()).save(any(User.class));
  }

  // unit test for deleteUser
  @Test
  void deleteUser_ShouldDeleteUser_WhenUserExists() {
    // Arrange
    Long userId = 1L;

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
    when(userRepository.findById(anyLong())).thenReturn(Optional.empty());

    // Act & Assert
    assertThrows(
        UserNotFoundException.class,
        () -> {
          userService.deleteUser(999L);
        });
    verify(userRepository, times(1)).findById(999L);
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
    when(userRepository.findById(1L)).thenReturn(Optional.of(user));
    doNothing().when(userRepository).delete(user);

    // Act & Assert
    assertDoesNotThrow(() -> userService.deleteUser(1L));
    verify(userRepository, times(1)).delete(user);
  }
}
