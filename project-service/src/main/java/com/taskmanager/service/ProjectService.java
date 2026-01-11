package com.taskmanager.service;

import com.taskmanager.dto.CreateProjectRequest;
import com.taskmanager.dto.ProjectMemberResponse;
import com.taskmanager.dto.ProjectResponse;
import com.taskmanager.dto.RichProjectMembers;
import com.taskmanager.dto.UpdateProjectRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProjectService {
  ProjectResponse createProject(CreateProjectRequest request);

  ProjectResponse getProject(Long id);

  ProjectResponse updateProject(Long id, UpdateProjectRequest request);

  void deleteProject(Long id);

  ProjectMemberResponse addMember(Long projectId, Long userId);

  void removeMember(Long projectId, Long userId);

  Page<RichProjectMembers> getProjectMembers(Long projectId, Pageable pageable);

  Page<ProjectResponse> getProjectsByOwner(Long ownerId, Pageable pageable);

  Page<ProjectResponse> getProjectsByMembership(Long userId, Pageable pageable);
}
