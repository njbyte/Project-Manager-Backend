package com.taskmanager.client;

import com.taskmanager.grpc.GrpcUserDto;
import com.taskmanager.grpc.UserExistsRequest;
import com.taskmanager.grpc.UserExistsResponse;
import com.taskmanager.grpc.UserIdsRequest;
import com.taskmanager.grpc.UserListResponse;
import com.taskmanager.grpc.UserServiceGrpcGrpc.UserServiceGrpcBlockingStub;
import io.grpc.StatusRuntimeException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class UserGrpcClient {
  @GrpcClient("user-service")
  private UserServiceGrpcBlockingStub userStub;

  private Logger logger = LoggerFactory.getLogger(UserGrpcClient.class);

  public Map<Long, GrpcUserDto> fetchUsersBatch(List<Long> userIds) {
    if (userIds == null || userIds.isEmpty()) {
      return Map.of();
    }

    UserIdsRequest request = UserIdsRequest.newBuilder().addAllIds(userIds).build();
    try {
      UserListResponse response = userStub.getUsersByIds(request);

      return response.getUsersList().stream()
          .collect(Collectors.toMap(GrpcUserDto::getId, Function.identity()));

    } catch (StatusRuntimeException e) {
      logger.error("gRPC call to fetch users failed : {}", e.getStatus().getCode());
    } catch (Exception e) {
      logger.error("Unexpected error during gRPC call to fetch users", e);
    }
    return Map.of();
  }

  public boolean userExists(Long userId) {
    if (userId == null || userId <= 0) {
      return false;
    }
    UserExistsRequest request = UserExistsRequest.newBuilder().setUserId(userId).build();
    try {
      UserExistsResponse response = userStub.userExists(request);
      return response.getExists();
    } catch (StatusRuntimeException e) {
      logger.error("gRPC call to check user existence failed : {}", e.getStatus().getCode());
    } catch (Exception e) {
      logger.error("Unexpected error during gRPC call to check user existence", e);
    }
    return false;
  }
}
