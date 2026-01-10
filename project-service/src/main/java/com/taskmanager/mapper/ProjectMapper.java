package com.taskmanager.mapper;

import com.taskmanager.dto.CreateProjectRequest;
import com.taskmanager.dto.ProjectMemberResponse;
import com.taskmanager.dto.ProjectResponse;
import com.taskmanager.model.Project;
import com.taskmanager.model.ProjectMember;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProjectMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  @Mapping(target = "updatedAt", ignore = true)
  @Mapping(target = "members", ignore = true)
  @Mapping(target = "ownerId", ignore = true)
  Project toEntity(CreateProjectRequest request);

  ProjectResponse toProjectResponseDto(Project project);

  ProjectMemberResponse toProjectMemberResponseDto(ProjectMember projectMember);
}
