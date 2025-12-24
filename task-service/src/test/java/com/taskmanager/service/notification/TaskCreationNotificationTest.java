package com.taskmanager.service.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.client.ProjectGrpcClient;
import com.taskmanager.client.UserGrpcClient;
import com.taskmanager.dto.CreateTaskRequest;
import com.taskmanager.dto.TaskResponse;
import com.taskmanager.enums.TaskStatus;
import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.events.enums.NotificationType;
import com.taskmanager.mapper.TaskMapper;
import com.taskmanager.messaging.TaskEventPublisher;
import com.taskmanager.model.Task;
import com.taskmanager.repository.TaskRepository;
import com.taskmanager.service.TaskServiceImp;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Task Service - Notification Tests for Task Creation")
class TaskCreationNotificationTest {

    @Mock private TaskRepository taskRepository;
    @Mock private UserGrpcClient userGrpcClient;
    @Mock private ProjectGrpcClient projectGrpcClient;
    @Mock private TaskMapper taskMapper;
    @Mock private TaskEventPublisher taskEventPublisher;

    @InjectMocks private TaskServiceImp taskService;

    private Task testTask;
    private CreateTaskRequest createRequest;
    private TaskResponse testResponse;

    @BeforeEach
    void setUp() {
        LocalDateTime now = LocalDateTime.now();
        
        testTask = Task.builder()
            .id(1L)
            .name("Test Task")
            .content("Task content")
            .status(TaskStatus.TODO)
            .userId(10L)
            .projectId(100L)
            .createdAt(now)
            .updatedAt(now)
            .build();

        createRequest = CreateTaskRequest.builder()
            .name("Test Task")
            .content("Task content")
            .status(TaskStatus.TODO)
            .userId(10L)
            .projectId(100L)
            .build();

        testResponse = TaskResponse.builder()
            .id(1L)
            .name("Test Task")
            .build();
    }

    @Nested
    @DisplayName("When creating a task")
    class CreateTaskNotifications {

        @Test
        @DisplayName("Should publish TASK_ASSIGNED event when task has assignee")
        void createTask_ShouldPublishTaskAssignedEvent_WhenTaskHasAssignee() {
            // Arrange
            when(userGrpcClient.userExists(10L)).thenReturn(true);
            when(projectGrpcClient.isProjectMember(100L, 10L)).thenReturn(true);
            when(taskMapper.toEntity(createRequest)).thenReturn(testTask);
            when(taskRepository.save(testTask)).thenReturn(testTask);
            when(taskMapper.toResponse(testTask)).thenReturn(testResponse);

            // Act
            taskService.createTask(createRequest);

            // Assert
            verify(taskEventPublisher).publish(argThat(event ->
                event.type() == NotificationType.TASK_ASSIGNED &&
                event.entities().taskId().equals(1L) &&
                event.entities().targetUserId().equals(10L)
            ));
        }

        @Test
        @DisplayName("Should not publish event when task has no assignee")
        void createTask_ShouldNotPublishEvent_WhenTaskHasNoAssignee() {
            // Arrange
            Task taskWithoutAssignee = Task.builder()
                .id(1L)
                .name("Test Task")
                .content("Task content")
                .status(TaskStatus.TODO)
                .userId(null) // No assignee
                .projectId(100L)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

            CreateTaskRequest requestWithoutAssignee = CreateTaskRequest.builder()
                .name("Test Task")
                .content("Task content")
                .status(TaskStatus.TODO)
                .userId(null)
                .projectId(100L)
                .build();

            when(userGrpcClient.userExists(null)).thenReturn(true);
            when(projectGrpcClient.isProjectMember(100L, null)).thenReturn(true);
            when(taskMapper.toEntity(requestWithoutAssignee)).thenReturn(taskWithoutAssignee);
            when(taskRepository.save(taskWithoutAssignee)).thenReturn(taskWithoutAssignee);
            when(taskMapper.toResponse(taskWithoutAssignee)).thenReturn(testResponse);

            // Act
            taskService.createTask(requestWithoutAssignee);

            // Assert
            verify(taskEventPublisher, never()).publish(any(NotificationEventV1.class));
        }

        @Test
        @DisplayName("Should include task name in notification attributes")
        void createTask_ShouldIncludeTaskName_InNotificationAttributes() {
            // Arrange
            when(userGrpcClient.userExists(10L)).thenReturn(true);
            when(projectGrpcClient.isProjectMember(100L, 10L)).thenReturn(true);
            when(taskMapper.toEntity(createRequest)).thenReturn(testTask);
            when(taskRepository.save(testTask)).thenReturn(testTask);
            when(taskMapper.toResponse(testTask)).thenReturn(testResponse);

            // Act
            taskService.createTask(createRequest);

            // Assert
            verify(taskEventPublisher).publish(argThat(event ->
                event.attributes().get("taskName").equals("Test Task")
            ));
        }

        @Test
        @DisplayName("Should use 'Unnamed Task' when task name is null")
        void createTask_ShouldUseDefaultName_WhenTaskNameIsNull() {
            // Arrange
            Task taskWithNullName = Task.builder()
                .id(1L)
                .name(null)
                .content("Task content")
                .status(TaskStatus.TODO)
                .userId(10L)
                .projectId(100L)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

            when(userGrpcClient.userExists(10L)).thenReturn(true);
            when(projectGrpcClient.isProjectMember(100L, 10L)).thenReturn(true);
            when(taskMapper.toEntity(createRequest)).thenReturn(taskWithNullName);
            when(taskRepository.save(taskWithNullName)).thenReturn(taskWithNullName);
            when(taskMapper.toResponse(taskWithNullName)).thenReturn(testResponse);

            // Act
            taskService.createTask(createRequest);

            // Assert
            verify(taskEventPublisher).publish(argThat(event ->
                event.attributes().get("taskName").equals("Unnamed Task")
            ));
        }

        @Test
        @DisplayName("Should set correct audience with assignee userId")
        void createTask_ShouldSetCorrectAudience_WithAssigneeUserId() {
            // Arrange
            when(userGrpcClient.userExists(10L)).thenReturn(true);
            when(projectGrpcClient.isProjectMember(100L, 10L)).thenReturn(true);
            when(taskMapper.toEntity(createRequest)).thenReturn(testTask);
            when(taskRepository.save(testTask)).thenReturn(testTask);
            when(taskMapper.toResponse(testTask)).thenReturn(testResponse);

            // Act
            taskService.createTask(createRequest);

            // Assert
            verify(taskEventPublisher).publish(argThat(event -> {
                var selectors = event.audience().selectors();
                if (selectors.isEmpty()) return false;
                var selector = selectors.get(0);
                if (selector instanceof NotificationEventV1.Audience.UserIds userIds) {
                    return userIds.userIds().contains(10L);
                }
                return false;
            }));
        }
    }
}
