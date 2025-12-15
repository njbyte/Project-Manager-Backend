package com.taskmanager.client;

import com.taskmanager.dto.ProjectDto;
import com.taskmanager.grpc.ProjectIdRequest;
import com.taskmanager.grpc.ProjectInfosResponse;
import com.taskmanager.grpc.ProjectServiceGrpcGrpc.ProjectServiceGrpcBlockingStub;
import io.grpc.StatusRuntimeException;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * gRPC client to project-service.
 * Resolves project details for notifications.
 */
@Component
public class ProjectClient {

    private static final Logger logger = LoggerFactory.getLogger(ProjectClient.class);

    @GrpcClient("project-service")
    private ProjectServiceGrpcBlockingStub projectStub;

    /**
     * Fetch project details by ID.
     * projectId the project ID
     * @return Optional containing ProjectDto if found, empty otherwise
     */
    public Optional<ProjectDto> getProjectById(Long projectId) {
        if (projectId == null) {
            logger.debug("No project ID provided, returning empty");
            return Optional.empty();
        }

        logger.debug("Fetching project {} via gRPC", projectId);

        ProjectIdRequest request = ProjectIdRequest.newBuilder()
                .setProjectId(projectId)
                .build();

        try {
            ProjectInfosResponse response = projectStub.getProjectInfos(request);
            
            ProjectDto project = new ProjectDto(
                    response.getId(),
                    response.getName(),
                    response.getDescription(),
                    response.getOwnerId()
            );

            logger.info("Successfully fetched project {} from project-service", projectId);
            return Optional.of(project);

        } catch (StatusRuntimeException e) {
            logger.error("gRPC call to fetch project {} failed: {}", projectId, e.getStatus().getCode(), e);
            return Optional.empty();
        } catch (Exception e) {
            logger.error("Unexpected error during gRPC call to fetch project {}", projectId, e);
            return Optional.empty();
        }
    }

    /**
     * Get project name by ID, with fallback if not found.
     * @param projectId the project ID
     * @return project name or fallback string
     */
    public String getProjectName(Long projectId) {
        return getProjectById(projectId)
                .map(ProjectDto::name)
                .filter(name -> name != null && !name.isBlank())
                .orElse("Project #" + projectId);
    }
}
