package com.taskmanager.service;

import com.taskmanager.dto.CreateTaskRequest;
import com.taskmanager.dto.TaskResponse;

public interface TaskService {
  TaskResponse createTask(CreateTaskRequest taskResponse);

  TaskResponse getTaskById(Long id);
}
