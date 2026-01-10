package com.taskmanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.taskmanager.client.ProjectGrpcClient;
import com.taskmanager.client.UserGrpcClient;
import com.taskmanager.dto.CreateTaskRequest;
import com.taskmanager.dto.RichTaskResponse;
import com.taskmanager.dto.TaskResponse;
import com.taskmanager.dto.UpdateTaskRequest;
import com.taskmanager.enums.TaskStatus;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.grpc.GrpcUserDto;
import com.taskmanager.mapper.TaskMapper;
import com.taskmanager.messaging.TaskEventPublisher;
import com.taskmanager.model.Task;
import com.taskmanager.repository.TaskRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
public class TaskServiceImpUnitTest {
  @Mock private TaskRepository taskRepository;
  @Mock private UserGrpcClient userGrpcClient;
  @Mock private ProjectGrpcClient projectGrpcClient;
  @Mock private TaskMapper taskMapper;
  @Mock private TaskEventPublisher taskEventPublisher;
  @InjectMocks private TaskServiceImp taskService;

  private CreateTaskRequest createRequest;
  private TaskResponse testResponse;
  private UpdateTaskRequest updateRequest;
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
    updateRequest =
        UpdateTaskRequest.builder()
            .name("Updated Task")
            .content("This is an updated test task")
            .status(TaskStatus.IN_PROGRESS)
            .userId(2L)
            .projectId(2L)
            .build();
    createRequest =
        CreateTaskRequest.builder()
            .name("Test Task")
            .content("Content")
            .status(TaskStatus.TODO)
            .userId(1L)
            .projectId(100L)
            .build();

    testTask = Task.builder()
        .id(1L)
        .name("Test Task")
        .userId(1L)
        .projectId(100L)
        .createdAt(now)
        .updatedAt(now)
        .build();

    testResponse = TaskResponse.builder().id(1L).name("Test Task").build();
  }

  @Test
  void createTask_ShouldReturnResponse_WhenValidationPasses() {
    // Arrange
    when(userGrpcClient.userExists(1L)).thenReturn(true);
    when(projectGrpcClient.isProjectMember(100L, 1L)).thenReturn(true);
    when(taskMapper.toEntity(createRequest)).thenReturn(testTask);
    when(taskRepository.save(testTask)).thenReturn(testTask);
    when(taskMapper.toResponse(testTask)).thenReturn(testResponse);

    // Act
    TaskResponse result = taskService.createTask(createRequest);

    // Assert
    assertNotNull(result);
    assertEquals(1L, result.getId());

    // Verify order of operations
    verify(userGrpcClient).userExists(1L);
    verify(projectGrpcClient).isProjectMember(100L, 1L);
    verify(taskRepository).save(testTask);
  }

  @Test
  void createTask_ShouldThrowException_WhenUserDoesNotExist() {
    // Arrange
    when(userGrpcClient.userExists(1L)).thenReturn(false);

    // Act & Assert
    ResourceNotFoundException exception =
        assertThrows(
            ResourceNotFoundException.class,
            () -> {
              taskService.createTask(createRequest);
            });

    assertEquals("User not found with id: 1", exception.getMessage());

    // Verify we failed fast (Project check and DB save should NOT happen)
    verify(projectGrpcClient, never()).isProjectMember(any(), any());
    verify(taskRepository, never()).save(any());
  }

  @Test
  void createTask_ShouldThrowException_WhenUserIsNotProjectMember() {
    // Arrange
    when(userGrpcClient.userExists(1L)).thenReturn(true);
    when(projectGrpcClient.isProjectMember(100L, 1L)).thenReturn(false);

    // Act & Assert
    ResourceNotFoundException exception =
        assertThrows(
            ResourceNotFoundException.class,
            () -> {
              taskService.createTask(createRequest);
            });

    assertTrue(exception.getMessage().contains("is not a member of project"));

    // Verify DB save was prevented
    verify(taskRepository, never()).save(any());
  }

  @Test
  void createTask_ShouldThrowException_WhenRequestIsNull() {
    // Act & Assert
    IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class,
            () -> {
              taskService.createTask(null);
            });

    assertEquals("Task request cannot be null", exception.getMessage());
    verifyNoInteractions(userGrpcClient, projectGrpcClient, taskRepository);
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

  @Test
  void updateTask_ExistingId_ReturnsUpdatedTaskResponse() {
    // Arrange
    when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
    doNothing().when(taskMapper).updateEntityFromRequest(updateRequest, testTask);
    when(taskRepository.save(testTask)).thenReturn(testTask);
    when(taskMapper.toResponse(testTask)).thenReturn(testResponse);

    // Act
    TaskResponse response = taskService.updateTask(1L, updateRequest);

    // ASsert
    assertNotNull(response);
    verify(taskRepository, times(1)).findById(1L);
    verify(taskMapper, times(1)).updateEntityFromRequest(updateRequest, testTask);
    verify(taskRepository, times(1)).save(testTask);
    verify(taskMapper, times(1)).toResponse(testTask);
  }

  @Test
  void updateTask_NonExistingId_ThrowsResourceNotFoundException() {
    // Arrange
    when(taskRepository.findById(999L)).thenReturn(Optional.empty());

    // Act & Assert
    assertThrows(
        ResourceNotFoundException.class, () -> taskService.updateTask(999L, updateRequest));
    verify(taskRepository, times(1)).findById(999L);
    verify(taskRepository, never()).save(any(Task.class));
  }

  @Test
  void deleteTask_ExistingId_DeletesTask() {
    // Arrange
    when(taskRepository.existsById(1L)).thenReturn(true);
    doNothing().when(taskRepository).deleteById(1L);

    // Act
    taskService.deleteTask(1L);

    // Assert
    verify(taskRepository, times(1)).existsById(1L);
    verify(taskRepository, times(1)).deleteById(1L);
  }

  @Test
  void deleteTask_NonExistingId_ThrowsResourceNotFoundException() {
    // Arrange
    when(taskRepository.existsById(999L)).thenReturn(false);

    // Act & Assert
    assertThrows(ResourceNotFoundException.class, () -> taskService.deleteTask(999L));
    verify(taskRepository, times(1)).existsById(999L);
    verify(taskRepository, never()).deleteById(anyLong());
  }

  @Test
  void updateTaskStatus_ExistingId_ReturnsUpdatedTask() {
    // Given
    when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
    when(taskRepository.save(testTask)).thenReturn(testTask);
    when(taskMapper.toResponse(testTask)).thenReturn(testResponse);

    // When
    TaskResponse response = taskService.updateTaskStatus(1L, TaskStatus.DONE);

    // Then
    assertNotNull(response);
    verify(taskRepository, times(1)).findById(1L);
    verify(taskRepository, times(1)).save(testTask);
    verify(taskMapper, times(1)).toResponse(testTask);
  }

  @Test
  void getTasks_WithFilters_ReturnsPageOfRichTaskResponses() {
    // Arrange
    Long userId = 1L;
    Long projectId = 100L;
    TaskStatus status = TaskStatus.TODO;
    Pageable pageable = PageRequest.of(0, 10);

    Task testTask =
        Task.builder()
            .id(10L)
            .name("Test Task")
            .content("Content")
            .userId(userId)
            .projectId(projectId)
            .status(status)
            .createdAt(LocalDateTime.now())
            .build();

    Page<Task> taskPage = new PageImpl<>(List.of(testTask));

    // Using ArgumentMatchers.<Specification<Task>>any() to avoid raw type warnings
    when(taskRepository.findAll(ArgumentMatchers.<Specification<Task>>any(), any(Pageable.class)))
        .thenReturn(taskPage);

    GrpcUserDto grpcUser =
        GrpcUserDto.newBuilder()
            .setId(userId)
            .setFirstName("John")
            .setLastName("Doe")
            .setEmail("john@example.com")
            .build();

    when(userGrpcClient.fetchUsersBatch(anyList())).thenReturn(Map.of(userId, grpcUser));

    // Act
    Page<RichTaskResponse> result = taskService.getTasks(userId, projectId, status, pageable);

    // Assert
    assertNotNull(result);
    assertEquals(1, result.getTotalElements());

    RichTaskResponse responseItem = result.getContent().get(0);

    assertEquals(testTask.getId(), responseItem.getId());
    assertEquals("Test Task", responseItem.getName());

    assertNotNull(responseItem.getAssignee());
    assertEquals("John", responseItem.getAssignee().getFirstName());
    assertEquals("Doe", responseItem.getAssignee().getLastName());
    assertEquals("john@example.com", responseItem.getAssignee().getEmail());

    verify(taskRepository, times(1))
        .findAll(ArgumentMatchers.<Specification<Task>>any(), any(Pageable.class));
    verify(userGrpcClient, times(1)).fetchUsersBatch(anyList());

    verifyNoInteractions(taskMapper);
  }
}
