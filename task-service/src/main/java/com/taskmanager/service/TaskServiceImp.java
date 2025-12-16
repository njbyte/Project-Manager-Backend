package com.taskmanager.service;

import com.taskmanager.client.ProjectGrpcClient;
import com.taskmanager.client.UserGrpcClient;
import com.taskmanager.dto.CreateTaskRequest;
import com.taskmanager.dto.RichTaskResponse;
import com.taskmanager.dto.TaskResponse;
import com.taskmanager.dto.UpdateTaskRequest;
import com.taskmanager.enums.TaskStatus;
import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.events.enums.NotificationType;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.grpc.GrpcUserDto;
import com.taskmanager.mapper.TaskMapper;
import com.taskmanager.messaging.TaskEventPublisher;
import com.taskmanager.model.Task;
import com.taskmanager.repository.TaskRepository;
import jakarta.persistence.criteria.Predicate;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@AllArgsConstructor
public class TaskServiceImp implements TaskService {
  private TaskRepository taskRepository;
  private TaskMapper taskMapper;
  private UserGrpcClient userGrpcClient;
  private ProjectGrpcClient projectGrpcClient;
  private TaskEventPublisher taskEventPublisher;

  @Override
  @Transactional
  public TaskResponse createTask(CreateTaskRequest taskRequest) {
    if (taskRequest == null) {
      throw new IllegalArgumentException("Task request cannot be null");
    }
    if (!userGrpcClient.userExists(taskRequest.getUserId())) {
      throw new ResourceNotFoundException("User not found with id: " + taskRequest.getUserId());
    }

    if (!projectGrpcClient.isProjectMember(taskRequest.getProjectId(), taskRequest.getUserId())) {
      throw new ResourceNotFoundException(
          "User with id: "
              + taskRequest.getUserId()
              + " is not a member of project with id: "
              + taskRequest.getProjectId());
    }

    Task task = taskMapper.toEntity(taskRequest);
    Task savedTask = taskRepository.save(task);

    // Publish task assigned event to Kafka
    try {
      publishTaskAssignedEvent(savedTask);
    } catch (Exception e) {
      log.error("Failed to publish task assigned event for task: {}", savedTask.getId(), e);
      // Continue execution - notification failure shouldn't block task creation
    }

    return taskMapper.toResponse(savedTask);
  }

  @Override
  @Transactional
  public TaskResponse getTaskById(Long id) {
    Task task =
        taskRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));
    return taskMapper.toResponse(task);
  }

  @Override
  @Transactional
  public TaskResponse updateTask(Long id, UpdateTaskRequest request) {
    Task task =
        taskRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));
    
    Long oldUserId = task.getUserId();
    taskMapper.updateEntityFromRequest(request, task);
    Task updatedTask = taskRepository.save(task);
    
    // If assignee changed, publish notification event
    if (request.getUserId() != null && !request.getUserId().equals(oldUserId)) {
      try {
        publishTaskAssignedEvent(updatedTask);
      } catch (Exception e) {
        log.error("Failed to publish task assigned event for task: {}", updatedTask.getId(), e);
      }
    }
    
    // Publish task updated event to Kafka
    try {
      publishTaskUpdatedEvent(updatedTask);
    } catch (Exception e) {
      log.error("Failed to publish task updated event for task: {}", updatedTask.getId(), e);
    }
    
    return taskMapper.toResponse(updatedTask);
  }

  @Override
  @Transactional
  public void deleteTask(Long id) {
    if (!taskRepository.existsById(id)) {
      throw new ResourceNotFoundException("Task not found with id: " + id);
    }
    taskRepository.deleteById(id);
  }

  @Override
  @Transactional
  public TaskResponse updateTaskStatus(Long id, TaskStatus status) {
    Task task =
        taskRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));
    TaskStatus oldStatus = task.getStatus();
    task.setStatus(status);
    Task updatedTask = taskRepository.save(task);
    
    // Publish task status updated event to Kafka
    try {
      publishTaskStatusUpdatedEvent(updatedTask, oldStatus);
    } catch (Exception e) {
      log.error("Failed to publish task status updated event for task: {}", updatedTask.getId(), e);
    }
    
    return taskMapper.toResponse(updatedTask);
  }

  @Override
  @Transactional(readOnly = true)
  public Page<RichTaskResponse> getTasks(
      Long userId, Long projectId, TaskStatus status, Pageable pageable) {
    Specification<Task> specification =
        (root, query, cb) -> {
          List<Predicate> predicates = new ArrayList<>();
          if (userId != null) {
            predicates.add(cb.equal(root.get("userId"), userId));
          }
          if (projectId != null) {
            predicates.add(cb.equal(root.get("projectId"), projectId));
          }
          if (status != null) {
            predicates.add(cb.equal(root.get("status"), status));
          }
          return cb.and(predicates.toArray(new Predicate[0]));
        };
    Pageable fixedPageable = PageRequest.of(pageable.getPageNumber(), 10, pageable.getSort());
    Page<Task> taskPage = taskRepository.findAll(specification, fixedPageable);

    List<Long> userIds =
        taskPage.getContent().stream()
            .map(Task::getUserId)
            .filter(id -> id != null)
            .collect(Collectors.toList());

    Map<Long, GrpcUserDto> userMap = userGrpcClient.fetchUsersBatch(userIds);

    List<RichTaskResponse> richResponses =
        taskPage.getContent().stream()
            .map(task -> mapToRichResponse(task, userMap.get(task.getUserId())))
            .collect(Collectors.toList());

    return new PageImpl<>(richResponses, fixedPageable, taskPage.getTotalElements());
  }

  private RichTaskResponse mapToRichResponse(Task task, GrpcUserDto userDto) {
    RichTaskResponse.AssigneeDto assignee = null;

    if (userDto != null) {
      assignee =
          RichTaskResponse.AssigneeDto.builder()
              .id(userDto.getId())
              .firstName(userDto.getFirstName())
              .lastName(userDto.getLastName())
              .email(userDto.getEmail())
              .build();
    }

    return RichTaskResponse.builder()
        .id(task.getId())
        .name(task.getName())
        .content(task.getContent())
        .status(task.getStatus())
        .projectId(task.getProjectId())
        .createdAt(task.getCreatedAt())
        .updatedAt(task.getUpdatedAt())
        .assignee(assignee)
        .build();
  }

  private void publishTaskAssignedEvent(Task task) {
    if (task.getUserId() == null) {
      return; // No assignee, no notification
    }

    NotificationEventV1 event = new NotificationEventV1(
        1, // schema version
        UUID.randomUUID().toString(), // eventId
        NotificationType.TASK_ASSIGNED,
        Instant.now(),
        new NotificationEventV1.Producer("task-service", "1.0"),
        UUID.randomUUID().toString(), // correlationId
        "task-assigned-" + task.getId() + "-" + UUID.randomUUID(), // idempotencyKey
        new NotificationEventV1.Audience(
            List.of(new NotificationEventV1.Audience.UserIds(List.of(task.getUserId())))
        ),
        new NotificationEventV1.Entities(
            task.getId(),
            task.getProjectId(),
            null, // actorUserId - could be the user who created/updated the task
            task.getUserId()
        ),
        Map.of(
            "taskName", task.getName() != null ? task.getName() : "Unnamed Task",
            "taskDescription", task.getContent() != null ? task.getContent() : ""
            // projectName will be resolved by notification-service via gRPC
        ),
        new NotificationEventV1.Delivery(
            List.of(NotificationEventV1.Channel.EMAIL),
            NotificationEventV1.Priority.NORMAL
        )
    );

    taskEventPublisher.publishTaskAssigned(event);
  }

  private void publishTaskStatusUpdatedEvent(Task task, TaskStatus oldStatus) {
    if (task.getProjectId() == null) {
      return; // No project, no notification
    }

    NotificationEventV1 event = new NotificationEventV1(
        1, // schema version
        UUID.randomUUID().toString(), // eventId
        NotificationType.TASK_STATUS_UPDATED,
        Instant.now(),
        new NotificationEventV1.Producer("task-service", "1.0"),
        UUID.randomUUID().toString(), // correlationId
        "task-status-updated-" + task.getId() + "-" + UUID.randomUUID(), // idempotencyKey
        new NotificationEventV1.Audience(
            // Notify project owner when task status changes
            List.of(new NotificationEventV1.Audience.ProjectOwners(task.getProjectId()))
        ),
        new NotificationEventV1.Entities(
            task.getId(),
            task.getProjectId(),
            task.getUserId(), // actorUserId - the user who changed the status
            null // targetUserId - project owner will be resolved by notification-service
        ),
        Map.of(
            "taskName", task.getName() != null ? task.getName() : "Unnamed Task",
            "oldStatus", oldStatus != null ? oldStatus.name() : "",
            "newStatus", task.getStatus() != null ? task.getStatus().name() : ""
        ),
        new NotificationEventV1.Delivery(
            List.of(NotificationEventV1.Channel.EMAIL),
            NotificationEventV1.Priority.NORMAL
        )
    );

    taskEventPublisher.publishTaskStatusUpdated(event);
  }

  private void publishTaskUpdatedEvent(Task task) {
    if (task.getUserId() == null) {
      return; // No assignee, no notification
    }

    NotificationEventV1 event = new NotificationEventV1(
        1, // schema version
        UUID.randomUUID().toString(), // eventId
        NotificationType.TASK_UPDATED,
        Instant.now(),
        new NotificationEventV1.Producer("task-service", "1.0"),
        UUID.randomUUID().toString(), // correlationId
        "task-updated-" + task.getId() + "-" + UUID.randomUUID(), // idempotencyKey
        new NotificationEventV1.Audience(
            List.of(new NotificationEventV1.Audience.UserIds(List.of(task.getUserId())))
        ),
        new NotificationEventV1.Entities(
            task.getId(),
            task.getProjectId(),
            null, // actorUserId
            task.getUserId()
        ),
        Map.of(
            "taskName", task.getName() != null ? task.getName() : "Unnamed Task",
            "taskDescription", task.getContent() != null ? task.getContent() : ""
        ),
        new NotificationEventV1.Delivery(
            List.of(NotificationEventV1.Channel.EMAIL),
            NotificationEventV1.Priority.NORMAL
        )
    );

    taskEventPublisher.publishTaskUpdated(event);
  }
}
