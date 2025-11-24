package com.taskmanager.service.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.grpc.GrpcUserDto;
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
}
