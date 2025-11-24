package com.taskmanager.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.taskmanager.grpc.ProjectMembershipRequest;
import com.taskmanager.grpc.ProjectMembershipResponse;
import com.taskmanager.grpc.ProjectServiceGrpcGrpc.ProjectServiceGrpcBlockingStub;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProjectGrpcClientTest {

  @Mock private ProjectServiceGrpcBlockingStub projectStub;

  @InjectMocks private ProjectGrpcClient projectGrpcClient;

  @Test
  void isProjectMember_ShouldReturnTrue_WhenServerRespondsTrue() {
    // Arrange
    Long projectId = 100L;
    Long userId = 50L;

    ProjectMembershipResponse mockResponse =
        ProjectMembershipResponse.newBuilder().setIsMember(true).build();

    when(projectStub.checkProjectMembership(any(ProjectMembershipRequest.class)))
        .thenReturn(mockResponse);

    // Act
    boolean result = projectGrpcClient.isProjectMember(projectId, userId);

    // Assert
    assertTrue(result);

    // Verify request payload
    ArgumentCaptor<ProjectMembershipRequest> captor =
        ArgumentCaptor.forClass(ProjectMembershipRequest.class);
    verify(projectStub).checkProjectMembership(captor.capture());

    ProjectMembershipRequest request = captor.getValue();
    assertEquals(projectId, request.getProjectId());
    assertEquals(userId, request.getUserId());
  }

  @Test
  void isProjectMember_ShouldReturnFalse_WhenServerRespondsFalse() {
    // Arrange
    ProjectMembershipResponse mockResponse =
        ProjectMembershipResponse.newBuilder().setIsMember(false).build();

    when(projectStub.checkProjectMembership(any(ProjectMembershipRequest.class)))
        .thenReturn(mockResponse);

    // Act
    boolean result = projectGrpcClient.isProjectMember(100L, 50L);

    // Assert
    assertFalse(result);
  }

  @Test
  void isProjectMember_ShouldReturnFalse_WhenInputsAreNull() {
    // Act & Assert
    assertFalse(
        projectGrpcClient.isProjectMember(null, 50L), "Should return false if projectId is null");
    assertFalse(
        projectGrpcClient.isProjectMember(100L, null), "Should return false if userId is null");

    verifyNoInteractions(projectStub);
  }

  @Test
  void isProjectMember_ShouldReturnFalse_WhenGrpcThrowsException() {
    // Arrange
    when(projectStub.checkProjectMembership(any(ProjectMembershipRequest.class)))
        .thenThrow(Status.UNAVAILABLE.asRuntimeException()); // Simulating Network Error

    // Act
    boolean result = projectGrpcClient.isProjectMember(100L, 50L);

    // Assert
    assertFalse(result, "Should fail secure (false) on network error");
  }

  // Helper needed for assertion inside the first test since static imports are tricky in block
  private void assertEquals(long expected, long actual) {
    if (expected != actual) throw new AssertionError("Expected " + expected + " but got " + actual);
  }
}
