package com.taskmanager.service;

import com.taskmanager.dto.CreateProjectRequest;
import com.taskmanager.dto.ProjectMemberResponse;
import com.taskmanager.dto.ProjectResponse;
import com.taskmanager.dto.UpdateProjectRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public class ProjectServiceImpl implements ProjectService {

  public ProjectResponse createProject(CreateProjectRequest request) {
    return null;
  }

  public ProjectResponse getProject(Long id) {
    return null;
  }

  public ProjectResponse updateProject(Long id, UpdateProjectRequest request) {
    return null;
  }

  public void deleteProject(Long id) {}

  public ProjectMemberResponse addMember(Long projectId, Long userId) {
    return null;
  }

  public void removeMember(Long projectId, Long userId) {}

  public Page<ProjectMemberResponse> getProjectMembers(Long projectId, Pageable pageable) {
    return null;
  }
}
