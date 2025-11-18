package com.taskmanager.repository;

import com.taskmanager.model.Project;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {
  List<Project> findByOwnerId(Integer ownerId);

  boolean existsByIdAndOwnerId(Integer id, Integer ownerId);
}
