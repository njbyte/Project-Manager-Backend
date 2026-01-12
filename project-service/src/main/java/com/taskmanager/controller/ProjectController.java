package com.taskmanager.controller;

import com.taskmanager.dto.AddMemberRequest;
import com.taskmanager.dto.CreateProjectRequest;
import com.taskmanager.dto.ProjectMemberResponse;
import com.taskmanager.dto.ProjectResponse;
import com.taskmanager.dto.RichProjectMembers;
import com.taskmanager.dto.UpdateProjectRequest;
import com.taskmanager.service.ProjectServiceImpl;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/projects")
@AllArgsConstructor
public class ProjectController {
  private ProjectServiceImpl projectService;

  @PostMapping
  public ResponseEntity<ProjectResponse> createProject(
      @Valid @RequestBody CreateProjectRequest request) {
    ProjectResponse response = projectService.createProject(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping("/{id}")
  public ResponseEntity<ProjectResponse> getProjectById(@NotNull @PathVariable Long id) {
    ProjectResponse response = projectService.getProject(id);
    return ResponseEntity.ok(response);
  }

  @PutMapping("/{id}")
  public ResponseEntity<ProjectResponse> updateProject(
      @NotNull @PathVariable Long id, @Valid @RequestBody UpdateProjectRequest request) {
    ProjectResponse response = projectService.updateProject(id, request);
    return ResponseEntity.ok(response);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteProject(@PathVariable Long id) {
    projectService.deleteProject(id);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/{id}/members")
  public ResponseEntity<ProjectMemberResponse> addMember(
      @PathVariable Long id, @Valid @RequestBody AddMemberRequest request) {
    ProjectMemberResponse response = projectService.addMember(id, request.getUserId());
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @DeleteMapping("/{id}/members/{userId}")
  public ResponseEntity<Void> removeMember(@PathVariable Long id, @PathVariable Long userId) {
    projectService.removeMember(id, userId);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}/members")
  public ResponseEntity<Page<RichProjectMembers>> getProjectMembers(
      @PathVariable Long id, @PageableDefault(size = 10, page = 0) Pageable pageable) {
    Page<RichProjectMembers> members = projectService.getProjectMembers(id, pageable);
    return ResponseEntity.ok(members);
  }

  @GetMapping("/owner/{userId}")
  public ResponseEntity<Page<ProjectResponse>> getProjectsByOwner(
      @PathVariable Long userId, @PageableDefault(size = 10, page = 0) Pageable pageable) {
    Page<ProjectResponse> projects = projectService.getProjectsByOwner(userId, pageable);
    return ResponseEntity.ok(projects);
  }

  @GetMapping("/member/{userId}")
  public ResponseEntity<Page<ProjectResponse>> getProjectsByMembership(
      @PathVariable Long userId, @PageableDefault(size = 10, page = 0) Pageable pageable) {
    Page<ProjectResponse> projects = projectService.getProjectsByMembership(userId, pageable);
    return ResponseEntity.ok(projects);
  }
}
