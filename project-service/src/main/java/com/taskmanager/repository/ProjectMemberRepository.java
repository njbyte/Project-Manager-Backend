package com.taskmanager.repository;

import com.taskmanager.model.ProjectMember;
import com.taskmanager.model.ProjectMemberId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, ProjectMemberId> {
  Page<ProjectMember> findByIdProjectId(Long projectId, Pageable pageable);

  Page<ProjectMember> findByIdUserId(Long userId, Pageable pageable);

  boolean existsByIdUserIdAndIdProjectId(Long userId, Long projectId);

  @Query("SELECT pm.id.userId FROM ProjectMember pm WHERE pm.id.projectId = :projectId")
  Page<Long> findUserIdsByProjectId(Long projectId, Pageable pageable);
}
