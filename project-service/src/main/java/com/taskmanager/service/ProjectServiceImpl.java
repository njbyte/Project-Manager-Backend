package com.taskmanager.service;

import com.taskmanager.dto.CreateProjectRequest;
import com.taskmanager.dto.ProjectMemberResponse;
import com.taskmanager.dto.ProjectResponse;
import com.taskmanager.dto.UpdateProjectRequest;
import com.taskmanager.exception.ConflictException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.mapper.ProjectMapper;
import com.taskmanager.model.Project;
import com.taskmanager.model.ProjectMember;
import com.taskmanager.model.ProjectMemberId;
import com.taskmanager.repository.ProjectMemberRepository;
import com.taskmanager.repository.ProjectRepository;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
public class ProjectServiceImpl implements ProjectService {
  private ProjectRepository projectRepository;
  private ProjectMapper projectMapper;
  private ProjectMemberRepository projectMemberRepository;

  @Override
  @Transactional
  public ProjectResponse createProject(CreateProjectRequest request) {
    // TODO: we should get the owner from authenticated user context when auth is implemented
    Project project = projectMapper.toEntity(request);
    project = projectRepository.save(project);
    return projectMapper.toProjectResponseDto(project);
  }

  @Override
  @Transactional(readOnly = true)
  public ProjectResponse getProject(Long id) {
    Project project =
        projectRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
    return projectMapper.toProjectResponseDto(project);
  }

  @Override
  @Transactional
  public ProjectResponse updateProject(Long id, UpdateProjectRequest request) {
    Project project =
        projectRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
    project.setName(request.getName());
    project.setDescription(request.getDescription());
    Project updatedProject = projectRepository.save(project);
    return projectMapper.toProjectResponseDto(updatedProject);
  }

  @Override
  @Transactional
  public void deleteProject(Long id) {
    if (!projectRepository.existsById(id)) {
      throw new ResourceNotFoundException("Project not found with id: " + id);
    }
    projectRepository.deleteById(id);
  }

  @Override
  @Transactional
  public ProjectMemberResponse addMember(Long projectId, Long userId) {
    Project project =
        projectRepository
            .findById(projectId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Project not found with id: " + projectId));

    if (projectMemberRepository.existsByIdUserIdAndIdProjectId(userId, projectId)) {
      throw new ConflictException(
          "User " + userId + " is already a member of project " + projectId);
    }

    project.addMember(userId);
    projectRepository.save(project);

    ProjectMemberId projectMemberId = new ProjectMemberId(userId, projectId);
    ProjectMember savedMember =
        projectMemberRepository
            .findById(projectMemberId)
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        "Failed to add member with userId: "
                            + userId
                            + " to projectId: "
                            + projectId));
    return projectMapper.toProjectMemberResponseDto(savedMember);
  }

  @Override
  @Transactional
  public void removeMember(Long projectId, Long userId) {
    Project project =
        projectRepository
            .findById(projectId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Project not found with id: " + projectId));

    if (!projectMemberRepository.existsByIdUserIdAndIdProjectId(userId, projectId)) {
      throw new ResourceNotFoundException(
          "User " + userId + " is not a member of project " + projectId);
    }

    project.removeMember(userId);
    projectRepository.save(project);
  }

  @Override
  @Transactional(readOnly = true)
  public Page<ProjectMemberResponse> getProjectMembers(Long projectId, Pageable pageable) {
    if (!projectRepository.existsById(projectId)) {
      throw new ResourceNotFoundException("Project not found with id: " + projectId);
    }
    Pageable fixedPageable = PageRequest.of(pageable.getPageNumber(), 10, pageable.getSort());
    Page<ProjectMember> membersPage =
        projectMemberRepository.findByIdProjectId(projectId, fixedPageable);
    return membersPage.map(member -> projectMapper.toProjectMemberResponseDto(member));
  }
}
