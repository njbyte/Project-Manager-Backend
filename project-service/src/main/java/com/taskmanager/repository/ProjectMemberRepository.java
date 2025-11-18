package com.taskmanager.repository;

import com.taskmanager.model.ProjectMember;
import com.taskmanager.model.ProjectMemberId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, ProjectMemberId> {
  List<ProjectMember> findByIdProjectId(Long projectId);

  List<ProjectMember> findByIdUserId(Long userId);

  boolean existsByIdUserIdAndIdProjectId(Long userId, Long projectId);

  @Query("SELECT pm.id.userId FROM ProjectMember pm WHERE pm.id.projectId = :projectId")
  List<Long> findUserIdsByProjectId(Long projectId);
}
