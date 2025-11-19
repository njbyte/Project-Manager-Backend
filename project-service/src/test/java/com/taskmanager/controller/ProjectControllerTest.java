package com.taskmanager.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanager.dto.CreateProjectRequest;
import com.taskmanager.dto.ProjectResponse;
import com.taskmanager.dto.UpdateProjectRequest;
import com.taskmanager.exception.GlobalExceptionHandler;
import com.taskmanager.service.ProjectServiceImpl;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProjectController.class)
@Import(GlobalExceptionHandler.class)
public class ProjectControllerTest {
  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private ProjectServiceImpl projectService;

  private ProjectResponse projectResponse;
  private CreateProjectRequest createRequest;
  private UpdateProjectRequest updateRequest;

  @BeforeEach
  void setUp() {
    projectResponse =
        new ProjectResponse(
            1L, "Test Project", "Description", 1L, LocalDateTime.now(), LocalDateTime.now());

    createRequest = new CreateProjectRequest("Test Project", "Description", 1L);
    updateRequest = new UpdateProjectRequest("Updated Project", "Updated Description");
  }

  @Test
  void createProject_ValidRequest_ReturnsCreated() throws Exception {
    // Arrange
    when(projectService.createProject(any(CreateProjectRequest.class))).thenReturn(projectResponse);

    // Act & Assert
    mockMvc
        .perform(
            post("/api/v1/projects")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.name").value("Test Project"))
        .andExpect(jsonPath("$.ownerId").value(1));

    verify(projectService, times(1)).createProject(any(CreateProjectRequest.class));
  }

  @Test
  void createProject_InvalidRequest_ReturnsBadRequest() throws Exception {
    // Arrange
    CreateProjectRequest invalidRequest = new CreateProjectRequest(null, "Description", 1L);

    // Act & Assert
    mockMvc
        .perform(
            post("/api/v1/projects")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
        .andExpect(status().isBadRequest());

    verify(projectService, times(0)).createProject(any(CreateProjectRequest.class));
  }
}
