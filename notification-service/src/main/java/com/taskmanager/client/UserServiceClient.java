package com.taskmanager.client;

import com.taskmanager.exceptions.UserEmailNotFoundException;
import com.taskmanager.grpc.UserEmailRequest;
import com.taskmanager.grpc.UserEmailResponse;
import com.taskmanager.grpc.UserServiceGrpcGrpc;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class UserServiceClient {

    @GrpcClient("user-service")
    private UserServiceGrpcGrpc.UserServiceGrpcBlockingStub userServiceBlockingStub;

    public String getUserEmail(Long userId) {
        try {
            UserEmailRequest request = UserEmailRequest.newBuilder()
                    .setUserId(userId)
                    .build();
            UserEmailResponse response = userServiceBlockingStub.getUserEmail(request);
            
            if (response.getEmail() == null || response.getEmail().isEmpty()) {
                throw new UserEmailNotFoundException(userId);
            }
            
            return response.getEmail();
            
        } catch (StatusRuntimeException e) {
            log.error("gRPC call failed for userId={}: {}", userId, e.getStatus());
            throw new RuntimeException("Failed to fetch user email via gRPC: " + e.getStatus(), e);
            //will wrap my own exceptions later
        }
    }
}