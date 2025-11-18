package com.taskmanager.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

public class ProjectMemberIdUnitTest {
  @Test
  void testEquals_SameValues_ReturnsTrue() {
    // Given
    ProjectMemberId key1 = new ProjectMemberId(1L, 100L);
    ProjectMemberId key2 = new ProjectMemberId(1L, 100L);

    // When/Then
    assertEquals(key1, key2);
  }

  @Test
  void testEquals_DifferentUserId_ReturnsFalse() {
    // Given
    ProjectMemberId key1 = new ProjectMemberId(1L, 100L);
    ProjectMemberId key2 = new ProjectMemberId(2L, 100L);

    // When/Then
    assertNotEquals(key1, key2);
  }

  @Test
  void testEquals_DifferentProjectId_ReturnsFalse() {
    // Given
    ProjectMemberId key1 = new ProjectMemberId(1L, 100L);
    ProjectMemberId key2 = new ProjectMemberId(1L, 200L);

    // When/Then
    assertNotEquals(key1, key2);
  }

  @Test
  void testEquals_SameObject_ReturnsTrue() {
    // Given
    ProjectMemberId key = new ProjectMemberId(1L, 100L);

    // When/Then
    assertEquals(key, key);
  }

  @Test
  void testEquals_Null_ReturnsFalse() {
    // Given
    ProjectMemberId key = new ProjectMemberId(1L, 100L);

    // When/Then
    assertNotEquals(key, null);
  }

  /**
   * CRITICAL TEST: Verifies hashCode contract. If equals() returns true, hashCode() must return
   * same value. Without this, entities won't work in HashSet or HashMap.
   */
  @Test
  void testHashCode_EqualObjects_SameHashCode() {
    // Given
    ProjectMemberId key1 = new ProjectMemberId(1L, 100L);
    ProjectMemberId key2 = new ProjectMemberId(1L, 100L);

    // When/Then
    assertEquals(key1.hashCode(), key2.hashCode());
  }

  /**
   * Tests that keys can be used in HashSet. This simulates how JPA uses composite keys internally.
   */
  @Test
  void testHashCode_WorksInHashSet() {
    // Given
    ProjectMemberId key1 = new ProjectMemberId(1L, 100L);
    ProjectMemberId key2 = new ProjectMemberId(1L, 100L);
    ProjectMemberId key3 = new ProjectMemberId(2L, 100L);

    // When
    Set<ProjectMemberId> set = new HashSet<>();
    set.add(key1);
    set.add(key2); // Should not be added (duplicate)
    set.add(key3); // Should be added (different)

    // Then
    assertEquals(2, set.size());
    assertTrue(set.contains(key1));
    assertTrue(set.contains(key2)); // key2 equals key1
    assertTrue(set.contains(key3));
  }
}
