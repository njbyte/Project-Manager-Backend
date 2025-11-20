package com.taskmanager.service;

import com.taskmanager.dto.CreateTaskRequest;
import com.taskmanager.dto.TaskResponse;
import com.taskmanager.dto.UpdateTaskRequest;
import com.taskmanager.enums.TaskStatus;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.mapper.TaskMapper;
import com.taskmanager.model.Task;
import com.taskmanager.repository.TaskRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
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

  @Override
  @Transactional
  public TaskResponse createTask(CreateTaskRequest taskRequest) {
    if (taskRequest == null) {
      throw new IllegalArgumentException("Task request cannot be null");
    }
    Task task = taskMapper.toEntity(taskRequest);
    Task savedTask = taskRepository.save(task);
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
  public Page<TaskResponse> getTasks(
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
    return taskPage.map(taskMapper::toResponse);
  }
}
