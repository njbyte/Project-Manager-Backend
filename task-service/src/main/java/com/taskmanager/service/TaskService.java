package com.taskmanager.service;

import com.taskmanager.dto.CreateTaskRequest;
import com.taskmanager.dto.RichTaskResponse;
import com.taskmanager.dto.TaskResponse;
import com.taskmanager.dto.UpdateTaskRequest;
import com.taskmanager.enums.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TaskService {
  TaskResponse createTask(CreateTaskRequest taskResponse);

  TaskResponse getTaskById(Long id);

  TaskResponse updateTask(Long id, UpdateTaskRequest taskRequest);

  void deleteTask(Long id);

  TaskResponse updateTaskStatus(Long id, TaskStatus status);

  public Page<RichTaskResponse> getTasks(
      Long userId, Long projectId, TaskStatus status, Pageable pageable);
}
