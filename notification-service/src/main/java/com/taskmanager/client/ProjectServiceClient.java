package com.taskmanager.client;

import com.taskmanager.grpc.ProjectServiceGrpcGrpc;
import com.taskmanager.grpc.ProjectIdRequest;
import com.taskmanager.grpc.ProjectInfosResponse;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class ProjectServiceClient {
    @GrpcClient("project-service")
    private ProjectServiceGrpcGrpc.ProjectServiceGrpcBlockingStub projectStub;

    public ProjectInfosResponse getProjectInfos(Long projectId) {
        try {
            ProjectIdRequest request = ProjectIdRequest.newBuilder()
                    .setProjectId(projectId)
                    .build();

            ProjectInfosResponse response = projectStub.getProjectInfos(request);
            log.info("[gRPC] Retrieved project infos: id={}, name={}",
                    response.getId(), response.getName());
            return response;
        } catch (StatusRuntimeException e) {
            log.error("[gRPC] Failed to fetch project infos for id {}: {}", projectId, e.getStatus(), e);
            throw e; // we will wrap my own exceptions later
        }
    }
}
