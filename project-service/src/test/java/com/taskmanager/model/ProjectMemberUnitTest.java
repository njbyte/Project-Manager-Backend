package com.taskmanager.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

public class ProjectMemberUnitTest {
  @Test
  public void testConstructor_CreateValidMember() {
    // Given & When
    Project project = new Project();
    project.setId(1L);
    ProjectMember member = new ProjectMember(1L, project);

    // Then
    assertEquals(1L, member.getUserId());
    assertEquals(1L, member.getProjectId());
    assertEquals(project, member.getProject());
  }

  @Test
  void testGetUserId_WhenIdIsNull_ReturnsNull() {
    // Given
    ProjectMember member = new ProjectMember(null, null);

    // When
    Long userId = member.getUserId();

    // Then
    assertNull(userId);
  }
}
