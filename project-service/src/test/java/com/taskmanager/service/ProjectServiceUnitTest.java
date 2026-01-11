package com.taskmanager.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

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
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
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
  private ProjectResponse testProjectResponse;
  private ProjectMemberResponse testMemberResponse;

  // Static mock for UserContextHolder
  private MockedStatic<UserContextHolder> userContextHolderMock;
  private final Long OWNER_ID = 1L;
  private final Long OTHER_USER_ID = 99L;

  @BeforeEach
  void setUp() {
    // Initialize Static Mock
    userContextHolderMock = mockStatic(UserContextHolder.class);

    testProject = new Project("Test Project", "Description", OWNER_ID);
    testProject.setId(1L);
    testProject.setCreatedAt(LocalDateTime.now());
    testProject.setUpdatedAt(LocalDateTime.now());

    testMember = new ProjectMember(2L, testProject);
    testMember.setAddedAt(LocalDateTime.now());

    testProjectResponse = new ProjectResponse();
    testProjectResponse.setId(1L);
    testProjectResponse.setName("Test Project");
    testProjectResponse.setDescription("Description");
    testProjectResponse.setOwnerId(OWNER_ID);

    testMemberResponse = new ProjectMemberResponse();
    testMemberResponse.setUserId(2L);
    testMemberResponse.setProjectId(1L);
  }

  @AfterEach
  void tearDown() {
    // Close the static mock after every test to prevent leaks
    userContextHolderMock.close();
  }

  // --- Create Project Tests ---

  @Test
  void createProject_ValidRequest_ReturnsProjectResponse() {
    CreateProjectRequest request = new CreateProjectRequest("New Project", "Description");

    // Mock Current User
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OWNER_ID);

    when(projectMapper.toEntity(any(CreateProjectRequest.class))).thenReturn(testProject);
    when(projectRepository.save(any(Project.class))).thenReturn(testProject);
    when(projectMemberRepository.save(any(ProjectMember.class))).thenReturn(testMember);
    when(projectMapper.toProjectResponseDto(any(Project.class))).thenReturn(testProjectResponse);

    ProjectResponse response = projectService.createProject(request);

    assertNotNull(response);
    assertEquals(testProject.getId(), response.getId());
    assertEquals(OWNER_ID, response.getOwnerId()); // Verify owner is set from context
    verify(projectRepository).save(any(Project.class));
    verify(projectMemberRepository).save(any(ProjectMember.class)); // Verify owner is added as member
  }

  // --- Get Project Tests ---

  @Test
  void getProject_ExistingId_AndOwner_ReturnsProjectResponse() {
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OWNER_ID);
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));
    when(projectMapper.toProjectResponseDto(testProject)).thenReturn(testProjectResponse);

    ProjectResponse response = projectService.getProject(1L);

    assertNotNull(response);
    assertEquals(testProject.getId(), response.getId());
  }

  @Test
  void getProject_ExistingId_ButNotOwner_ThrowsForbiddenException() {
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OTHER_USER_ID);
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));

    assertThrows(ForbiddenException.class, () -> projectService.getProject(1L));
  }

  @Test
  void getProject_NonExistingId_ThrowsResourceNotFoundException() {
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OWNER_ID);
    when(projectRepository.findById(999L)).thenReturn(Optional.empty());

    assertThrows(ResourceNotFoundException.class, () -> projectService.getProject(999L));
  }

  // --- Update Project Tests ---

  @Test
  void updateProject_ExistingId_AndOwner_ReturnsUpdatedResponse() {
    UpdateProjectRequest request = new UpdateProjectRequest("Updated", "Desc");
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OWNER_ID);

    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));
    when(projectRepository.save(any(Project.class))).thenReturn(testProject);
    when(projectMapper.toProjectResponseDto(any(Project.class))).thenReturn(testProjectResponse);

    ProjectResponse response = projectService.updateProject(1L, request);

    assertNotNull(response);
    verify(projectRepository).save(testProject);
  }

  @Test
  void updateProject_NotOwner_ThrowsForbiddenException() {
    UpdateProjectRequest request = new UpdateProjectRequest("Updated", "Desc");
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OTHER_USER_ID);
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));

    assertThrows(ForbiddenException.class, () -> projectService.updateProject(1L, request));
    verify(projectRepository, never()).save(any(Project.class));
  }

  @Test
  void updateProject_NonExistingId_ThrowsResourceNotFoundException() {
    UpdateProjectRequest request = new UpdateProjectRequest("Updated", "Desc");
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OWNER_ID);
    when(projectRepository.findById(999L)).thenReturn(Optional.empty());

    assertThrows(
        ResourceNotFoundException.class, () -> projectService.updateProject(999L, request));
  }

  // --- Delete Project Tests ---

  @Test
  void deleteProject_ExistingId_AndOwner_DeletesProject() {
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OWNER_ID);
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));
    doNothing().when(projectRepository).deleteById(1L);

    projectService.deleteProject(1L);

    verify(projectRepository).deleteById(1L);
  }

  @Test
  void deleteProject_NotOwner_ThrowsForbiddenException() {
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OTHER_USER_ID);
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));

    assertThrows(ForbiddenException.class, () -> projectService.deleteProject(1L));
    // Assert - when ForbiddenException is thrown, deleteById should never be called
    verify(projectRepository, times(1)).findById(1L);
    verify(projectRepository, never()).deleteById(anyLong());
    verify(notificationEventPublisher, never()).publishProjectDeletedEvent(
        anyLong(), any(), anyList(), anyLong());
  }

  @Test
  void deleteProject_NonExistingId_ThrowsResourceNotFoundException() {
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OWNER_ID);
    // Arrange
    when(projectRepository.findById(999L)).thenReturn(Optional.empty());

    assertThrows(ResourceNotFoundException.class, () -> projectService.deleteProject(999L));
    verify(projectRepository, times(1)).findById(999L);
    verify(projectRepository, never()).deleteById(anyLong());
  }

  // --- Add Member Tests ---

  @Test
  void addMember_ValidRequest_AndOwner_ReturnsResponse() {
    Long userIdToAdd = 2L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OWNER_ID);

    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));
    when(projectMemberRepository.existsByIdUserIdAndIdProjectId(userIdToAdd, 1L)).thenReturn(false);
    when(userGrpcClient.userExists(userIdToAdd)).thenReturn(true);
    when(projectRepository.save(any(Project.class))).thenReturn(testProject);
    // Mock retrieval of the saved member
    when(projectMemberRepository.findById(any(ProjectMemberId.class)))
        .thenReturn(Optional.of(testMember));
    when(projectMapper.toProjectMemberResponseDto(testMember)).thenReturn(testMemberResponse);

    ProjectMemberResponse response = projectService.addMember(1L, userIdToAdd);

    assertNotNull(response);
    verify(projectRepository).save(testProject);
  }

  @Test
  void addMember_NotOwner_ThrowsForbiddenException() {
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OTHER_USER_ID);
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));

    assertThrows(ForbiddenException.class, () -> projectService.addMember(1L, 2L));
    verify(projectRepository, never()).save(any(Project.class));
  }

  @Test
  void addMember_MemberAlreadyExists_ThrowsConflictException() {
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OWNER_ID);
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));
    when(projectMemberRepository.existsByIdUserIdAndIdProjectId(2L, 1L)).thenReturn(true);

    assertThrows(ConflictException.class, () -> projectService.addMember(1L, 2L));
  }

  @Test
  void addMember_ProjectNotFound_ThrowsResourceNotFoundException() {
    when(projectRepository.findById(999L)).thenReturn(Optional.empty());

    assertThrows(ResourceNotFoundException.class, () -> projectService.addMember(999L, 2L));
  }

  // --- Remove Member Tests ---

  @Test
  void removeMember_ValidRequest_AndOwner_RemovesMember() {
    Long userIdToRemove = 2L;
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OWNER_ID);

    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));
    when(projectMemberRepository.existsByIdUserIdAndIdProjectId(userIdToRemove, 1L))
        .thenReturn(true);
    when(projectRepository.save(any(Project.class))).thenReturn(testProject);

    projectService.removeMember(1L, userIdToRemove);

    verify(projectRepository).save(testProject);
  }

  @Test
  void removeMember_NotOwner_ThrowsForbiddenException() {
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OTHER_USER_ID);
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));

    assertThrows(ForbiddenException.class, () -> projectService.removeMember(1L, 2L));
    verify(projectRepository, never()).save(any(Project.class));
  }

  @Test
  void removeMember_MemberNotFound_ThrowsResourceNotFoundException() {
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OWNER_ID);
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));
    when(projectMemberRepository.existsByIdUserIdAndIdProjectId(99L, 1L)).thenReturn(false);

    assertThrows(ResourceNotFoundException.class, () -> projectService.removeMember(1L, 99L));
  }

  // --- Get Project Members Tests ---

  @Test
  void getProjectMembers_AndOwner_ReturnsList() {
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OWNER_ID);

    ProjectMember member1 = new ProjectMember(20L, testProject);
    Pageable pageable = PageRequest.of(0, 10);
    Page<ProjectMember> memberPage = new PageImpl<>(List.of(member1), pageable, 1);

    // FIX: Service calls findById on project repo first to check ownership
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));
    when(projectMemberRepository.findByIdProjectId(eq(1L), any(Pageable.class)))
        .thenReturn(memberPage);

    GrpcUserDto grpcUser =
        GrpcUserDto.newBuilder()
            .setId(20L)
            .setFirstName("John")
            .setLastName("Doe")
            .setEmail("john@test.com")
            .build();
    Map<Long, GrpcUserDto> userMap = new HashMap<>();
    userMap.put(20L, grpcUser);

    when(userGrpcClient.fetchUsersBatch(anyList())).thenReturn(userMap);

    Page<RichProjectMembers> result = projectService.getProjectMembers(1L, pageable);

    assertEquals(1, result.getContent().size());
    assertEquals("John", result.getContent().get(0).getFirstName());
  }

  @Test
  void getProjectMembers_NotOwner_ThrowsForbiddenException() {
    userContextHolderMock.when(UserContextHolder::getUserId).thenReturn(OTHER_USER_ID);
    when(projectRepository.findById(1L)).thenReturn(Optional.of(testProject));

    assertThrows(
        ForbiddenException.class,
        () -> projectService.getProjectMembers(1L, PageRequest.of(0, 10)));
  }

  @Test
  void getProjectMembers_ProjectNotFound_ThrowsResourceNotFoundException() {
    when(projectRepository.findById(999L)).thenReturn(Optional.empty());

    assertThrows(
        ResourceNotFoundException.class,
        () -> projectService.getProjectMembers(999L, PageRequest.of(0, 10)));
  }

  // --- Get Projects By Owner Tests ---

  @Test
  void getProjectsByOwner_ValidOwnerId_ReturnsPage() {
    // Arrange
    Long ownerId = OWNER_ID;
    Pageable pageable = PageRequest.of(0, 10);
    Page<Project> projectPage = new PageImpl<>(List.of(testProject), pageable, 1);

    when(projectRepository.findByOwnerId(ownerId, pageable)).thenReturn(projectPage);
    when(projectMapper.toProjectResponseDto(testProject)).thenReturn(testProjectResponse);

    // Act
    Page<ProjectResponse> result = projectService.getProjectsByOwner(ownerId, pageable);

    // Assert
    assertEquals(1, result.getTotalElements());
    assertEquals(testProjectResponse.getId(), result.getContent().get(0).getId());
    verify(projectRepository, times(1)).findByOwnerId(ownerId, pageable);
    verify(projectMapper, times(1)).toProjectResponseDto(testProject);
  }

  @Test
  void getProjectsByOwner_NoProjects_ReturnsEmptyPage() {
    // Arrange
    Long ownerId = OTHER_USER_ID;
    Pageable pageable = PageRequest.of(0, 10);
    Page<Project> emptyPage = new PageImpl<>(List.of(), pageable, 0);

    when(projectRepository.findByOwnerId(ownerId, pageable)).thenReturn(emptyPage);

    // Act
    Page<ProjectResponse> result = projectService.getProjectsByOwner(ownerId, pageable);

    // Assert
    assertEquals(0, result.getTotalElements());
    assertTrue(result.getContent().isEmpty());
    verify(projectRepository, times(1)).findByOwnerId(ownerId, pageable);
  }

  // --- Get Projects By Membership Tests ---

  @Test
  void getProjectsByMembership_UserIsMemberButNotOwner_ReturnsPage() {
    // Arrange
    Long userId = 2L;
    Pageable pageable = PageRequest.of(0, 10);

    Project projectWhereUserIsMember = new Project("Other Project", "Description", 5L);
    projectWhereUserIsMember.setId(2L);
    projectWhereUserIsMember.setCreatedAt(LocalDateTime.now());
    projectWhereUserIsMember.setUpdatedAt(LocalDateTime.now());

    Page<Project> projectPage = new PageImpl<>(List.of(projectWhereUserIsMember), pageable, 1);

    ProjectResponse memberProjectResponse = new ProjectResponse();
    memberProjectResponse.setId(2L);
    memberProjectResponse.setName("Other Project");
    memberProjectResponse.setDescription("Description");
    memberProjectResponse.setOwnerId(5L);

    when(projectRepository.findProjectsWhereMemberButNotOwner(userId, pageable))
        .thenReturn(projectPage);
    when(projectMapper.toProjectResponseDto(projectWhereUserIsMember))
        .thenReturn(memberProjectResponse);

    // Act
    Page<ProjectResponse> result = projectService.getProjectsByMembership(userId, pageable);

    // Assert
    assertEquals(1, result.getTotalElements());
    assertEquals(2L, result.getContent().get(0).getId());
    assertEquals(5L, result.getContent().get(0).getOwnerId());
    assertNotEquals(userId, result.getContent().get(0).getOwnerId());
    verify(projectRepository, times(1)).findProjectsWhereMemberButNotOwner(userId, pageable);
  }

  @Test
  void getProjectsByMembership_UserIsNotMemberOfAnyProject_ReturnsEmptyPage() {
    // Arrange
    Long userId = OTHER_USER_ID;
    Pageable pageable = PageRequest.of(0, 10);
    Page<Project> emptyPage = new PageImpl<>(List.of(), pageable, 0);

    when(projectRepository.findProjectsWhereMemberButNotOwner(userId, pageable))
        .thenReturn(emptyPage);

    // Act
    Page<ProjectResponse> result = projectService.getProjectsByMembership(userId, pageable);

    // Assert
    assertEquals(0, result.getTotalElements());
    assertTrue(result.getContent().isEmpty());
    verify(projectRepository, times(1)).findProjectsWhereMemberButNotOwner(userId, pageable);
  }
}
