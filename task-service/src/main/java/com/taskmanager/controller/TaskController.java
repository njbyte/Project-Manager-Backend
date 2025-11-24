package com.taskmanager.controller;

import com.taskmanager.dto.CreateTaskRequest;
import com.taskmanager.dto.RichTaskResponse;
import com.taskmanager.dto.TaskResponse;
import com.taskmanager.dto.UpdateTaskRequest;
import com.taskmanager.dto.UpdateTaskStatusRequest;
import com.taskmanager.enums.TaskStatus;
import com.taskmanager.service.TaskServiceImp;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

  @GetMapping("/{id}")
  public ResponseEntity<TaskResponse> getTaskById(@NotNull @PathVariable Long id) {
    TaskResponse taskResponse = taskService.getTaskById(id);
    return ResponseEntity.ok(taskResponse);
  }

  @PutMapping("/{id}")
  public ResponseEntity<TaskResponse> updateTask(
      @NotNull @PathVariable Long id, @Valid @RequestBody UpdateTaskRequest updateTaskDto) {
    TaskResponse taskResponse = taskService.updateTask(id, updateTaskDto);
    return ResponseEntity.ok(taskResponse);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteTask(@NotNull @PathVariable Long id) {
    taskService.deleteTask(id);
    return ResponseEntity.noContent().build();
  }

  @PatchMapping("/{id}/status")
  public ResponseEntity<TaskResponse> updateTaskStatus(
      @NotNull @PathVariable Long id, @NotNull @RequestBody UpdateTaskStatusRequest requestStatus) {
    TaskResponse taskResponse = taskService.updateTaskStatus(id, requestStatus.getStatus());
    return ResponseEntity.ok(taskResponse);
  }

  @GetMapping
  public ResponseEntity<Page<RichTaskResponse>> getTasks(
      @RequestParam(required = false) Long userId,
      @RequestParam(required = false) Long projectId,
      @RequestParam(required = false) TaskStatus status,
      @PageableDefault(size = 10, page = 0) Pageable pageable) {
    Page<RichTaskResponse> tasks = taskService.getTasks(userId, projectId, status, pageable);
    return ResponseEntity.ok(tasks);
  }
}
