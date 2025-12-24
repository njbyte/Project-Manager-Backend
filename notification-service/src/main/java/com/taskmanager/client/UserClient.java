package com.taskmanager.client;


import com.taskmanager.dto.UserDto;
import com.taskmanager.grpc.GrpcUserDto;
import com.taskmanager.grpc.UserIdsRequest;
import com.taskmanager.grpc.UserListResponse;
import com.taskmanager.grpc.UserServiceGrpcGrpc.UserServiceGrpcBlockingStub;
import io.grpc.StatusRuntimeException;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * gRPC client to user-service.
 * Supports batching to avoid N+1 queries.
 */
@Component
public class UserClient {

    private static final Logger logger = LoggerFactory.getLogger(UserClient.class);

    @GrpcClient("user-service")
    private UserServiceGrpcBlockingStub userStub;

    /**
     * Fetch multiple users by their IDs in a single batch call.
     * @param ids Collection of user IDs
     * @return List of UserDto with email and locale (default "en")
     */
    public List<UserDto> getUsersByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            logger.debug("No user IDs provided, returning empty list");
            return Collections.emptyList();
        }

        logger.debug("Fetching {} users via gRPC", ids.size());

        UserIdsRequest request = UserIdsRequest.newBuilder()
                .addAllIds(ids)
                .build();

        try {
            UserListResponse response = userStub.getUsersByIds(request);

            List<UserDto> users = response.getUsersList().stream()
                    .map(this::toUserDto)
                    .collect(Collectors.toList());

            logger.info("Successfully fetched {} users from user-service", users.size());
            return users;

        } catch (StatusRuntimeException e) {
            logger.error("gRPC call to fetch users failed: {}", e.getStatus().getCode(), e);
            return Collections.emptyList();
        } catch (Exception e) {
            logger.error("Unexpected error during gRPC call to fetch users", e);
            return Collections.emptyList();
        }
    }

    /**
     * Convert gRPC user DTO to internal UserDto.
     * Sets locale to "en" by default as proto doesn't include it yet.
     */
    private UserDto toUserDto(GrpcUserDto grpcUser) {
        return new UserDto(
                grpcUser.getId(),
                grpcUser.getFirstName(),
                grpcUser.getLastName(),
                grpcUser.getEmail(),
                "en" // Default locale - can be enhanced later with user preferences
        );
    }
}
