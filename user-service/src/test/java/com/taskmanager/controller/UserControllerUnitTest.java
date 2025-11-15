package com.taskmanager.controller;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.exceptions.EmailAlreadyExistsException;
import com.taskmanager.exceptions.UserNotFoundException;
import com.taskmanager.service.UserServiceImp;
import java.util.Arrays;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UserController.class)
public class UserControllerUnitTest {
  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private UserServiceImp userService;

  private UserRequestDto userRequestDto;
  private UserResponseDto userResponseDto;

  @BeforeEach
  void setUp() {
    userRequestDto =
        UserRequestDto.builder()
            .firstName("test")
            .lastName("user")
            .email("test.user@example.com")
            .passwordHash("Test@1234")
            .build();

    userResponseDto =
        UserResponseDto.builder()
            .id(1L)
            .firstName("test")
            .lastName("user")
            .email("test.user@example.com")
            .build();
  }

  @Test
  void createUser_ShouldReturnCreated_WhenValidDataProvided() throws Exception {
    // Aranage
    when(userService.createUser(any(UserRequestDto.class))).thenReturn(userResponseDto);

    // Act & Assert
    mockMvc
        .perform(
            post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(userRequestDto)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id", is(1)))
        .andExpect(jsonPath("$.firstName", is("test")))
        .andExpect(jsonPath("$.lastName", is("user")))
        .andExpect(jsonPath("$.email", is("test.user@example.com")));

    verify(userService, times(1)).createUser(any(UserRequestDto.class));
  }

  @Test
  void createUser_ShouldReturnBadRequest_WhenInvalidDataProvided() throws Exception {
    UserRequestDto invalidUser =
        UserRequestDto.builder()
            .firstName("")
            .lastName("kassmi")
            .email("invalid-email")
            .passwordHash("123")
            .build();

    mockMvc
        .perform(
            post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidUser)))
        .andExpect(status().isBadRequest());

    verify(userService, never()).createUser(any(UserRequestDto.class));
  }

  @Test
  void createUser_ShouldReturnBadRequest_WhenNullRequestBody() throws Exception {
    // Act & Assert
    mockMvc
        .perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest());

    verify(userService, never()).createUser(any(UserRequestDto.class));
  }

  @Test
  void createUser_ShouldReturnConflict_WhenEmailAlreadyExists() throws Exception {
    // Arrange
    when(userService.createUser(any(UserRequestDto.class)))
        .thenThrow(new EmailAlreadyExistsException("test.user@example.com"));

    // Act & Assert
    mockMvc
        .perform(
            post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(userRequestDto)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.status", is(409)))
        .andExpect(jsonPath("$.error", is("Conflict")))
        .andExpect(
            jsonPath("$.message")
                .value(Matchers.containsString("test.user@example.com already exists")));

    verify(userService, times(1)).createUser(any(UserRequestDto.class));
  }

  // get user by id tests
  @Test
  void getUserById_ShouldReturnUser_WhenUserExists() throws Exception {
    // Arrange
    when(userService.getUserById(1L)).thenReturn(userResponseDto);

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/users/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id", is(1)))
        .andExpect(jsonPath("$.firstName", is("test")))
        .andExpect(jsonPath("$.lastName", is("user")))
        .andExpect(jsonPath("$.email", is("test.user@example.com")));

    verify(userService, times(1)).getUserById(1L);
  }

  @Test
  void getUserById_ShouldReturnNotFound_WhenUserDoesNotExist() throws Exception {
    // Arrange
    when(userService.getUserById(999L)).thenThrow(new UserNotFoundException(999L));

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/users/999"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status", is(404)))
        .andExpect(jsonPath("$.error", is("Not Found")))
        .andExpect(
            jsonPath("$.message").value(Matchers.containsString("User not found with id 999")));

    verify(userService, times(1)).getUserById(999L);
  }

  // get all users test

  @Test
  void getAllUsers_ShouldReturnPageOfUsers_WithDefaultPagination() throws Exception {
    // Arrange
    UserResponseDto userResponseDto2 =
        UserResponseDto.builder()
            .id(2L)
            .firstName("test1")
            .lastName("user1")
            .email("test1.user1@example.com")
            .build();

    List<UserResponseDto> users = Arrays.asList(userResponseDto, userResponseDto2);
    Pageable pageable = PageRequest.of(0, 10);
    Page<UserResponseDto> userPage = new PageImpl<>(users, pageable, users.size());

    when(userService.getAllUsers(any(Pageable.class))).thenReturn(userPage);

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].firstName", is("test")))
        .andExpect(jsonPath("$.content[1].firstName", is("test1")))
        .andExpect(jsonPath("$.totalElements", is(2)))
        .andExpect(jsonPath("$.size", is(10)))
        .andExpect(jsonPath("$.number", is(0)));

    verify(userService, times(1)).getAllUsers(any(Pageable.class));
  }

  @Test
  void getAllUsers_ShouldReturnEmptyPage_WhenNoUsersExist() throws Exception {
    // Arrange
    Pageable pageable = PageRequest.of(0, 10);
    Page<UserResponseDto> emptyPage = new PageImpl<>(Arrays.asList(), pageable, 0);

    when(userService.getAllUsers(any(Pageable.class))).thenReturn(emptyPage);

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalElements", is(0)));

    verify(userService, times(1)).getAllUsers(any(Pageable.class));
  }

  // delete users
  @Test
  void deleteUser_ShouldReturnNoContent_WhenUserExists() throws Exception {
    // Arrange
    doNothing().when(userService).deleteUser(1L);

    // Act & Assert
    mockMvc.perform(delete("/api/v1/users/1")).andExpect(status().isNoContent());

    verify(userService, times(1)).deleteUser(1L);
  }

  @Test
  void deleteUser_ShouldReturnNotFound_WhenUserDoesNotExist() throws Exception {
    // Arrange
    doThrow(new UserNotFoundException(999L)).when(userService).deleteUser(999L);

    // Act & Assert
    mockMvc
        .perform(delete("/api/v1/users/999"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status", is(404)))
        .andExpect(jsonPath("$.error", is("Not Found")))
        .andExpect(
            jsonPath("$.message").value(Matchers.containsString("User not found with id 999")));

    verify(userService, times(1)).deleteUser(999L);
  }
}
