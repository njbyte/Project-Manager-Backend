package com.taskmanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.time.LocalDateTime;
import java.util.List;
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
    when(projectRepository.existsById(1L)).thenReturn(true);
    doNothing().when(projectRepository).deleteById(1L);

    // Act
    projectService.deleteProject(1L);

    // Assert
    verify(projectRepository, times(1)).existsById(1L);
    verify(projectRepository, times(1)).deleteById(1L);
  }

  @Test
  void deleteProject_NonExistingId_ThrowsResourceNotFoundException() {
    // Arrange
    when(projectRepository.existsById(999L)).thenReturn(false);

    // Act & Assert
    assertThrows(ResourceNotFoundException.class, () -> projectService.deleteProject(999L));
    verify(projectRepository, times(1)).existsById(999L);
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
  void getProjectMembers_ValidRequest_ReturnsPagedMembers() {
    // Arrange
    Long projectId = 1L;
    Pageable pageable = PageRequest.of(0, 10);
    List<ProjectMember> members = List.of(testMember);
    Page<ProjectMember> membersPage = new PageImpl<>(members, pageable, members.size());

    when(projectRepository.existsById(projectId)).thenReturn(true);
    when(projectMemberRepository.findByIdProjectId(projectId, pageable)).thenReturn(membersPage);
    // FIX: Mock the mapper conversion to Member DTO for the page content
    when(projectMapper.toProjectMemberResponseDto(any(ProjectMember.class)))
        .thenReturn(testMemberResponse);

    // Act
    Page<ProjectMemberResponse> response = projectService.getProjectMembers(projectId, pageable);

    // Assert
    assertNotNull(response);
    assertEquals(1, response.getTotalElements());
    assertEquals(1, response.getContent().size());
    assertEquals(testMember.getUserId(), response.getContent().get(0).getUserId());
    verify(projectRepository, times(1)).existsById(projectId);
    verify(projectMemberRepository, times(1)).findByIdProjectId(projectId, pageable);
  }

  @Test
  void getProjectMembers_ProjectNotFound_ThrowsResourceNotFoundException() {
    // Arrange
    Pageable pageable = PageRequest.of(0, 10);
    when(projectRepository.existsById(999L)).thenReturn(false);

    // Act & Assert
    assertThrows(
        ResourceNotFoundException.class, () -> projectService.getProjectMembers(999L, pageable));
    verify(projectRepository, times(1)).existsById(999L);
    verify(projectMemberRepository, never()).findByIdProjectId(anyLong(), any(Pageable.class));
  }
}
