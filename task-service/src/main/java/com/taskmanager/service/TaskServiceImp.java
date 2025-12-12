package com.taskmanager.service;

import com.taskmanager.client.ProjectGrpcClient;
import com.taskmanager.client.UserGrpcClient;
import com.taskmanager.dto.CreateTaskRequest;
import com.taskmanager.dto.RichTaskResponse;
import com.taskmanager.dto.TaskResponse;
import com.taskmanager.dto.UpdateTaskRequest;
import com.taskmanager.enums.TaskStatus;
import com.taskmanager.events.TaskAssignedEvent;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.grpc.GrpcUserDto;
import com.taskmanager.mapper.TaskMapper;
import com.taskmanager.messaging.TaskEventPublisher;
import com.taskmanager.model.Task;
import com.taskmanager.repository.TaskRepository;
import jakarta.persistence.criteria.Predicate;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    // Publish asynchronously OUTSIDE the transaction
    try {
      taskEventPublisher.publishTaskAssigned(
              TaskAssignedEvent.builder()
                      .taskId(savedTask.getId())
                      .userId(savedTask.getUserId())
                      .projectId(savedTask.getProjectId())
                      .taskName(savedTask.getName())
                      .taskContent(savedTask.getContent())
                      .Status(String.valueOf(savedTask.getStatus()))
                      .createdAt(savedTask.getCreatedAt().toInstant(ZoneOffset.UTC))
                      .build()
      );
    } catch (Exception ex) {
      System.err.println("[KAFKA ERROR] Failed to publish task event: " + ex.getMessage());
      ex.printStackTrace();
      // 1) Fail the request:
      // throw new RuntimeException("Failed to publish event", ex);
      // 2) Or continue and log only:
      // log.warn("Task created but event not published");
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
    taskMapper.updateEntityFromRequest(request, task);
    Task updatedTask = taskRepository.save(task);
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
    task.setStatus(status);
    Task updatedTask = taskRepository.save(task);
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
}
