package com.taskmanager.service;

import com.taskmanager.dtos.CreateProjectRequest;
import com.taskmanager.dtos.ProjectMemberResponse;
import com.taskmanager.dtos.ProjectResponse;
import com.taskmanager.dtos.UpdateProjectRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProjectService {
  ProjectResponse createProject(CreateProjectRequest request);

  ProjectResponse getProject(Long id);

  ProjectResponse updateProject(Long id, UpdateProjectRequest request);

  void deleteProject(Long id);

  ProjectMemberResponse addMember(Long projectId, Long userId);

  void removeMember(Long projectId, Long userId);

  Page<ProjectMemberResponse> getProjectMembers(Long projectId, Pageable pageable);
}
