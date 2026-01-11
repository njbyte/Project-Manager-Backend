package com.taskmanager.repository;

import com.taskmanager.model.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {
  Page<Project> findByOwnerId(Long ownerId, Pageable pageable);

  boolean existsByIdAndOwnerId(Long id, Long ownerId);

  @Query("SELECT p FROM Project p JOIN p.members m WHERE m.id.userId = :userId AND p.ownerId <> :userId")
  Page<Project> findProjectsWhereMemberButNotOwner(@Param("userId") Long userId, Pageable pageable);
}
