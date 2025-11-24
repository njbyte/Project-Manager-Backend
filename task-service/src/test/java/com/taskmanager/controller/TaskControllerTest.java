package com.taskmanager.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanager.dto.CreateTaskRequest;
import com.taskmanager.dto.RichTaskResponse;
import com.taskmanager.dto.TaskResponse;
import com.taskmanager.dto.UpdateTaskRequest;
import com.taskmanager.dto.UpdateTaskStatusRequest;
import com.taskmanager.enums.TaskStatus;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.model.Task;
import com.taskmanager.service.TaskServiceImp;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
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

@WebMvcTest(TaskController.class)
public class TaskControllerTest {
  @Autowired private MockMvc mockMvc;
  @Autowired private ObjectMapper objectMapper;
  @MockitoBean private TaskServiceImp taskService;

  private CreateTaskRequest createRequest;
  private TaskResponse testResponse;
  private Task testTask;
  private UpdateTaskRequest updateRequest;

  @BeforeEach
  void setUp() {
    LocalDateTime now = LocalDateTime.now();
    testTask =
        Task.builder()
            .id(1L)
            .name("Test Task")
            .content("This is a test task")
            .status(TaskStatus.TODO)
            .userId(1L)
            .projectId(1L)
            .createdAt(now)
            .updatedAt(now)
            .build();

    createRequest =
        CreateTaskRequest.builder()
            .name("Test Task")
            .content("This is a test task")
            .status(TaskStatus.TODO)
            .userId(1L)
            .projectId(1L)
            .build();
    testResponse =
        TaskResponse.builder()
            .id(1L)
            .name("Test Task")
            .content("This is a test task")
            .status(TaskStatus.TODO)
            .userId(1L)
            .projectId(1L)
            .createdAt(now)
            .updatedAt(now)
            .build();

    updateRequest =
        UpdateTaskRequest.builder()
            .name("Updated Task")
            .content("This is an updated task")
            .status(TaskStatus.IN_PROGRESS)
            .userId(2L)
            .projectId(2L)
            .build();
  }

  @Test
  public void createTask_ValidRequest_ReturnsCreated() throws Exception {
    // Arrange
    when(taskService.createTask(createRequest)).thenReturn(testResponse);

    // Act & Assert
    mockMvc
        .perform(
            post("/api/v1/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(testResponse.getId()))
        .andExpect(jsonPath("$.name").value(testResponse.getName()))
        .andExpect(jsonPath("$.content").value(testResponse.getContent()))
        .andExpect(jsonPath("$.status").value(testResponse.getStatus().toString()))
        .andExpect(jsonPath("$.userId").value(testResponse.getUserId()))
        .andExpect(jsonPath("$.projectId").value(testResponse.getProjectId()));

    verify(taskService, times(1)).createTask(any(CreateTaskRequest.class));
  }

  @Test
  public void createTask_InvalidRequest_ReturnsBadRequest() throws Exception {
    // Arrange
    CreateTaskRequest invalidRequest = new CreateTaskRequest(); // Missing required fields
    // Act & Assert
    mockMvc
        .perform(
            post("/api/v1/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
        .andExpect(status().isBadRequest());

    verify(taskService, never()).createTask(any(CreateTaskRequest.class));
  }

  @Test
  void getTaskById_ExistingId_ReturnsTaskResponse() throws Exception {
    // Arrange
    Long taskId = 1L;
    when(taskService.getTaskById(taskId)).thenReturn(testResponse);

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/tasks/{id}", taskId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(testResponse.getId()))
        .andExpect(jsonPath("$.name").value(testResponse.getName()))
        .andExpect(jsonPath("$.content").value(testResponse.getContent()))
        .andExpect(jsonPath("$.status").value(testResponse.getStatus().toString()))
        .andExpect(jsonPath("$.userId").value(testResponse.getUserId()))
        .andExpect(jsonPath("$.projectId").value(testResponse.getProjectId()));

    verify(taskService, times(1)).getTaskById(taskId);
  }

  @Test
  void getTaskById_NonExistingId_ReturnsNotFound() throws Exception {
    // Arrange
    Long taskId = 999L;
    when(taskService.getTaskById(taskId))
        .thenThrow(new com.taskmanager.exception.ResourceNotFoundException("Task not found"));

    // Act & Assert
    mockMvc.perform(get("/api/v1/tasks/{id}", taskId)).andExpect(status().isNotFound());

    verify(taskService, times(1)).getTaskById(taskId);
  }

  @Test
  void updateTask_ValidRequest_ReturnsOk() throws Exception {
    // Arrange
    when(taskService.updateTask(eq(1L), any(UpdateTaskRequest.class))).thenReturn(testResponse);

    // Act & Assert
    mockMvc
        .perform(
            put("/api/v1/tasks/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1));

    verify(taskService, times(1)).updateTask(eq(1L), any(UpdateTaskRequest.class));
  }

  @Test
  void updateTask_NonExistingId_ReturnsNotFound() throws Exception {
    // Arrange
    when(taskService.updateTask(eq(999L), any(UpdateTaskRequest.class)))
        .thenThrow(new ResourceNotFoundException("Task not found with id: 999"));

    // Act & ASsert
    mockMvc
        .perform(
            put("/api/v1/tasks/999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
        .andExpect(status().isNotFound());

    verify(taskService, times(1)).updateTask(eq(999L), any(UpdateTaskRequest.class));
  }

  @Test
  void deleteTask_ExistingId_ReturnsNoContent() throws Exception {
    // Arrange
    doNothing().when(taskService).deleteTask(1L);

    // Act & Assert
    mockMvc.perform(delete("/api/v1/tasks/1")).andExpect(status().isNoContent());

    verify(taskService, times(1)).deleteTask(1L);
  }

  @Test
  void deleteTask_NonExistingId_ReturnsNotFound() throws Exception {
    // Arrange
    doThrow(new ResourceNotFoundException("Task not found with id: 999"))
        .when(taskService)
        .deleteTask(999L);

    // Act & Assert
    mockMvc.perform(delete("/api/v1/tasks/999")).andExpect(status().isNotFound());

    verify(taskService, times(1)).deleteTask(999L);
  }

  @Test
  void updateTaskStatus_ValidRequest_ReturnsOk() throws Exception {
    // Arrange
    UpdateTaskStatusRequest statusRequest = new UpdateTaskStatusRequest(TaskStatus.DONE);
    when(taskService.updateTaskStatus(1L, TaskStatus.DONE)).thenReturn(testResponse);

    // Act & Assert
    mockMvc
        .perform(
            patch("/api/v1/tasks/1/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(statusRequest)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.status").value(TaskStatus.TODO.toString()));

    verify(taskService, times(1)).updateTaskStatus(1L, TaskStatus.DONE);
  }

  @Test
  void getTasks_WithParams_ReturnsPagedResponse() throws Exception {
    // Arrange
    Pageable pageable = PageRequest.of(0, 10);
    RichTaskResponse richResponse =
        RichTaskResponse.builder().id(1L).name("Test Task").status(TaskStatus.TODO).build();
    Page<RichTaskResponse> pageResponse = new PageImpl<>(List.of(richResponse), pageable, 1);

    when(taskService.getTasks(eq(1L), eq(1L), eq(TaskStatus.TODO), any(Pageable.class)))
        .thenReturn(pageResponse);

    // Act & Assert
    mockMvc
        .perform(
            get("/api/v1/tasks")
                .param("userId", "1")
                .param("projectId", "1")
                .param("status", "TODO")
                .param("page", "0")
                .param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(testResponse.getId()))
        .andExpect(jsonPath("$.content[0].name").value(testResponse.getName()))
        .andExpect(jsonPath("$.totalElements").value(1));

    verify(taskService, times(1))
        .getTasks(eq(1L), eq(1L), eq(TaskStatus.TODO), any(Pageable.class));
  }

  @Test
  void getTasks_NoParams_ReturnsDefaultPageOfRichTasks() throws Exception {
    // Arrange
    RichTaskResponse.AssigneeDto assignee =
        RichTaskResponse.AssigneeDto.builder().id(1L).firstName("Jane").lastName("Doe").build();

    RichTaskResponse richResponse =
        RichTaskResponse.builder()
            .id(1L)
            .name("Rich Task")
            .status(TaskStatus.TODO)
            .assignee(assignee)
            .build();

    Page<RichTaskResponse> pageResponse = new PageImpl<>(List.of(richResponse));

    when(taskService.getTasks(eq(null), eq(null), eq(null), any(Pageable.class)))
        .thenReturn(pageResponse);

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/tasks").contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(1))
        .andExpect(jsonPath("$.content[0].name").value("Rich Task"))
        .andExpect(jsonPath("$.content[0].assignee.firstName").value("Jane"));

    verify(taskService, times(1)).getTasks(eq(null), eq(null), eq(null), any(Pageable.class));
  }

  @Test
  void getTasks_WithFilters_ReturnsFilteredPage() throws Exception {
    // Arrange
    RichTaskResponse richResponse = RichTaskResponse.builder().id(2L).name("Filtered Task").build();

    Page<RichTaskResponse> pageResponse = new PageImpl<>(List.of(richResponse));

    when(taskService.getTasks(eq(99L), eq(50L), eq(TaskStatus.DONE), any(Pageable.class)))
        .thenReturn(pageResponse);

    // Act & Assert
    mockMvc
        .perform(
            get("/api/v1/tasks")
                .param("userId", "99")
                .param("projectId", "50")
                .param("status", "DONE"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].name").value("Filtered Task"));
  }

  @Test
  void getTasks_EmptyResult_ReturnsEmptyPage() throws Exception {
    // Arrange
    Page<RichTaskResponse> emptyPage = new PageImpl<>(Collections.emptyList());

    when(taskService.getTasks(any(), any(), any(), any(Pageable.class))).thenReturn(emptyPage);

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/tasks").param("userId", "999"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isEmpty())
        .andExpect(jsonPath("$.totalElements").value(0));
  }
}
