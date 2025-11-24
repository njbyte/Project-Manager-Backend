package com.taskmanager.service.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.grpc.GrpcUserDto;
import com.taskmanager.grpc.UserExistsRequest;
import com.taskmanager.grpc.UserExistsResponse;
import com.taskmanager.grpc.UserIdsRequest;
import com.taskmanager.grpc.UserListResponse;
import com.taskmanager.model.User;
import com.taskmanager.repository.UserRepository;
import io.grpc.stub.StreamObserver;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class UserGrpcServiceImplTest {
  @Mock private UserRepository userRepository;
  @Mock private StreamObserver<UserListResponse> responseObserver;
  @Mock private StreamObserver<UserExistsResponse> responseObserverExists;
  @InjectMocks private UserGrpcServiceImpl userGrpcServiceImpl;

  @Test
  public void getUsersByIds_ShouldReturnMappedUsers() {
    // Arrange
    List<Long> userIds = List.of(1L, 2L);

    UserIdsRequest request = UserIdsRequest.newBuilder().addAllIds(userIds).build();

    User user1 =
        User.builder().id(1L).firstName("John").lastName("Doe").email("john@example.com").build();
    User user2 =
        User.builder().id(2L).firstName("Jane").lastName("Smith").email("jane@example.com").build();

    when(userRepository.findAllById(userIds)).thenReturn(List.of(user1, user2));

    // Act
    userGrpcServiceImpl.getUsersByIds(request, responseObserver);

    // Assert
    /**
     * ArgumentCaptor is a Mockito tool that lets you capture the actual object passed to a mocked
     * method so you can inspect it in your test. I could have use any. However, I would not be able
     * to inspect the actual response object passed to onNext method of responseObserver.
     */
    ArgumentCaptor<UserListResponse> responseCaptor =
        ArgumentCaptor.forClass(UserListResponse.class);

    verify(responseObserver).onNext(responseCaptor.capture());
    verify(responseObserver).onCompleted();

    UserListResponse response = responseCaptor.getValue();
    List<GrpcUserDto> grpcUsers = response.getUsersList();

    assertEquals(2, grpcUsers.size());

    assertEquals(1L, grpcUsers.get(0).getId());
    assertEquals("John", grpcUsers.get(0).getFirstName());
    assertEquals("Doe", grpcUsers.get(0).getLastName());

    assertEquals(2L, grpcUsers.get(1).getId());
    assertEquals("Jane", grpcUsers.get(1).getFirstName());
  }

  @Test
  void userExists_ShouldReturnTrue_WhenUserExistsInDb() {
    // Arrange
    Long userId = 10L;
    UserExistsRequest request = UserExistsRequest.newBuilder().setUserId(userId).build();

    when(userRepository.existsById(userId)).thenReturn(true);

    // Act
    userGrpcServiceImpl.userExists(request, responseObserverExists);

    // Assert
    ArgumentCaptor<UserExistsResponse> responseCaptor =
        ArgumentCaptor.forClass(UserExistsResponse.class);

    // 1. Verify response was sent
    verify(responseObserverExists).onNext(responseCaptor.capture());

    // 2. Verify response content
    assertTrue(responseCaptor.getValue().getExists());

    // 3. Verify stream was completed
    verify(responseObserverExists).onCompleted();
  }

  @Test
  void userExists_ShouldReturnFalse_WhenUserDoesNotExistInDb() {
    // Arrange
    Long userId = 99L;
    UserExistsRequest request = UserExistsRequest.newBuilder().setUserId(userId).build();

    when(userRepository.existsById(userId)).thenReturn(false);

    // Act
    userGrpcServiceImpl.userExists(request, responseObserverExists);

    // Assert
    ArgumentCaptor<UserExistsResponse> responseCaptor =
        ArgumentCaptor.forClass(UserExistsResponse.class);

    verify(responseObserverExists).onNext(responseCaptor.capture());
    assertFalse(responseCaptor.getValue().getExists());
    verify(responseObserverExists).onCompleted();
  }
}
