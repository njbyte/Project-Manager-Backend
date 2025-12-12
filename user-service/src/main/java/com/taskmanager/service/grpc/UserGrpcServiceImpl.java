package com.taskmanager.service.grpc;

import com.taskmanager.grpc.*;
import com.taskmanager.grpc.UserServiceGrpcGrpc.UserServiceGrpcImplBase;
import com.taskmanager.model.User;
import com.taskmanager.repository.UserRepository;
import io.grpc.stub.StreamObserver;
import java.util.List;
import java.util.stream.Collectors;

import jakarta.ws.rs.NotFoundException;
import lombok.RequiredArgsConstructor;
import net.devh.boot.grpc.server.service.GrpcService;

@GrpcService // Marks this class as a gRPC server
@RequiredArgsConstructor
public class UserGrpcServiceImpl extends UserServiceGrpcImplBase {
  private final UserRepository userRepository;

  @Override
  public void getUsersByIds(
      UserIdsRequest request, StreamObserver<UserListResponse> responseObserver) {
    // Extract list of IDs from the request
    List<Long> ids = request.getIdsList().stream().map(Long::valueOf).collect(Collectors.toList());

    // Fetch users from the repository
    List<User> users = userRepository.findAllById(ids);

    // Map entity to Proto Message
    List<GrpcUserDto> grpcUsers =
        users.stream()
            .map(
                user ->
                    GrpcUserDto.newBuilder()
                        .setId(user.getId())
                        .setFirstName(user.getFirstName())
                        .setLastName(user.getLastName())
                        .setEmail(user.getEmail())
                        .build())
            .collect(Collectors.toList());

    // Build the response
    UserListResponse response = UserListResponse.newBuilder().addAllUsers(grpcUsers).build();

    // Send the response
    responseObserver.onNext(response);
    responseObserver.onCompleted();
  }

  @Override
  public void userExists(
      UserExistsRequest request, StreamObserver<UserExistsResponse> responseObserver) {
    boolean exists = userRepository.existsById(request.getUserId());
    UserExistsResponse response = UserExistsResponse.newBuilder().setExists(exists).build();
    responseObserver.onNext(response);
    responseObserver.onCompleted();
  }

  @Override
  public void getUserEmail(UserEmailRequest request,
                           StreamObserver<UserEmailResponse> responseObserver) {

    Long userId = request.getUserId();

    // load from DB (pseudo-code)
    User user = userRepository.findById(userId)
            .orElseThrow(() -> new NotFoundException("User not found"));

    UserEmailResponse response = UserEmailResponse.newBuilder()
            .setEmail(user.getEmail())
            .build();

    responseObserver.onNext(response);
    responseObserver.onCompleted();
  }


}
