package com.taskmanager.service;

import com.taskmanager.dto.CreateTaskRequest;
import com.taskmanager.dto.TaskResponse;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.mapper.TaskMapper;
import com.taskmanager.model.Task;
import com.taskmanager.repository.TaskRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class TaskServiceImp implements TaskService {
  private TaskRepository taskRepository;
  private TaskMapper taskMapper;

  public TaskResponse createTask(CreateTaskRequest taskRequest) {
    if (taskRequest == null) {
      throw new IllegalArgumentException("Task request cannot be null");
    }
    Task task = taskMapper.toEntity(taskRequest);
    Task savedTask = taskRepository.save(task);
    return taskMapper.toResponse(savedTask);
  }

  public TaskResponse getTaskById(Long id) {
    Task task =
        taskRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));
    return taskMapper.toResponse(task);
  }
}
