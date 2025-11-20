package com.taskmanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.dto.CreateTaskRequest;
import com.taskmanager.dto.TaskResponse;
import com.taskmanager.enums.TaskStatus;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.mapper.TaskMapper;
import com.taskmanager.model.Task;
import com.taskmanager.repository.TaskRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class TaskServiceImpUnitTest {
  @Mock private TaskRepository taskRepository;
  @Mock private TaskMapper taskMapper;
  @InjectMocks private TaskServiceImp taskService;

  private CreateTaskRequest createRequest;
  private TaskResponse testResponse;
  private Task testTask;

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
  }

  @Test
  void createTask_ValidRequest_ReturnsTaskResponse() {
    // Arrange
    when(taskMapper.toEntity(createRequest)).thenReturn(testTask);
    when(taskRepository.save(testTask)).thenReturn(testTask);
    when(taskMapper.toResponse(testTask)).thenReturn(testResponse);

    // Act
    TaskResponse response = taskService.createTask(createRequest);

    // Assert
    assertNotNull(response);
    assertEquals(testTask.getId(), response.getId());
    assertEquals(testTask.getName(), response.getName());
    verify(taskMapper, times(1)).toEntity(createRequest);
    verify(taskRepository, times(1)).save(testTask);
    verify(taskMapper, times(1)).toResponse(testTask);
  }

  @Test
  void createTask_NullRequest_ThrowsException() {
    // Arrange
    CreateTaskRequest nullRequest = null;
    // Act & Assert
    assertThrows(IllegalArgumentException.class, () -> taskService.createTask(nullRequest));
  }

  @Test
  void getTaskById_ExistingId_ReturnsTaskResponse() {
    // Arrange
    Long taskId = 1L;
    when(taskRepository.findById(taskId)).thenReturn(Optional.ofNullable(testTask));
    when(taskMapper.toResponse(testTask)).thenReturn(testResponse);

    // Act
    TaskResponse response = taskService.getTaskById(taskId);

    // Assert
    assertNotNull(response);
    assertEquals(testTask.getId(), response.getId());
    assertEquals(testTask.getName(), response.getName());
    verify(taskRepository, times(1)).findById(taskId);
    verify(taskMapper, times(1)).toResponse(testTask);
  }

  @Test
  void getTaskById_NonExistingId_ThrowsException() {
    // Arrange
    Long taskId = 2L;
    when(taskRepository.findById(taskId)).thenReturn(Optional.empty());
    // Act & Assert
    assertThrows(ResourceNotFoundException.class, () -> taskService.getTaskById(taskId));
  }
}
