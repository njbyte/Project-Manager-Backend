package com.taskmanager.service.grpc;

import com.taskmanager.grpc.ProjectMembershipRequest;
import com.taskmanager.grpc.ProjectMembershipResponse;
import com.taskmanager.grpc.ProjectServiceGrpcGrpc.ProjectServiceGrpcImplBase;
import com.taskmanager.repository.ProjectMemberRepository;
import io.grpc.stub.StreamObserver;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
public class ProjectGrpcServiceImpl extends ProjectServiceGrpcImplBase {
  private final ProjectMemberRepository projectMemberRepository;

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
}
