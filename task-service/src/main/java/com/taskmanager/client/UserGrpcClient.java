package com.taskmanager.client;

import com.taskmanager.grpc.GrpcUserDto;
import com.taskmanager.grpc.UserIdsRequest;
import com.taskmanager.grpc.UserListResponse;
import com.taskmanager.grpc.UserServiceGrpcGrpc.UserServiceGrpcBlockingStub;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Service;

@Service
public class UserGrpcClient {
  @GrpcClient("user-service")
  private UserServiceGrpcBlockingStub userStub;

  public Map<Long, GrpcUserDto> fetchUsersBatch(List<Long> userIds) {
    if (userIds == null || userIds.isEmpty()) {
      return Map.of();
    }

    UserIdsRequest request = UserIdsRequest.newBuilder().addAllIds(userIds).build();

    UserListResponse response = userStub.getUsersByIds(request);

    return response.getUsersList().stream()
        .collect(Collectors.toMap(GrpcUserDto::getId, Function.identity()));
  }
}
