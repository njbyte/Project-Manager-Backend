package com.taskmanager.service.grpc;

import com.taskmanager.grpc.ProjectIdRequest;
import com.taskmanager.grpc.ProjectInfosResponse;
import com.taskmanager.grpc.ProjectMembershipRequest;
import com.taskmanager.grpc.ProjectMembershipResponse;
import com.taskmanager.grpc.ProjectServiceGrpcGrpc.ProjectServiceGrpcImplBase;
import com.taskmanager.model.Project;
import com.taskmanager.repository.ProjectMemberRepository;
import com.taskmanager.repository.ProjectRepository;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.AllArgsConstructor;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.transaction.annotation.Transactional;

@GrpcService
@AllArgsConstructor
public class ProjectGrpcServiceImpl extends ProjectServiceGrpcImplBase {
  private final ProjectMemberRepository projectMemberRepository;
  private final ProjectRepository projectRepository ;
  @Override
  @Transactional
  public void checkProjectMembership(
      ProjectMembershipRequest request,
      StreamObserver<ProjectMembershipResponse> responseObserver) {
    boolean isMember =
        projectMemberRepository.existsByIdUserIdAndIdProjectId(
            request.getUserId(), request.getProjectId());
    ProjectMembershipResponse response =
        ProjectMembershipResponse.newBuilder().setIsMember(isMember).build();
    responseObserver.onNext(response);
    responseObserver.onCompleted();
  }

  @Override
  public void getProjectInfos(ProjectIdRequest request,
                              StreamObserver<ProjectInfosResponse> responseObserver) {
    Long projectId = request.getProjectId();

    Project project = projectRepository.findById(projectId)
            .orElseThrow(() -> new io.grpc.StatusRuntimeException(
                    Status.NOT_FOUND.withDescription("Project not found with id: " + projectId))
            );

    ProjectInfosResponse response = ProjectInfosResponse.newBuilder()
            .setId(project.getId())
            .setName(project.getName() != null ? project.getName() : "")
            .setDescription(project.getDescription() != null ? project.getDescription() : "")
            .setOwnerId(project.getOwnerId() != null ? project.getOwnerId() : 0L)
            .setCreatedAt(project.getCreatedAt() != null ? project.getCreatedAt().toString() : "")
            .setUpdatedAt(project.getUpdatedAt() != null ? project.getUpdatedAt().toString() : "")
            .build();

    responseObserver.onNext(response);
    responseObserver.onCompleted();
  }
}
