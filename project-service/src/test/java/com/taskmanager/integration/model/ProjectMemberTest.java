package com.taskmanager.integration.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.taskmanager.model.Project;
import com.taskmanager.model.ProjectMember;
import com.taskmanager.model.ProjectMemberId;
import com.taskmanager.repository.ProjectMemberRepository;
import com.taskmanager.repository.ProjectRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.TestPropertySource;

@DataJpaTest
@TestPropertySource(
    properties = {
      "spring.flyway.enabled=false", // Disable Flyway for testing (uses postgres), we'll let JPA
      // handle schema
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "spring.datasource.url=jdbc:h2:mem:testdb",
      "spring.datasource.driverClassName=org.h2.Driver",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.jpa.show-sql=true",
      "spring.h2.console.enabled=true"
    })
public class ProjectMemberTest {
  @Autowired private TestEntityManager entityManager;

  @Autowired private ProjectMemberRepository memberRepository;

  @Autowired private ProjectRepository projectRepository;

  @Test
  void testSaveAndFind_WithCompositeKey() {
    // Arrange
    Project project = new Project("Test Project", "Hello", 1L);
    project = entityManager.persistAndFlush(project);

    ProjectMember member = new ProjectMember(42L, project);

    // Act
    memberRepository.save(member);
    entityManager.flush();
    entityManager.clear(); // Clear cache to force DB read

    ProjectMemberId id = new ProjectMemberId(42L, project.getId());
    ProjectMember found = memberRepository.findById(id).orElse(null);

    // Assert
    assertNotNull(found);
    assertEquals(42, found.getUserId());
    assertEquals(project.getId(), found.getId().getProjectId());
  }

  @Test
  void testFindByIdProjectId() {
    // Arrange
    Project project = new Project("Test Project", "Hello", 1L);
    project = entityManager.persistAndFlush(project);

    memberRepository.save(new ProjectMember(42L, project));
    memberRepository.save(new ProjectMember(43L, project));
    entityManager.flush();

    Pageable pageable = Pageable.ofSize(10);

    // ACt
    Page<ProjectMember> members = memberRepository.findByIdProjectId(project.getId(), pageable);

    // Assert
    assertEquals(1, members.getTotalPages());
    assertEquals(2, members.getTotalElements());
    assertEquals(2, members.getContent().size());
  }

  @Test
  void testFindByIdUserId() {
    // Arrange
    Project project1 = new Project("Project 1", "Hello", 1L);
    Project project2 = new Project("Project 2", "Hello", 1L);
    project1 = entityManager.persistAndFlush(project1);
    project2 = entityManager.persistAndFlush(project2);

    memberRepository.save(new ProjectMember(42L, project1));
    memberRepository.save(new ProjectMember(42L, project2));
    entityManager.flush();

    Pageable pageable = Pageable.ofSize(10);
    // Act
    Page<ProjectMember> projects = memberRepository.findByIdUserId(42L, pageable);

    // Assert
    assertEquals(2, projects.getContent().size());
    assertEquals(1, projects.getTotalPages());
  }

  @Test
  void testExistsByIdUserIdAndIdProjectId() {
    // Arrange
    Project project = new Project("Test Project", "Hello", 1L);
    project = entityManager.persistAndFlush(project);

    memberRepository.save(new ProjectMember(42L, project));
    entityManager.flush();

    // Act & Assert
    assertTrue(memberRepository.existsByIdUserIdAndIdProjectId(42L, project.getId()));
    assertFalse(memberRepository.existsByIdUserIdAndIdProjectId(999L, project.getId()));
  }

  @Test
  void testFindUserIdsByProjectId() {
    // Arrange
    Project project = new Project("Test Project", "Hello", 1L);
    project = entityManager.persistAndFlush(project);

    memberRepository.save(new ProjectMember(42L, project));
    memberRepository.save(new ProjectMember(43L, project));
    memberRepository.save(new ProjectMember(44L, project));
    entityManager.flush();

    Pageable pageable = Pageable.ofSize(10);
    // Act
    Page<Long> userIds = memberRepository.findUserIdsByProjectId(project.getId(), pageable);

    // Assert
    assertEquals(3, userIds.getContent().size());
    assertTrue(userIds.getContent().contains(42L));
    assertTrue(userIds.getContent().contains(43L));
    assertTrue(userIds.getContent().contains(44L));
  }

  /**
   * CRITICAL TEST: Verifies cascade delete works. When project is deleted, members should be
   * deleted too.
   */
  @Test
  void testCascadeDelete_DeletesMembers() {
    // Arrange
    Project project = new Project("Test Project", "Hello", 1L);
    project = projectRepository.save(project);

    project.addMember(42L);
    project.addMember(43L);
    entityManager.flush();

    Pageable pageable = Pageable.ofSize(10);
    // Act
    projectRepository.delete(project);
    entityManager.flush();

    // Assert
    Page<ProjectMember> members = memberRepository.findByIdProjectId(project.getId(), pageable);
    assertTrue(members.getContent().isEmpty());
  }

  /**
   * CRITICAL TEST: Verifies orphan removal works. When member removed from collection, it's deleted
   * from DB.
   */
  @Test
  void testOrphanRemoval_DeletesMember() {
    // Given
    Project project = new Project("Test Project", "hello", 1L);
    project = projectRepository.save(project);
    project.addMember(42L);
    project.addMember(43L);
    project = projectRepository.save(project);
    entityManager.flush();

    Pageable pageable = Pageable.ofSize(10);

    // When
    project.removeMember(42L);
    projectRepository.save(project);
    entityManager.flush();
    entityManager.clear();

    // Then
    List<ProjectMember> members =
        memberRepository.findByIdProjectId(project.getId(), pageable).getContent();
    assertEquals(1, members.size());
    assertEquals(43, members.get(0).getUserId());
  }
}
