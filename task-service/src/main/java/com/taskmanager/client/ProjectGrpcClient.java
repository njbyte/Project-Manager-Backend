package com.taskmanager.client;

import com.taskmanager.grpc.ProjectMembershipRequest;
import com.taskmanager.grpc.ProjectMembershipResponse;
import com.taskmanager.grpc.ProjectServiceGrpcGrpc.ProjectServiceGrpcBlockingStub;
import io.grpc.StatusRuntimeException;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ProjectGrpcClient {
  private static final Logger logger = LoggerFactory.getLogger(ProjectGrpcClient.class);

  @GrpcClient("project-service")
  private ProjectServiceGrpcBlockingStub projectStub;

  public boolean isProjectMember(Long projectId, Long userId) {
    if (projectId == null || userId == null) return false;

    ProjectMembershipRequest request =
        ProjectMembershipRequest.newBuilder().setProjectId(projectId).setUserId(userId).build();

    try {
      ProjectMembershipResponse response = projectStub.checkProjectMembership(request);
      return response.getIsMember();
    } catch (StatusRuntimeException e) {
      logger.error("gRPC call to check project membership failed : {}", e.getStatus().getCode());
      logger.error("Error details: {}", e.getMessage());
      return false;
    } catch (Exception e) {
      logger.error("Unexpected error during gRPC call to check project membership", e);
      return false;
    }
  }
}
