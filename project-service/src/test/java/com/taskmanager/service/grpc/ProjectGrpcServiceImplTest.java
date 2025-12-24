package com.taskmanager.service.grpc;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.grpc.ProjectMembershipRequest;
import com.taskmanager.grpc.ProjectMembershipResponse;
import com.taskmanager.repository.ProjectMemberRepository;
import com.taskmanager.repository.ProjectRepository;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class ProjectGrpcServiceImplTest {
  @Mock private ProjectMemberRepository projectMemberRepository;
  @Mock private ProjectRepository projectRepository;

  @Mock private StreamObserver<ProjectMembershipResponse> responseObserver;

  private ProjectGrpcServiceImpl grpcService;

  @BeforeEach
  void setup() {
    grpcService = new ProjectGrpcServiceImpl(projectMemberRepository, projectRepository);
  }

  @Test
  void checkProjectMembership_ShouldReturnTrue_WhenUserIsMember() {
    // Arrange
    long userId = 1L;
    long projectId = 10L;

    when(projectMemberRepository.existsByIdUserIdAndIdProjectId(userId, projectId))
        .thenReturn(true);

    ProjectMembershipRequest request =
        ProjectMembershipRequest.newBuilder().setUserId(userId).setProjectId(projectId).build();

    // Act
    grpcService.checkProjectMembership(request, responseObserver);

    // Assert
    ArgumentCaptor<ProjectMembershipResponse> captor =
        ArgumentCaptor.forClass(ProjectMembershipResponse.class);

    verify(responseObserver).onNext(captor.capture());
    verify(responseObserver).onCompleted();

    ProjectMembershipResponse response = captor.getValue();
    assertTrue(response.getIsMember());
  }

  @Test
  void checkProjectMembership_ShouldReturnFalse_WhenUserIsNotMember() {
    // Arrange
    long userId = 2L;
    long projectId = 20L;

    when(projectMemberRepository.existsByIdUserIdAndIdProjectId(userId, projectId))
        .thenReturn(false);

    ProjectMembershipRequest request =
        ProjectMembershipRequest.newBuilder().setUserId(userId).setProjectId(projectId).build();

    // Act
    grpcService.checkProjectMembership(request, responseObserver);

    // Assert
    ArgumentCaptor<ProjectMembershipResponse> captor =
        ArgumentCaptor.forClass(ProjectMembershipResponse.class);

    verify(responseObserver).onNext(captor.capture());
    verify(responseObserver).onCompleted();

    ProjectMembershipResponse response = captor.getValue();
    assertFalse(response.getIsMember());
  }
}
