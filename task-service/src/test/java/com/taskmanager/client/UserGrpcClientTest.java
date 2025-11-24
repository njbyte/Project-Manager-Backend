package com.taskmanager.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.taskmanager.grpc.GrpcUserDto;
import com.taskmanager.grpc.UserExistsRequest;
import com.taskmanager.grpc.UserExistsResponse;
import com.taskmanager.grpc.UserIdsRequest;
import com.taskmanager.grpc.UserListResponse;
import com.taskmanager.grpc.UserServiceGrpcGrpc.UserServiceGrpcBlockingStub;
import io.grpc.Status;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserGrpcClientTest {

  @Mock private UserServiceGrpcBlockingStub userStub;

  @InjectMocks private UserGrpcClient userGrpcClient;

  @Test
  void fetchUsersBatch_ShouldReturnMap_WhenUsersFound() {
    // Arrange
    List<Long> ids = Arrays.asList(1L, 2L);
    GrpcUserDto u1 = GrpcUserDto.newBuilder().setId(1L).setFirstName("A").build();
    GrpcUserDto u2 = GrpcUserDto.newBuilder().setId(2L).setFirstName("B").build();

    UserListResponse response = UserListResponse.newBuilder().addUsers(u1).addUsers(u2).build();

    when(userStub.getUsersByIds(any(UserIdsRequest.class))).thenReturn(response);

    // Act
    Map<Long, GrpcUserDto> result = userGrpcClient.fetchUsersBatch(ids);

    // Assert
    assertEquals(2, result.size());
    assertEquals("A", result.get(1L).getFirstName());
    assertEquals("B", result.get(2L).getFirstName());
  }

  @Test
  void fetchUsersBatch_ShouldReturnEmptyMap_WhenInputIsEmptyOrNull() {
    // Act & Assert
    assertTrue(userGrpcClient.fetchUsersBatch(null).isEmpty());
    assertTrue(userGrpcClient.fetchUsersBatch(Collections.emptyList()).isEmpty());

    verifyNoInteractions(userStub);
  }

  @Test
  void fetchUsersBatch_ShouldReturnEmptyMap_WhenGrpcThrowsException() {
    // Arrange
    when(userStub.getUsersByIds(any(UserIdsRequest.class)))
        .thenThrow(Status.UNAVAILABLE.asRuntimeException());

    // Act
    Map<Long, GrpcUserDto> result = userGrpcClient.fetchUsersBatch(Arrays.asList(1L));

    // Assert
    assertTrue(result.isEmpty());
  }

  // User existence tests
  @Test
  void userExists_ShouldReturnTrue_WhenServerRespondsTrue() {
    // Arrange
    Long userId = 100L;
    UserExistsResponse mockResponse = UserExistsResponse.newBuilder().setExists(true).build();

    when(userStub.userExists(any(UserExistsRequest.class))).thenReturn(mockResponse);

    // Act
    boolean result = userGrpcClient.userExists(userId);

    // Assert
    assertTrue(result, "Should return true when gRPC response is true");

    // Verify that the correct User ID was sent in the request
    ArgumentCaptor<UserExistsRequest> captor = ArgumentCaptor.forClass(UserExistsRequest.class);
    verify(userStub).userExists(captor.capture());
    assertEquals(userId, captor.getValue().getUserId());
  }

  @Test
  void userExists_ShouldReturnFalse_WhenServerRespondsFalse() {
    // Arrange
    Long userId = 101L;
    UserExistsResponse mockResponse = UserExistsResponse.newBuilder().setExists(false).build();

    when(userStub.userExists(any(UserExistsRequest.class))).thenReturn(mockResponse);

    // Act
    boolean result = userGrpcClient.userExists(userId);

    // Assert
    assertFalse(result, "Should return false when gRPC response is false");
  }

  @Test
  void userExists_ShouldReturnFalse_WhenInputIsInvalid() {
    // Act & Assert
    assertFalse(userGrpcClient.userExists(null), "Should return false for null ID");
    assertFalse(userGrpcClient.userExists(0L), "Should return false for 0 ID");
    assertFalse(userGrpcClient.userExists(-5L), "Should return false for negative ID");

    // Verify NO network calls were made
    verifyNoInteractions(userStub);
  }

  @Test
  void userExists_ShouldReturnFalse_WhenGrpcThrowsStatusException() {
    // Arrange
    when(userStub.userExists(any(UserExistsRequest.class)))
        .thenThrow(Status.UNAVAILABLE.asRuntimeException()); // Simulate Service Down

    // Act
    boolean result = userGrpcClient.userExists(500L);

    // Assert
    assertFalse(result, "Should fail secure (return false) when gRPC service is unavailable");
  }

  @Test
  void userExists_ShouldReturnFalse_WhenUnexpectedExceptionOccurs() {
    // Arrange
    when(userStub.userExists(any(UserExistsRequest.class)))
        .thenThrow(new RuntimeException("Unexpected serialization error"));

    // Act
    boolean result = userGrpcClient.userExists(500L);

    // Assert
    assertFalse(result, "Should catch generic exceptions and return false");
  }
}
