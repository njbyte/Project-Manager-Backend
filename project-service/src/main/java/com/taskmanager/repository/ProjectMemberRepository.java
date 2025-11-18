package com.taskmanager.repository;

import com.taskmanager.model.ProjectMember;
import com.taskmanager.model.ProjectMemberId;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, ProjectMemberId> {
  List<ProjectMember> findByIdProjectId(Integer projectId);

  List<ProjectMember> findByIdUserId(Integer userId);

  boolean existsByIdUserIdAndIdProjectId(Integer userId, Integer projectId);

  Optional<ProjectMember> findByIdUserIdAndIdProjectId(Integer userId, Integer projectId);

  @Query("SELECT pm.id.userId FROM ProjectMember pm WHERE pm.id.projectId = :projectId")
  List<Integer> findUserIdsByProjectId(Integer projectId);
}
