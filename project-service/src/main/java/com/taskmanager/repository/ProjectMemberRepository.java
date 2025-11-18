package com.taskmanager.repository;

import com.taskmanager.model.ProjectMember;
import com.taskmanager.model.ProjectMemberId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, ProjectMemberId> {}
