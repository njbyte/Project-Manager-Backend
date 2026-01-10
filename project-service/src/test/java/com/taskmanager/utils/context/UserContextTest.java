package com.taskmanager.utils.context;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("UserContext Tests")
class UserContextTest {

  @Test
  @DisplayName("Should create UserContext with builder")
  void shouldCreateUserContextWithBuilder() {
    // Given
    Long userId = 123L;
    String email = "test@example.com";

    // When
    UserContext context = UserContext.builder().userId(userId).email(email).build();

    // Then
    assertNotNull(context);
    assertEquals(userId, context.getUserId());
    assertEquals(email, context.getEmail());
  }

  @Test
  @DisplayName("Should create UserContext with constructor")
  void shouldCreateUserContextWithConstructor() {
    // Given
    Long userId = 456L;
    String email = "user@example.com";

    // When
    UserContext context = new UserContext(userId, email);

    // Then
    assertNotNull(context);
    assertEquals(userId, context.getUserId());
    assertEquals(email, context.getEmail());
  }

  @Test
  @DisplayName("Should create empty UserContext with no-args constructor")
  void shouldCreateEmptyUserContext() {
    // When
    UserContext context = new UserContext();

    // Then
    assertNotNull(context);
    assertNull(context.getUserId());
    assertNull(context.getEmail());
  }

  @Test
  @DisplayName("Should return true when context is authenticated")
  void shouldReturnTrueWhenAuthenticated() {
    // Given
    UserContext context =
        UserContext.builder().userId(789L).email("authenticated@example.com").build();

    // When
    boolean isAuthenticated = context.isAuthenticated();

    // Then
    assertTrue(isAuthenticated);
  }

  @Test
  @DisplayName("Should return false when userId is null")
  void shouldReturnFalseWhenUserIdIsNull() {
    // Given
    UserContext context = UserContext.builder().userId(null).email("user@example.com").build();

    // When
    boolean isAuthenticated = context.isAuthenticated();

    // Then
    assertFalse(isAuthenticated);
  }

  @Test
  @DisplayName("Should return false when email is null")
  void shouldReturnFalseWhenEmailIsNull() {
    // Given
    UserContext context = UserContext.builder().userId(123L).email(null).build();

    // When
    boolean isAuthenticated = context.isAuthenticated();

    // Then
    assertFalse(isAuthenticated);
  }

  @Test
  @DisplayName("Should return false when both userId and email are null")
  void shouldReturnFalseWhenBothAreNull() {
    // Given
    UserContext context = UserContext.builder().userId(null).email(null).build();

    // When
    boolean isAuthenticated = context.isAuthenticated();

    // Then
    assertFalse(isAuthenticated);
  }

  @Test
  @DisplayName("Should allow setting userId")
  void shouldAllowSettingUserId() {
    // Given
    UserContext context = new UserContext();
    Long newUserId = 999L;

    // When
    context.setUserId(newUserId);

    // Then
    assertEquals(newUserId, context.getUserId());
  }

  @Test
  @DisplayName("Should allow setting email")
  void shouldAllowSettingEmail() {
    // Given
    UserContext context = new UserContext();
    String newEmail = "newemail@example.com";

    // When
    context.setEmail(newEmail);

    // Then
    assertEquals(newEmail, context.getEmail());
  }

  @Test
  @DisplayName("Should implement equals correctly")
  void shouldImplementEqualsCorrectly() {
    // Given
    UserContext context1 = UserContext.builder().userId(123L).email("test@example.com").build();

    UserContext context2 = UserContext.builder().userId(123L).email("test@example.com").build();

    UserContext context3 = UserContext.builder().userId(456L).email("other@example.com").build();

    // Then
    assertEquals(context1, context2);
    assertNotEquals(context1, context3);
  }

  @Test
  @DisplayName("Should implement hashCode correctly")
  void shouldImplementHashCodeCorrectly() {
    // Given
    UserContext context1 = UserContext.builder().userId(123L).email("test@example.com").build();

    UserContext context2 = UserContext.builder().userId(123L).email("test@example.com").build();

    // Then
    assertEquals(context1.hashCode(), context2.hashCode());
  }

  @Test
  @DisplayName("Should implement toString correctly")
  void shouldImplementToStringCorrectly() {
    // Given
    UserContext context = UserContext.builder().userId(123L).email("test@example.com").build();

    // When
    String toString = context.toString();

    // Then
    assertNotNull(toString);
    assertTrue(toString.contains("123"));
    assertTrue(toString.contains("test@example.com"));
  }
}
