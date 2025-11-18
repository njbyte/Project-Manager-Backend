package com.taskmanager.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class ProjectUnitTest {

  @Test
  void testConstructor_CreatesValidProject() {
    // Given/When
    Project project = new Project("Test Project", "Hello", 42L);

    // Then
    assertEquals("Test Project", project.getName());
    assertEquals(42, project.getOwnerId());
    assertNotNull(project.getMembers());
    assertTrue(project.getMembers().isEmpty());
  }

  @Test
  void testAddMember_AddsToCollection() {
    // Given
    Project project = new Project("Test Project", "Hello", 1L);
    project.setId(100L);

    // When
    project.addMember(42L);

    // Then
    assertEquals(1, project.getMembers().size());
    ProjectMember member = project.getMembers().iterator().next();
    assertEquals(42, member.getUserId());
    assertEquals(project, member.getProject());
  }

  @Test
  void testAddMember_MultipleMembers() {
    // Given
    Project project = new Project("Test Project", "Hello", 1L);
    project.setId(100L);

    // When
    project.addMember(42L);
    project.addMember(43L);
    project.addMember(44L);

    // Then
    assertEquals(3, project.getMembers().size());
  }

  /**
   * CRITICAL TEST: Verifies we can't add duplicate members. Set behavior + composite key
   * equals/hashCode prevent duplicates.
   */
  @Test
  void testAddMember_DuplicateUserId_DoesNotAddDuplicate() {
    // Given
    Project project = new Project("Test Project", "Hello", 1L);
    project.setId(100L);

    // When
    project.addMember(42L);
    project.addMember(42L); // Duplicate

    // Then
    assertEquals(1, project.getMembers().size());
  }

  @Test
  void testRemoveMember_RemovesFromCollection() {
    // Given
    Project project = new Project("Test Project", "Hello", 1L);
    project.setId(100L);
    project.addMember(42L);
    project.addMember(43L);

    // When
    project.removeMember(42L);

    // Then
    assertEquals(1, project.getMembers().size());
    assertFalse(project.getMembers().stream().anyMatch(m -> m.getUserId().equals(42L)));
  }

  @Test
  void testRemoveMember_NonExistentUser_NoError() {
    // Given
    Project project = new Project("Test Project", "Hello", 1L);
    project.setId(100L);
    project.addMember(42L);

    // When
    project.removeMember(999L); // Doesn't exist

    // Then
    assertEquals(1, project.getMembers().size());
  }
}
