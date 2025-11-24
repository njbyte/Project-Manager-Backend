package com.taskmanager.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.taskmanager.grpc.GrpcUserDto;
import com.taskmanager.grpc.UserIdsRequest;
import com.taskmanager.grpc.UserListResponse;
import com.taskmanager.grpc.UserServiceGrpcGrpc.UserServiceGrpcBlockingStub;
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
public class UserGrpcClientTest {
  @Mock UserServiceGrpcBlockingStub userStub;
  @InjectMocks UserGrpcClient userGrpcClient;

  @Test
  public void fetchUsersBatch_ShouldReturnResponse_WhenListedIdsProvided() {
    // Arrange
    List<Long> userIds = List.of(1L, 2L);
    UserIdsRequest request = UserIdsRequest.newBuilder().addAllIds(userIds).build();

    GrpcUserDto user1 =
        GrpcUserDto.newBuilder()
            .setId(1L)
            .setFirstName("John")
            .setLastName("Doe")
            .setEmail("john@gmail.com")
            .build();
    GrpcUserDto user2 =
        GrpcUserDto.newBuilder()
            .setId(2L)
            .setFirstName("Jane")
            .setLastName("Smith")
            .setEmail("jane@gmail.com")
            .build();
    UserListResponse response =
        UserListResponse.newBuilder().addUsers(user1).addUsers(user2).build();

    when(userStub.getUsersByIds(request)).thenReturn(response);

    // Act
    Map<Long, GrpcUserDto> result = userGrpcClient.fetchUsersBatch(userIds);

    // Assert
    assertEquals(2, result.size());
    assertEquals("John", result.get(1L).getFirstName());
    assertEquals("Jane", result.get(2L).getFirstName());

    // Verify correct request was built
    ArgumentCaptor<UserIdsRequest> requestCaptor = ArgumentCaptor.forClass(UserIdsRequest.class);
    verify(userStub).getUsersByIds(requestCaptor.capture());
    assertEquals(2, requestCaptor.getValue().getIdsCount());
  }

  @Test
  void fetchUsersBatch_ShouldReturnEmptyMap_WhenListIsNull() {
    // Arrange
    List<Long> idsToFetch = null;

    // Act
    Map<Long, GrpcUserDto> result = userGrpcClient.fetchUsersBatch(idsToFetch);

    // Assert
    assertTrue(result.isEmpty());
    verifyNoInteractions(userStub);
  }

  @Test
  void fetchUsersBatch_ShouldReturnEmptyMap_WhenListIsEmpty() {
    // Arrange
    List<Long> idsToFetch = Collections.emptyList();

    // Act
    Map<Long, GrpcUserDto> result = userGrpcClient.fetchUsersBatch(idsToFetch);

    // Assert
    assertTrue(result.isEmpty());
    verifyNoInteractions(userStub);
  }
}
