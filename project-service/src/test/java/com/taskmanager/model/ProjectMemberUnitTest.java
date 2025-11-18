package com.taskmanager.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

public class ProjectMemberUnitTest {

  @Test
  public void testConstructor_withUserAndProjectId_shouldSetCompositeKeyCorrectly() {
    // Arrange
    Project project = new Project();
    project.setId(1L);
    ProjectMember member = new ProjectMember(1L, project);
    // Assert
    assertEquals(1L, member.getUserId());
    assertEquals(1L, member.getProjectId());
  }

  @Test
  void testGetUserId_WhenIdIsNull_ReturnsNull() {
    // Arrange
    ProjectMember member = new ProjectMember();
    // Act
    Long userId = member.getUserId();
    // Assert
    assertNull(userId);
  }

  @Test
  void testEquals_twoInstancesWithSameId_shouldBeEqual() {
    Project project1 = new Project();
    project1.setId(1L);
    Project project2 = new Project();
    project2.setId(1L);
    // Arrange
    ProjectMember member1 = new ProjectMember(1L, project1);
    ProjectMember member2 = new ProjectMember(1L, project2);
    // Act & Assert
    assertEquals(member1.getId(), member2.getId());
  }
}
