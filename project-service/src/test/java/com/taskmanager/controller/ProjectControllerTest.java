package com.taskmanager.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanager.dto.AddMemberRequest;
import com.taskmanager.dto.CreateProjectRequest;
import com.taskmanager.dto.ProjectMemberResponse;
import com.taskmanager.dto.ProjectResponse;
import com.taskmanager.dto.RichProjectMembers;
import com.taskmanager.dto.UpdateProjectRequest;
import com.taskmanager.exception.ConflictException;
import com.taskmanager.exception.GlobalExceptionHandler;
import com.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.service.ProjectServiceImpl;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProjectController.class)
@Import(GlobalExceptionHandler.class)
public class ProjectControllerTest {
  @Autowired private MockMvc mockMvc;

  @Autowired private ObjectMapper objectMapper;

  @MockitoBean private ProjectServiceImpl projectService;

  private ProjectResponse projectResponse;
  private CreateProjectRequest createRequest;
  private UpdateProjectRequest updateRequest;

  @BeforeEach
  void setUp() {
    projectResponse =
        new ProjectResponse(
            1L, "Test Project", "Description", 1L, LocalDateTime.now(), LocalDateTime.now());

    createRequest = new CreateProjectRequest("Test Project", "Description");
    updateRequest = new UpdateProjectRequest("Updated Project", "Updated Description");
  }

  @Test
  void createProject_ValidRequest_ReturnsCreated() throws Exception {
    // Arrange
    when(projectService.createProject(any(CreateProjectRequest.class))).thenReturn(projectResponse);

    // Act & Assert
    mockMvc
        .perform(
            post("/api/v1/projects")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createRequest)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.name").value("Test Project"))
        .andExpect(jsonPath("$.ownerId").value(1));

    verify(projectService, times(1)).createProject(any(CreateProjectRequest.class));
  }

  @Test
  void createProject_InvalidRequest_ReturnsBadRequest() throws Exception {
    // Arrange
    CreateProjectRequest invalidRequest = new CreateProjectRequest(null, "Description");

    // Act & Assert
    mockMvc
        .perform(
            post("/api/v1/projects")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
        .andExpect(status().isBadRequest());

    verify(projectService, times(0)).createProject(any(CreateProjectRequest.class));
  }

  @Test
  void getProject_ExistingId_ReturnsOk() throws Exception {
    // Arrange
    when(projectService.getProject(1L)).thenReturn(projectResponse);

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/projects/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.name").value("Test Project"));

    verify(projectService, times(1)).getProject(1L);
  }

  @Test
  void getProject_NonExistingId_ReturnsNotFound() throws Exception {
    // Arrange
    when(projectService.getProject(999L))
        .thenThrow(new ResourceNotFoundException("Project not found with id: 999"));

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/projects/999"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("Project not found with id: 999"));

    verify(projectService, times(1)).getProject(999L);
  }

  @Test
  void updateProject_ValidRequest_ReturnsOk() throws Exception {
    // Arrange
    when(projectService.updateProject(eq(1L), any(UpdateProjectRequest.class)))
        .thenReturn(projectResponse);

    // Act & Assert
    mockMvc
        .perform(
            put("/api/v1/projects/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(1));

    verify(projectService, times(1)).updateProject(eq(1L), any(UpdateProjectRequest.class));
  }

  @Test
  void updateProject_NonExistingId_ReturnsNotFound() throws Exception {
    // Arrange
    when(projectService.updateProject(eq(999L), any(UpdateProjectRequest.class)))
        .thenThrow(new ResourceNotFoundException("Project not found with id: 999"));

    // Act & Assert
    mockMvc
        .perform(
            put("/api/v1/projects/999")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
        .andExpect(status().isNotFound());

    verify(projectService, times(1)).updateProject(eq(999L), any(UpdateProjectRequest.class));
  }

  @Test
  void deleteProject_ExistingId_ReturnsNoContent() throws Exception {
    // Arrange
    doNothing().when(projectService).deleteProject(1L);

    // Act & Assert
    mockMvc.perform(delete("/api/v1/projects/1")).andExpect(status().isNoContent());

    verify(projectService, times(1)).deleteProject(1L);
  }

  @Test
  void deleteProject_NonExistingId_ReturnsNotFound() throws Exception {
    // Arrange
    doThrow(new ResourceNotFoundException("Project not found with id: 999"))
        .when(projectService)
        .deleteProject(999L);

    // Act & Assert
    mockMvc.perform(delete("/api/v1/projects/999")).andExpect(status().isNotFound());

    verify(projectService, times(1)).deleteProject(999L);
  }

  @Test
  void addMember_ValidRequest_ReturnsCreated() throws Exception {
    // Arrange
    AddMemberRequest request = new AddMemberRequest(2L);
    ProjectMemberResponse memberResponse = new ProjectMemberResponse(2L, 1L, LocalDateTime.now());
    when(projectService.addMember(1L, 2L)).thenReturn(memberResponse);

    // Act & Assert
    mockMvc
        .perform(
            post("/api/v1/projects/1/members")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.userId").value(2))
        .andExpect(jsonPath("$.projectId").value(1));

    verify(projectService, times(1)).addMember(1L, 2L);
  }

  @Test
  void addMember_AlreadyExists_ReturnsConflict() throws Exception {
    // Arrange
    AddMemberRequest request = new AddMemberRequest(2L);
    when(projectService.addMember(1L, 2L))
        .thenThrow(new ConflictException("User 2 is already a member of project 1"));

    // Act & Assert
    mockMvc
        .perform(
            post("/api/v1/projects/1/members")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.message").value("User 2 is already a member of project 1"));

    verify(projectService, times(1)).addMember(1L, 2L);
  }

  @Test
  void removeMember_ExistingMember_ReturnsNoContent() throws Exception {
    // Arrange
    doNothing().when(projectService).removeMember(1L, 2L);

    // Act & Assert
    mockMvc.perform(delete("/api/v1/projects/1/members/2")).andExpect(status().isNoContent());

    verify(projectService, times(1)).removeMember(1L, 2L);
  }

  @Test
  void removeMember_NonExistingMember_ReturnsNotFound() throws Exception {
    // Arrange
    doThrow(new ResourceNotFoundException("User 999 is not a member of project 1"))
        .when(projectService)
        .removeMember(1L, 999L);

    // Act & Assert
    mockMvc.perform(delete("/api/v1/projects/1/members/999")).andExpect(status().isNotFound());

    verify(projectService, times(1)).removeMember(1L, 999L);
  }

  @Test
  void getProjectMembers_ValidRequest_ReturnsOk() throws Exception {
    // Arrange
    RichProjectMembers memberResponse =
        RichProjectMembers.builder().userId(2L).projectId(1L).addedAt(LocalDateTime.now()).build();
    Page<RichProjectMembers> membersPage =
        new PageImpl<>(List.of(memberResponse), PageRequest.of(0, 10), 1);
    when(projectService.getProjectMembers(eq(1L), any())).thenReturn(membersPage);

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/projects/1/members").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].userId").value(2))
        .andExpect(jsonPath("$.content[0].projectId").value(1))
        .andExpect(jsonPath("$.totalElements").value(1));

    verify(projectService, times(1)).getProjectMembers(eq(1L), any());
  }

  @Test
  void getProjectMembers_ProjectNotFound_ReturnsNotFound() throws Exception {
    // Arrange
    when(projectService.getProjectMembers(eq(999L), any()))
        .thenThrow(new ResourceNotFoundException("Project not found with id: 999"));

    // Act & Assert
    mockMvc.perform(get("/api/v1/projects/999/members")).andExpect(status().isNotFound());

    verify(projectService, times(1)).getProjectMembers(eq(999L), any());
  }

  // --- Get Projects By Owner Tests ---

  @Test
  void getProjectsByOwner_ValidRequest_ReturnsOk() throws Exception {
    // Arrange
    Page<ProjectResponse> projectsPage =
        new PageImpl<>(List.of(projectResponse), PageRequest.of(0, 10), 1);
    when(projectService.getProjectsByOwner(eq(1L), any())).thenReturn(projectsPage);

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/projects/owner/1").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(1))
        .andExpect(jsonPath("$.content[0].name").value("Test Project"))
        .andExpect(jsonPath("$.content[0].ownerId").value(1))
        .andExpect(jsonPath("$.totalElements").value(1));

    verify(projectService, times(1)).getProjectsByOwner(eq(1L), any());
  }

  @Test
  void getProjectsByOwner_NoProjects_ReturnsEmptyPage() throws Exception {
    // Arrange
    Page<ProjectResponse> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
    when(projectService.getProjectsByOwner(eq(99L), any())).thenReturn(emptyPage);

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/projects/owner/99").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isEmpty())
        .andExpect(jsonPath("$.totalElements").value(0));

    verify(projectService, times(1)).getProjectsByOwner(eq(99L), any());
  }

  // --- Get Projects By Membership Tests ---

  @Test
  void getProjectsByMembership_ValidRequest_ReturnsOk() throws Exception {
    // Arrange
    ProjectResponse memberProject =
        new ProjectResponse(
            2L, "Member Project", "Description", 5L, LocalDateTime.now(), LocalDateTime.now());
    Page<ProjectResponse> projectsPage =
        new PageImpl<>(List.of(memberProject), PageRequest.of(0, 10), 1);
    when(projectService.getProjectsByMembership(eq(1L), any())).thenReturn(projectsPage);

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/projects/member/1").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content[0].id").value(2))
        .andExpect(jsonPath("$.content[0].name").value("Member Project"))
        .andExpect(jsonPath("$.content[0].ownerId").value(5))
        .andExpect(jsonPath("$.totalElements").value(1));

    verify(projectService, times(1)).getProjectsByMembership(eq(1L), any());
  }

  @Test
  void getProjectsByMembership_NoProjects_ReturnsEmptyPage() throws Exception {
    // Arrange
    Page<ProjectResponse> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
    when(projectService.getProjectsByMembership(eq(99L), any())).thenReturn(emptyPage);

    // Act & Assert
    mockMvc
        .perform(get("/api/v1/projects/member/99").param("page", "0").param("size", "10"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content").isEmpty())
        .andExpect(jsonPath("$.totalElements").value(0));

    verify(projectService, times(1)).getProjectsByMembership(eq(99L), any());
  }
}
