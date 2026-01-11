package com.taskmanager.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanager.dtos.AuthResponseDto;
import com.taskmanager.dtos.LoginRequestDto;
import com.taskmanager.dtos.ResetPasswordRequestDto;
import com.taskmanager.dtos.UserRequestDto;
import com.taskmanager.dtos.UserResponseDto;
import com.taskmanager.exceptions.EmailAlreadyExistsException;
import com.taskmanager.exceptions.InvalidCredentialsException;
import com.taskmanager.exceptions.InvalidTokenException;
import com.taskmanager.service.AuthServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
public class AuthControllerUnitTest {

  @Autowired private MockMvc mockMvc;
  @MockitoBean private AuthServiceImpl authService;
  @Autowired private ObjectMapper objectMapper;

  @Test
  void login_ShouldReturn200AndToken_WhenCredentialsValid() throws Exception {
    LoginRequestDto req = new LoginRequestDto("test@test.com", "pass");
    AuthResponseDto res = AuthResponseDto.builder().token("xyz").build();

    when(authService.login(any(LoginRequestDto.class))).thenReturn(res);

    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").value("xyz"));
  }

  @Test
  void login_ShouldReturn401_WhenCredentialsInvalid() throws Exception {
    LoginRequestDto req = new LoginRequestDto("test@test.com", "wrongpass");

    when(authService.login(any(LoginRequestDto.class)))
        .thenThrow(new InvalidCredentialsException("Invalid credentials"));

    mockMvc
        .perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
        .andExpect(status().isUnauthorized()) // Expect 401
        .andExpect(jsonPath("$.message").value("Invalid credentials"));
  }

  @Test
  void register_ShouldReturn201_WhenUserCreated() throws Exception {
    UserRequestDto req =
        UserRequestDto.builder()
            .email("new@test.com")
            .passwordHash("password123")
            .firstName("John")
            .lastName("Doe")
            .build();

    UserResponseDto res =
        UserResponseDto.builder().id(1L).email("new@test.com").firstName("John").build();

    when(authService.createUser(any(UserRequestDto.class))).thenReturn(res);

    mockMvc
        .perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.email").value("new@test.com"));
  }

  @Test
  void register_ShouldReturn409_WhenEmailExists() throws Exception {
    UserRequestDto req =
        UserRequestDto.builder()
            .email("existing@test.com")
            .passwordHash("password123")
            .firstName("John")
            .lastName("Doe")
            .build();

    when(authService.createUser(any(UserRequestDto.class)))
        .thenThrow(new EmailAlreadyExistsException("existing@test.com"));

    mockMvc
        .perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
        .andExpect(status().isConflict());
  }

  @Test
  void register_ShouldReturn400_WhenInputInvalid() throws Exception {
    UserRequestDto req = UserRequestDto.builder().email("").passwordHash("123").build();

    mockMvc
        .perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
        .andExpect(status().isBadRequest());
  }

  @Test
  void resetPassword_ShouldReturn200_WhenTokenValid() throws Exception {
    String token = "valid-reset-token";
    ResetPasswordRequestDto req = ResetPasswordRequestDto.builder()
        .newPassword("newPassword123")
        .build();

    doNothing().when(authService).resetPassword(anyString(), any(ResetPasswordRequestDto.class));

    mockMvc
        .perform(
            post("/api/v1/auth/reset-password/" + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
        .andExpect(status().isOk());
  }

  @Test
  void resetPassword_ShouldReturn400_WhenTokenInvalid() throws Exception {
    String token = "invalid-token";
    ResetPasswordRequestDto req = ResetPasswordRequestDto.builder()
        .newPassword("newPassword123")
        .build();

    org.mockito.Mockito.doThrow(new InvalidTokenException("Invalid or expired token"))
        .when(authService).resetPassword(anyString(), any(ResetPasswordRequestDto.class));

    mockMvc
        .perform(
            post("/api/v1/auth/reset-password/" + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
        .andExpect(status().isBadRequest());
  }
}
