package com.taskmanager.service.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.client.ProjectGrpcClient;
import com.taskmanager.client.UserGrpcClient;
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
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Task Service - Notification Tests for Status Updates")
class TaskStatusUpdateNotificationTest {

    @Mock private TaskRepository taskRepository;
    @Mock private UserGrpcClient userGrpcClient;
    @Mock private ProjectGrpcClient projectGrpcClient;
    @Mock private TaskMapper taskMapper;
    @Mock private TaskEventPublisher taskEventPublisher;

    @InjectMocks private TaskServiceImp taskService;

    private Task testTask;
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

        testResponse = TaskResponse.builder()
            .id(1L)
            .name("Test Task")
            .status(TaskStatus.IN_PROGRESS)
            .build();
    }

    @Nested
    @DisplayName("When updating task status")
    class UpdateTaskStatusNotifications {

        @Test
        @DisplayName("Should publish TASK_STATUS_UPDATED event to project owner")
        void updateTaskStatus_ShouldPublishEvent_ToProjectOwner() {
            // Arrange
            when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
            when(taskRepository.save(any(Task.class))).thenReturn(testTask);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTaskStatus(1L, TaskStatus.IN_PROGRESS);

            // Assert
            verify(taskEventPublisher).publish(argThat(event ->
                event.type() == NotificationType.TASK_STATUS_UPDATED
            ));
        }

        @Test
        @DisplayName("Should use ProjectOwners selector for status update notification")
        void updateTaskStatus_ShouldUseProjectOwnersSelector() {
            // Arrange
            when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
            when(taskRepository.save(any(Task.class))).thenReturn(testTask);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTaskStatus(1L, TaskStatus.IN_PROGRESS);

            // Assert
            verify(taskEventPublisher).publish(argThat(event -> {
                var selectors = event.audience().selectors();
                if (selectors.isEmpty()) return false;
                var selector = selectors.get(0);
                return selector instanceof NotificationEventV1.Audience.ProjectOwners projectOwners
                    && projectOwners.projectId().equals(100L);
            }));
        }

        @Test
        @DisplayName("Should include old and new status in notification attributes")
        void updateTaskStatus_ShouldIncludeOldAndNewStatus_InAttributes() {
            // Arrange
            when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
            when(taskRepository.save(any(Task.class))).thenReturn(testTask);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTaskStatus(1L, TaskStatus.IN_PROGRESS);

            // Assert
            verify(taskEventPublisher).publish(argThat(event ->
                event.attributes().get("oldStatus").equals("TODO") &&
                event.attributes().get("newStatus").equals("IN_PROGRESS")
            ));
        }

        @Test
        @DisplayName("Should set actorUserId as the task assignee")
        void updateTaskStatus_ShouldSetActorUserId_AsTaskAssignee() {
            // Arrange
            when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
            when(taskRepository.save(any(Task.class))).thenReturn(testTask);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTaskStatus(1L, TaskStatus.IN_PROGRESS);

            // Assert
            verify(taskEventPublisher).publish(argThat(event ->
                event.entities().actorUserId() != null &&
                event.entities().actorUserId().equals(10L)
            ));
        }

        @Test
        @DisplayName("Should not publish event when task has no project")
        void updateTaskStatus_ShouldNotPublishEvent_WhenTaskHasNoProject() {
            // Arrange
            Task taskWithoutProject = Task.builder()
                .id(1L)
                .name("Test Task")
                .content("Task content")
                .status(TaskStatus.TODO)
                .userId(10L)
                .projectId(null) // No project
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

            when(taskRepository.findById(1L)).thenReturn(Optional.of(taskWithoutProject));
            when(taskRepository.save(any(Task.class))).thenReturn(taskWithoutProject);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTaskStatus(1L, TaskStatus.IN_PROGRESS);

            // Assert
            verify(taskEventPublisher, never()).publish(any(NotificationEventV1.class));
        }

        @Test
        @DisplayName("Should handle status change from TODO to DONE")
        void updateTaskStatus_ShouldHandleStatusChange_FromTodoToDone() {
            // Arrange
            when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
            when(taskRepository.save(any(Task.class))).thenReturn(testTask);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTaskStatus(1L, TaskStatus.DONE);

            // Assert
            verify(taskEventPublisher).publish(argThat(event ->
                event.attributes().get("oldStatus").equals("TODO") &&
                event.attributes().get("newStatus").equals("DONE")
            ));
        }

        @Test
        @DisplayName("Should include task name in notification")
        void updateTaskStatus_ShouldIncludeTaskName() {
            // Arrange
            when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
            when(taskRepository.save(any(Task.class))).thenReturn(testTask);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTaskStatus(1L, TaskStatus.IN_PROGRESS);

            // Assert
            verify(taskEventPublisher).publish(argThat(event ->
                event.attributes().get("taskName").equals("Test Task")
            ));
        }
    }
}
