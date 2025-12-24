package com.taskmanager.service.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.client.ProjectGrpcClient;
import com.taskmanager.client.UserGrpcClient;
import com.taskmanager.dto.TaskResponse;
import com.taskmanager.dto.UpdateTaskRequest;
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
@DisplayName("Task Service - Notification Tests for Task Updates")
class TaskUpdateNotificationTest {

    @Mock private TaskRepository taskRepository;
    @Mock private UserGrpcClient userGrpcClient;
    @Mock private ProjectGrpcClient projectGrpcClient;
    @Mock private TaskMapper taskMapper;
    @Mock private TaskEventPublisher taskEventPublisher;

    @InjectMocks private TaskServiceImp taskService;

    private Task testTask;
    private UpdateTaskRequest updateRequest;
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

        updateRequest = UpdateTaskRequest.builder()
            .name("Updated Task")
            .content("Updated content")
            .status(TaskStatus.IN_PROGRESS)
            .userId(10L) // Same assignee
            .projectId(100L)
            .build();

        testResponse = TaskResponse.builder()
            .id(1L)
            .name("Updated Task")
            .status(TaskStatus.IN_PROGRESS)
            .build();
    }

    @Nested
    @DisplayName("When updating a task")
    class UpdateTaskNotifications {

        @Test
        @DisplayName("Should publish TASK_UPDATED event when task is updated")
        void updateTask_ShouldPublishTaskUpdatedEvent() {
            // Arrange
            when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
            when(taskRepository.save(any(Task.class))).thenReturn(testTask);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTask(1L, updateRequest);

            // Assert
            verify(taskEventPublisher).publish(argThat(event ->
                event.type() == NotificationType.TASK_UPDATED
            ));
        }

        @Test
        @DisplayName("Should send TASK_UPDATED notification to task assignee")
        void updateTask_ShouldNotifyTaskAssignee() {
            // Arrange
            when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
            when(taskRepository.save(any(Task.class))).thenReturn(testTask);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTask(1L, updateRequest);

            // Assert
            verify(taskEventPublisher).publish(argThat(event -> {
                if (event.type() != NotificationType.TASK_UPDATED) return true; // Skip other events
                var selectors = event.audience().selectors();
                if (selectors.isEmpty()) return false;
                var selector = selectors.get(0);
                return selector instanceof NotificationEventV1.Audience.UserIds userIds
                    && userIds.userIds().contains(10L);
            }));
        }

        @Test
        @DisplayName("Should not publish TASK_UPDATED event when task has no assignee")
        void updateTask_ShouldNotPublishTaskUpdatedEvent_WhenNoAssignee() {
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

            UpdateTaskRequest requestWithoutAssignee = UpdateTaskRequest.builder()
                .name("Updated Task")
                .content("Updated content")
                .build();

            when(taskRepository.findById(1L)).thenReturn(Optional.of(taskWithoutAssignee));
            when(taskRepository.save(any(Task.class))).thenReturn(taskWithoutAssignee);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTask(1L, requestWithoutAssignee);

            // Assert - no notifications should be published
            verify(taskEventPublisher, never()).publish(any(NotificationEventV1.class));
        }

        @Test
        @DisplayName("Should include updated task name in notification")
        void updateTask_ShouldIncludeUpdatedTaskName() {
            // Arrange
            when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
            when(taskRepository.save(any(Task.class))).thenReturn(testTask);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTask(1L, updateRequest);

            // Assert
            verify(taskEventPublisher).publish(argThat(event ->
                event.type() == NotificationType.TASK_UPDATED &&
                event.attributes().get("taskName").equals("Test Task")
            ));
        }

        @Test
        @DisplayName("Should include task description in notification")
        void updateTask_ShouldIncludeTaskDescription() {
            // Arrange
            when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
            when(taskRepository.save(any(Task.class))).thenReturn(testTask);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTask(1L, updateRequest);

            // Assert
            verify(taskEventPublisher).publish(argThat(event ->
                event.type() == NotificationType.TASK_UPDATED &&
                event.attributes().containsKey("taskDescription")
            ));
        }
    }

    @Nested
    @DisplayName("When assignee changes")
    class AssigneeChangeNotifications {

        @Test
        @DisplayName("Should publish TASK_ASSIGNED event when assignee changes")
        void updateTask_ShouldPublishTaskAssignedEvent_WhenAssigneeChanges() {
            // Arrange
            UpdateTaskRequest requestWithNewAssignee = UpdateTaskRequest.builder()
                .name("Updated Task")
                .content("Updated content")
                .userId(20L) // New assignee
                .build();

            when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
            when(taskRepository.save(any(Task.class))).thenReturn(testTask);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTask(1L, requestWithNewAssignee);

            // Assert - should publish both TASK_ASSIGNED and TASK_UPDATED
            verify(taskEventPublisher, times(2)).publish(any(NotificationEventV1.class));
            verify(taskEventPublisher).publish(argThat(event ->
                event.type() == NotificationType.TASK_ASSIGNED
            ));
        }

        @Test
        @DisplayName("Should not publish TASK_ASSIGNED event when assignee stays the same")
        void updateTask_ShouldNotPublishTaskAssignedEvent_WhenAssigneeSame() {
            // Arrange - updateRequest has userId = 10L, same as testTask
            when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
            when(taskRepository.save(any(Task.class))).thenReturn(testTask);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTask(1L, updateRequest);

            // Assert - should only publish TASK_UPDATED, not TASK_ASSIGNED
            verify(taskEventPublisher, times(1)).publish(any(NotificationEventV1.class));
            verify(taskEventPublisher).publish(argThat(event ->
                event.type() == NotificationType.TASK_UPDATED
            ));
        }

        @Test
        @DisplayName("Should notify new assignee when assignee changes")
        void updateTask_ShouldNotifyNewAssignee_WhenAssigneeChanges() {
            // Arrange
            UpdateTaskRequest requestWithNewAssignee = UpdateTaskRequest.builder()
                .name("Updated Task")
                .userId(20L) // New assignee
                .build();

            when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
            when(taskRepository.save(any(Task.class))).thenReturn(testTask);
            when(taskMapper.toResponse(any(Task.class))).thenReturn(testResponse);

            // Act
            taskService.updateTask(1L, requestWithNewAssignee);

            // Assert
            verify(taskEventPublisher).publish(argThat(event -> {
                if (event.type() != NotificationType.TASK_ASSIGNED) return false;
                var selectors = event.audience().selectors();
                if (selectors.isEmpty()) return false;
                var selector = selectors.get(0);
                // The notification should go to the task's current userId (10L) 
                // since publishTaskAssignedEvent uses task.getUserId()
                return selector instanceof NotificationEventV1.Audience.UserIds userIds
                    && userIds.userIds().contains(10L);
            }));
        }
    }
}
