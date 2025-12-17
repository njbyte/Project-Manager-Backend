package com.taskmanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.client.UserGrpcClient;
import com.taskmanager.dto.CreateProjectRequest;
import com.taskmanager.dto.ProjectMemberResponse;
import com.taskmanager.dto.ProjectResponse;
import com.taskmanager.dto.RichProjectMembers;
import com.taskmanager.dto.UpdateProjectRequest;
import com.taskmanager.event.NotificationEventPublisher;
import com.taskmanager.exception.ConflictException;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.grpc.GrpcUserDto;
import com.taskmanager.mapper.ProjectMapper;
import com.taskmanager.model.Project;
import com.taskmanager.model.ProjectMember;
import com.taskmanager.model.ProjectMemberId;
import com.taskmanager.repository.ProjectMemberRepository;
import com.taskmanager.repository.ProjectRepository;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

  @Mock private ProjectRepository projectRepository;
  @Mock private ProjectMemberRepository projectMemberRepository;
  @Mock private ProjectMapper projectMapper;
  @Mock private UserGrpcClient userGrpcClient;
  @Mock private NotificationEventPublisher notificationEventPublisher;
  @InjectMocks private ProjectServiceImpl projectService;

  private Project testProject;
  private ProjectMember testMember;

  // Add DTOs for mocking mapper responses
  private ProjectResponse testProjectResponse;
  private ProjectMemberResponse testMemberResponse;

  @BeforeEach
  void setUp() {
    testProject = new Project("Test Project", "Description", 1L);
    testProject.setId(1L);
    testProject.setCreatedAt(LocalDateTime.now());
    testProject.setUpdatedAt(LocalDateTime.now());

    testMember = new ProjectMember(2L, testProject);
    testMember.setAddedAt(LocalDateTime.now());

    // Initialize DTOs with same data as Entities for assertions
    testProjectResponse = new ProjectResponse();
    testProjectResponse.setId(1L);
    testProjectResponse.setName("Test Project");
    testProjectResponse.setDescription("Description");
    testProjectResponse.setOwnerId(1L);

    testMemberResponse = new ProjectMemberResponse();
    testMemberResponse.setUserId(2L);
    testMemberResponse.setProjectId(1L);
  }

  @Test
  void createProject_ValidRequest_ReturnsProjectResponse() {
    // Arrange
    CreateProjectRequest request = new CreateProjectRequest("New Project", "Description", 1L);

    when(projectMapper.toEntity(any(CreateProjectRequest.class))).thenReturn(testProject);
    when(projectRepository.save(any(Project.class))).thenReturn(testProject);
    // FIX: Mock the mapper conversion to DTO
    when(projectMapper.toProjectResponseDto(any(Project.class))).thenReturn(testProjectResponse);

    // Act
    ProjectResponse response = projectService.createProject(request);

    // Assert
    assertNotNull(response);
    assertEquals(testProject.getId(), response.getId());
    assertEquals(testProject.getName(), response.getName());
    verify(projectRepository, times(1)).save(any(Project.class));
  }

  @Test
  void getProject_ExistingId_ReturnsProjectResponse() {
    // Arrange
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));
    // FIX: Mock the mapper conversion to DTO
    when(projectMapper.toProjectResponseDto(testProject)).thenReturn(testProjectResponse);

    // Act
    ProjectResponse response = projectService.getProject(1L);

    // Assert
    assertNotNull(response);
    assertEquals(testProject.getId(), response.getId());
    assertEquals(testProject.getName(), response.getName());
    verify(projectRepository, times(1)).findById(1L);
  }

  @Test
  void getProject_NonExistingId_ThrowsResourceNotFoundException() {
    // Arrange
    when(projectRepository.findById(999L)).thenReturn(Optional.empty());

    // Act & Assert
    ResourceNotFoundException exception =
        assertThrows(ResourceNotFoundException.class, () -> projectService.getProject(999L));

    assertEquals("Project not found with id: 999", exception.getMessage());
    verify(projectRepository, times(1)).findById(999L);
  }

  @Test
  void updateProject_ExistingId_ReturnsUpdatedProjectResponse() {
    // Arrange
    UpdateProjectRequest request = new UpdateProjectRequest("Updated Name", "Updated Description");
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));
    when(projectRepository.save(any(Project.class))).thenReturn(testProject);
    // FIX: Mock the mapper conversion to DTO
    when(projectMapper.toProjectResponseDto(any(Project.class))).thenReturn(testProjectResponse);

    // Act
    ProjectResponse response = projectService.updateProject(1L, request);

    // Assert
    assertNotNull(response);
    verify(projectRepository, times(1)).findById(1L);
    verify(projectRepository, times(1)).save(testProject);
  }

  @Test
  void updateProject_NonExistingId_ThrowsResourceNotFoundException() {
    // Arrange
    UpdateProjectRequest request = new UpdateProjectRequest("Updated Name", "Updated Description");
    when(projectRepository.findById(999L)).thenReturn(Optional.empty());

    // Act & Assert
    assertThrows(
        ResourceNotFoundException.class, () -> projectService.updateProject(999L, request));
    verify(projectRepository, times(1)).findById(999L);
    verify(projectRepository, never()).save(any(Project.class));
  }

  @Test
  void deleteProject_ExistingId_DeletesProject() {
    // Arrange
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));
    doNothing().when(projectRepository).deleteById(1L);

    // Act
    projectService.deleteProject(1L);

    // Assert
    verify(projectRepository, times(1)).findById(1L);
    verify(projectRepository, times(1)).deleteById(1L);
    verify(notificationEventPublisher, times(1)).publishProjectDeletedEvent(
        anyLong(), any(), anyList(), anyLong());
  }

  @Test
  void deleteProject_NonExistingId_ThrowsResourceNotFoundException() {
    // Arrange
    when(projectRepository.findById(999L)).thenReturn(Optional.empty());

    // Act & Assert
    assertThrows(ResourceNotFoundException.class, () -> projectService.deleteProject(999L));
    verify(projectRepository, times(1)).findById(999L);
    verify(projectRepository, never()).deleteById(anyLong());
  }

  @Test
  void addMember_ValidRequest_ReturnsProjectMemberResponse() {
    // Arrange
    Long projectId = 1L;
    Long userId = 2L;

    when(projectRepository.findById(projectId)).thenReturn(Optional.of(testProject));
    when(projectMemberRepository.existsByIdUserIdAndIdProjectId(userId, projectId))
        .thenReturn(false);
    when(projectRepository.save(any(Project.class))).thenReturn(testProject);
    when(projectMemberRepository.findById(any(ProjectMemberId.class)))
        .thenReturn(Optional.of(testMember));

    // FIX: Mock the mapper conversion to Member DTO
    when(projectMapper.toProjectMemberResponseDto(testMember)).thenReturn(testMemberResponse);

    // Act
    ProjectMemberResponse response = projectService.addMember(projectId, userId);

    // Assert
    assertNotNull(response);
    assertEquals(userId, response.getUserId());
    assertEquals(projectId, response.getProjectId());
    verify(projectRepository, times(1)).findById(projectId);
    verify(projectMemberRepository, times(1)).existsByIdUserIdAndIdProjectId(userId, projectId);
    verify(projectRepository, times(1)).save(testProject);
  }

  @Test
  void addMember_ProjectNotFound_ThrowsResourceNotFoundException() {
    // Arrange
    when(projectRepository.findById(999L)).thenReturn(Optional.empty());

    // Act & Assert
    assertThrows(ResourceNotFoundException.class, () -> projectService.addMember(999L, 2L));
    verify(projectRepository, times(1)).findById(999L);
    verify(projectMemberRepository, never()).save(any(ProjectMember.class));
  }

  @Test
  void addMember_MemberAlreadyExists_ThrowsConflictException() {
    // Arrange
    Long projectId = 1L;
    Long userId = 2L;

    when(projectRepository.findById(projectId)).thenReturn(Optional.of(testProject));
    when(projectMemberRepository.existsByIdUserIdAndIdProjectId(userId, projectId))
        .thenReturn(true);

    // Act & Assert
    ConflictException exception =
        assertThrows(ConflictException.class, () -> projectService.addMember(projectId, userId));

    assertTrue(exception.getMessage().contains("already a member"));
    verify(projectRepository, times(1)).findById(projectId);
    verify(projectMemberRepository, times(1)).existsByIdUserIdAndIdProjectId(userId, projectId);
    verify(projectRepository, never()).save(any(Project.class));
  }

  @Test
  void removeMember_ValidRequest_RemovesMember() {
    // Arrange
    Long projectId = 1L;
    Long userId = 2L;

    when(projectRepository.findById(projectId)).thenReturn(Optional.of(testProject));
    when(projectMemberRepository.existsByIdUserIdAndIdProjectId(userId, projectId))
        .thenReturn(true);
    when(projectRepository.save(any(Project.class))).thenReturn(testProject);

    // Act
    projectService.removeMember(projectId, userId);

    // Assert
    verify(projectRepository, times(1)).findById(projectId);
    verify(projectMemberRepository, times(1)).existsByIdUserIdAndIdProjectId(userId, projectId);
    verify(projectRepository, times(1)).save(testProject);
  }

  @Test
  void removeMember_ProjectNotFound_ThrowsResourceNotFoundException() {
    // Arrange
    when(projectRepository.findById(999L)).thenReturn(Optional.empty());

    // Act & Assert
    assertThrows(ResourceNotFoundException.class, () -> projectService.removeMember(999L, 2L));
    verify(projectRepository, times(1)).findById(999L);
  }

  @Test
  void removeMember_MemberNotFound_ThrowsResourceNotFoundException() {
    // Arrange
    Long projectId = 1L;
    Long userId = 999L;

    when(projectRepository.findById(projectId)).thenReturn(Optional.of(testProject));
    when(projectMemberRepository.existsByIdUserIdAndIdProjectId(userId, projectId))
        .thenReturn(false);

    // Act & Assert
    ResourceNotFoundException exception =
        assertThrows(
            ResourceNotFoundException.class, () -> projectService.removeMember(projectId, userId));

    assertTrue(exception.getMessage().contains("not a member"));
    verify(projectRepository, times(1)).findById(projectId);
    verify(projectMemberRepository, times(1)).existsByIdUserIdAndIdProjectId(userId, projectId);
    verify(projectRepository, never()).save(any(Project.class));
  }

  @Test
  void getProjectMembers_ExistingProjectId_ReturnsMemberList() {
    // Arrange
    Long userId = 20L;
    Long userId2 = 30L;

    ProjectMember member1 = new ProjectMember(userId, testProject);
    member1.setAddedAt(LocalDateTime.now());
    ProjectMember member2 = new ProjectMember(userId2, testProject);
    member2.setAddedAt(LocalDateTime.now());
    Pageable pageable = PageRequest.of(0, 10);
    Page<ProjectMember> memberPage = new PageImpl<>(List.of(member1, member2), pageable, 2);

    when(projectRepository.existsById(1L)).thenReturn(true);
    when(projectMemberRepository.findByIdProjectId(1L, pageable)).thenReturn(memberPage);

    GrpcUserDto grpcUser1 =
        GrpcUserDto.newBuilder()
            .setId(userId)
            .setFirstName("John")
            .setLastName("Doe")
            .setEmail("john@test.com")
            .build();

    // Assume user 2 is missing in User Service (simulating deleted user)
    Map<Long, GrpcUserDto> userMap = new HashMap<>();
    userMap.put(userId, grpcUser1);

    when(userGrpcClient.fetchUsersBatch(anyList())).thenReturn(userMap);

    // Act
    Page<RichProjectMembers> result = projectService.getProjectMembers(1L, pageable);

    // Assert
    assertEquals(2, result.getContent().size());
    RichProjectMembers response1 =
        result.stream().filter(r -> r.getUserId().equals(userId)).findFirst().orElseThrow();
    assertEquals("John", response1.getFirstName());
    assertEquals("Doe", response1.getLastName());

    RichProjectMembers response2 =
        result.stream().filter(r -> r.getUserId().equals(userId2)).findFirst().orElseThrow();
    assertEquals("Unknown", response2.getFirstName());
    assertEquals("User", response2.getLastName());
    assertEquals("N/A", response2.getEmail());
  }

  @Test
  void getProjectMembers_ShouldThrowException_WhenProjectNotFound() {
    // Arrange
    Long projectId = 999L;
    when(projectRepository.existsById(projectId)).thenReturn(false);

    // Act & Assert
    assertThrows(
        ResourceNotFoundException.class,
        () -> {
          projectService.getProjectMembers(projectId, PageRequest.of(0, 10));
        });
  }
}
