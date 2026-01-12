package com.taskmanager.service;

import com.taskmanager.client.UserGrpcClient;
import com.taskmanager.dto.CreateProjectRequest;
import com.taskmanager.dto.ProjectMemberResponse;
import com.taskmanager.dto.ProjectResponse;
import com.taskmanager.dto.RichProjectMembers;
import com.taskmanager.dto.UpdateProjectRequest;
import com.taskmanager.event.NotificationEventPublisher;
import com.taskmanager.exception.ConflictException;
import com.taskmanager.exception.ForbiddenException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.grpc.GrpcUserDto;
import com.taskmanager.mapper.ProjectMapper;
import com.taskmanager.model.Project;
import com.taskmanager.model.ProjectMember;
import com.taskmanager.model.ProjectMemberId;
import com.taskmanager.repository.ProjectMemberRepository;
import com.taskmanager.repository.ProjectRepository;
import com.taskmanager.utils.context.UserContextHolder;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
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
  private UserGrpcClient userGrpcClient;
  private NotificationEventPublisher notificationEventPublisher;

  @Override
  @Transactional
  public ProjectResponse createProject(CreateProjectRequest request) {
    Long currentUserId = UserContextHolder.getUserId();
    Project project = projectMapper.toEntity(request);
    project.setOwnerId(currentUserId);
    project = projectRepository.save(project);
    
    // Automatically add the owner as a member of the project
    ProjectMember ownerMember = new ProjectMember(currentUserId, project);
    projectMemberRepository.save(ownerMember);
    
    return projectMapper.toProjectResponseDto(project);
  }

  @Override
  public ProjectResponse getProject(Long id) {
    Long currentUserId = UserContextHolder.getUserId();
    Project project =
        projectRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
    
    // Allow access if user is owner OR member of the project
    boolean isOwner = project.getOwnerId().equals(currentUserId);
    boolean isMember = projectMemberRepository.existsByIdUserIdAndIdProjectId(currentUserId, id);
    
    if (!isOwner && !isMember) {
      throw new ForbiddenException();
    }
    return projectMapper.toProjectResponseDto(project);
  }

  @Override
  public ProjectResponse updateProject(Long id, UpdateProjectRequest request) {
    Long currentUserId = UserContextHolder.getUserId();
    Project project =
        projectRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
    if (!project.getOwnerId().equals(currentUserId)) {
      throw new ForbiddenException();
    }
    project.setName(request.getName());
    project.setDescription(request.getDescription());
    Project updatedProject = projectRepository.save(project);
    return projectMapper.toProjectResponseDto(updatedProject);
  }

  @Override
  @Transactional
  public void deleteProject(Long id) {
    Long currentUserId = UserContextHolder.getUserId();
    Project project =
        projectRepository
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Project Not found"));
    if (!project.getOwnerId().equals(currentUserId)) {
      throw new ForbiddenException();
    }
    
    // Collect all member IDs before deletion
    List<Long> memberUserIds = project.getMembers().stream()
        .map(ProjectMember::getUserId)
        .collect(Collectors.toList());
    
    String projectName = project.getName();
    Long actorUserId = project.getOwnerId(); // TODO: Get from authenticated user context
    
    projectRepository.deleteById(id);
    
    // Publish Kafka event - audience is ALL members of the project
    notificationEventPublisher.publishProjectDeletedEvent(id, projectName, memberUserIds, actorUserId);
  }

  @Override
  @Transactional
  public ProjectMemberResponse addMember(Long projectId, Long userId) {
    Project project =
        projectRepository
            .findById(projectId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Project not found with id: " + projectId));

    Long currentUser = UserContextHolder.getUserId();
    if (!project.getOwnerId().equals(currentUser)) {
      throw new ForbiddenException();
    }

    if (project.getOwnerId().equals(userId)) {
      throw new ConflictException("Owner is already part of project by default.");
    }

    if (projectMemberRepository.existsByIdUserIdAndIdProjectId(userId, projectId)) {
      throw new ConflictException(
          "User " + userId + " is already a member of project " + projectId);
    }

    // make sure the user exists
    if (!userGrpcClient.userExists(userId)) {
      throw new ResourceNotFoundException("User not found with id " + userId);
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
    
    // Publish Kafka event - audience is ONLY the added member
    // TODO: Get actorUserId from authenticated user context when auth is implemented
    Long actorUserId = project.getOwnerId(); // For now, assume the owner is the actor
    notificationEventPublisher.publishMemberAddedEvent(
        projectId,
        userId,
        actorUserId,
        project.getName()
    );
    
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

    Long currentUser = UserContextHolder.getUserId();
    if (!project.getOwnerId().equals(currentUser)) {
      throw new ForbiddenException();
    }

    if (!projectMemberRepository.existsByIdUserIdAndIdProjectId(userId, projectId)) {
      throw new ResourceNotFoundException(
          "User " + userId + " is not a member of project " + projectId);
    }

    project.removeMember(userId);
    projectRepository.save(project);

    // Publish Kafka event - audience is ONLY the removed user
    // TODO: Get actorUserId from authenticated user context when auth is implemented
    Long actorUserId = project.getOwnerId(); // For now, assume the owner is the actor
    notificationEventPublisher.publishMemberRemovedEvent(
        projectId, 
        userId, 
        actorUserId, 
        project.getName()
    );
  }

  @Override
  @Transactional(readOnly = true)
  public Page<RichProjectMembers> getProjectMembers(Long projectId, Pageable pageable) {
    Project project =
        projectRepository
            .findById(projectId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Project not found with id: " + projectId));

    Long currentUserId = UserContextHolder.getUserId();
    
    // Allow access if user is owner OR member of the project
    boolean isOwner = project.getOwnerId().equals(currentUserId);
    boolean isMember = projectMemberRepository.existsByIdUserIdAndIdProjectId(currentUserId, projectId);
    
    if (!isOwner && !isMember) {
      throw new ForbiddenException();
    }

    Pageable fixedPageable = PageRequest.of(pageable.getPageNumber(), 10, pageable.getSort());
    Page<ProjectMember> membersPage =
        projectMemberRepository.findByIdProjectId(projectId, fixedPageable);

    // Extract userIds
    List<Long> userIds =
        membersPage.stream().map(ProjectMember::getUserId).collect(Collectors.toList());

    // 3. gRPC Call (One call for all members)
    Map<Long, GrpcUserDto> userMap = userGrpcClient.fetchUsersBatch(userIds);

    return membersPage.map(
        member -> {
          GrpcUserDto grpcUser = userMap.get(member.getUserId());
          String firstName = "Unknown";
          String lastName = "User";
          String email = "N/A";

          // Only extract data if the user actually exists in the map
          if (grpcUser != null) {
            firstName = grpcUser.getFirstName();
            lastName = grpcUser.getLastName();
            email = grpcUser.getEmail();
          }
          return RichProjectMembers.builder()
              .projectId(member.getProjectId())
              .userId(member.getUserId())
              .firstName(firstName)
              .lastName(lastName)
              .email(email)
              .addedAt(member.getAddedAt())
              .build();
        });
  }

  @Override
  public Page<ProjectResponse> getProjectsByOwner(Long ownerId, Pageable pageable) {
    Page<Project> projects = projectRepository.findByOwnerId(ownerId, pageable);
    return projects.map(projectMapper::toProjectResponseDto);
  }

  @Override
  @Transactional(readOnly = true)
  public Page<ProjectResponse> getProjectsByMembership(Long userId, Pageable pageable) {
    Page<Project> projects = projectRepository.findProjectsWhereMemberButNotOwner(userId, pageable);
    return projects.map(projectMapper::toProjectResponseDto);
  }
}
