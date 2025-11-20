package com.taskmanager.controller;

import com.taskmanager.dto.CreateTaskRequest;
import com.taskmanager.dto.TaskResponse;
import com.taskmanager.service.TaskServiceImp;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tasks")
@AllArgsConstructor
public class TaskController {
  private TaskServiceImp taskService;

  @PostMapping
  public ResponseEntity<TaskResponse> createTask(
      @Valid @RequestBody CreateTaskRequest createTaskDto) {
    TaskResponse taskResponse = taskService.createTask(createTaskDto);
    return ResponseEntity.ok(taskResponse);
  }
}
