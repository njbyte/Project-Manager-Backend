package com.taskmanager.utils.context;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.*;

@DisplayName("UserContextHolder Tests")
class UserContextHolderTest {

  @BeforeEach
  void setUp() {
    // Ensure clean state before each test
    UserContextHolder.clear();
  }

  @AfterEach
  void tearDown() {
    // Clean up after each test to prevent test pollution
    UserContextHolder.clear();
  }

  @Test
  @DisplayName("Should set and get context")
  void shouldSetAndGetContext() {
    // Given
    UserContext context = UserContext.builder().userId(123L).email("test@example.com").build();

    // When
    UserContextHolder.setContext(context);
    UserContext retrievedContext = UserContextHolder.getContext();

    // Then
    assertNotNull(retrievedContext);
    assertEquals(context.getUserId(), retrievedContext.getUserId());
    assertEquals(context.getEmail(), retrievedContext.getEmail());
  }

  @Test
  @DisplayName("Should return null when context is not set")
  void shouldReturnNullWhenContextNotSet() {
    // When
    UserContext context = UserContextHolder.getContext();

    // Then
    assertNull(context);
  }

  @Test
  @DisplayName("Should get userId from context")
  void shouldGetUserIdFromContext() {
    // Given
    Long expectedUserId = 456L;
    UserContext context =
        UserContext.builder().userId(expectedUserId).email("user@example.com").build();

    // When
    UserContextHolder.setContext(context);
    Long userId = UserContextHolder.getUserId();

    // Then
    assertNotNull(userId);
    assertEquals(expectedUserId, userId);
  }

  @Test
  @DisplayName("Should return null userId when context is not set")
  void shouldReturnNullUserIdWhenContextNotSet() {
    // When
    Long userId = UserContextHolder.getUserId();

    // Then
    assertNull(userId);
  }

  @Test
  @DisplayName("Should return null userId when context has null userId")
  void shouldReturnNullUserIdWhenContextHasNullUserId() {
    // Given
    UserContext context = UserContext.builder().userId(null).email("user@example.com").build();

    // When
    UserContextHolder.setContext(context);
    Long userId = UserContextHolder.getUserId();

    // Then
    assertNull(userId);
  }

  @Test
  @DisplayName("Should get email from context")
  void shouldGetEmailFromContext() {
    // Given
    String expectedEmail = "test@example.com";
    UserContext context = UserContext.builder().userId(789L).email(expectedEmail).build();

    // When
    UserContextHolder.setContext(context);
    String email = UserContextHolder.getUserEmail();

    // Then
    assertNotNull(email);
    assertEquals(expectedEmail, email);
  }

  @Test
  @DisplayName("Should return null email when context is not set")
  void shouldReturnNullEmailWhenContextNotSet() {
    // When
    String email = UserContextHolder.getUserEmail();

    // Then
    assertNull(email);
  }

  @Test
  @DisplayName("Should return null email when context has null email")
  void shouldReturnNullEmailWhenContextHasNullEmail() {
    // Given
    UserContext context = UserContext.builder().userId(123L).email(null).build();

    // When
    UserContextHolder.setContext(context);
    String email = UserContextHolder.getUserEmail();

    // Then
    assertNull(email);
  }

  @Test
  @DisplayName("Should return true when authenticated")
  void shouldReturnTrueWhenAuthenticated() {
    // Given
    UserContext context =
        UserContext.builder().userId(123L).email("authenticated@example.com").build();

    // When
    UserContextHolder.setContext(context);
    boolean isAuthenticated = UserContextHolder.isAuthenticated();

    // Then
    assertTrue(isAuthenticated);
  }

  @Test
  @DisplayName("Should return false when not authenticated")
  void shouldReturnFalseWhenNotAuthenticated() {
    // When
    boolean isAuthenticated = UserContextHolder.isAuthenticated();

    // Then
    assertFalse(isAuthenticated);
  }

  @Test
  @DisplayName("Should return false when context exists but not fully populated")
  void shouldReturnFalseWhenContextNotFullyPopulated() {
    // Given - context with missing email
    UserContext context = UserContext.builder().userId(123L).email(null).build();

    // When
    UserContextHolder.setContext(context);
    boolean isAuthenticated = UserContextHolder.isAuthenticated();

    // Then
    assertFalse(isAuthenticated);
  }

  @Test
  @DisplayName("Should clear context")
  void shouldClearContext() {
    // Given
    UserContext context = UserContext.builder().userId(123L).email("test@example.com").build();
    UserContextHolder.setContext(context);

    // When
    UserContextHolder.clear();
    UserContext retrievedContext = UserContextHolder.getContext();

    // Then
    assertNull(retrievedContext);
    assertNull(UserContextHolder.getUserId());
    assertNull(UserContextHolder.getUserEmail());
    assertFalse(UserContextHolder.isAuthenticated());
  }

  @Test
  @DisplayName("Should not throw exception when clearing empty context")
  void shouldNotThrowExceptionWhenClearingEmptyContext() {
    // When/Then
    assertDoesNotThrow(() -> UserContextHolder.clear());
  }

  @Test
  @DisplayName("Should override previous context")
  void shouldOverridePreviousContext() {
    // Given
    UserContext context1 = UserContext.builder().userId(123L).email("first@example.com").build();

    UserContext context2 = UserContext.builder().userId(456L).email("second@example.com").build();

    // When
    UserContextHolder.setContext(context1);
    UserContextHolder.setContext(context2);
    UserContext retrievedContext = UserContextHolder.getContext();

    // Then
    assertNotNull(retrievedContext);
    assertEquals(456L, retrievedContext.getUserId());
    assertEquals("second@example.com", retrievedContext.getEmail());
  }

  @Test
  @DisplayName("Should be thread-safe - different threads have different contexts")
  void shouldBeThreadSafe() throws InterruptedException {
    // Given
    int numberOfThreads = 10;
    ExecutorService executorService = Executors.newFixedThreadPool(numberOfThreads);
    CountDownLatch latch = new CountDownLatch(numberOfThreads);
    List<AssertionError> errors = new ArrayList<>();

    // When - Each thread sets its own context
    for (long i = 0; i < numberOfThreads; i++) {
      final Long userId = i;
      executorService.submit(
          () -> {
            try {
              // Set context for this thread
              UserContext context =
                  UserContext.builder()
                      .userId(userId)
                      .email("user" + userId + "@example.com")
                      .build();
              UserContextHolder.setContext(context);

              // Small delay to ensure threads are running concurrently
              Thread.sleep(10);

              // Verify this thread's context is correct
              Long retrievedUserId = UserContextHolder.getUserId();
              String retrievedEmail = UserContextHolder.getUserEmail();

              if (!userId.equals(retrievedUserId)) {
                errors.add(
                    new AssertionError(
                        "Expected userId " + userId + " but got " + retrievedUserId));
              }

              if (!("user" + userId + "@example.com").equals(retrievedEmail)) {
                errors.add(
                    new AssertionError(
                        "Expected email user" + userId + "@example.com but got " + retrievedEmail));
              }

              // Clean up
              UserContextHolder.clear();
            } catch (Exception e) {
              errors.add(new AssertionError("Thread execution failed", e));
            } finally {
              latch.countDown();
            }
          });
    }

    // Wait for all threads to complete
    latch.await(5, TimeUnit.SECONDS);
    executorService.shutdown();
    executorService.awaitTermination(5, TimeUnit.SECONDS);

    // Then - No errors should have occurred
    if (!errors.isEmpty()) {
      StringBuilder sb = new StringBuilder("Thread safety test failed with errors:\n");
      errors.forEach(e -> sb.append(e.getMessage()).append("\n"));
      fail(sb.toString());
    }
  }

  @Test
  @DisplayName("Should handle null context gracefully")
  void shouldHandleNullContextGracefully() {
    // When
    UserContextHolder.setContext(null);

    // Then
    assertNull(UserContextHolder.getContext());
    assertNull(UserContextHolder.getUserId());
    assertNull(UserContextHolder.getUserEmail());
    assertFalse(UserContextHolder.isAuthenticated());
  }

  @Test
  @DisplayName("Should maintain context within same thread across method calls")
  void shouldMaintainContextAcrossMethodCalls() {
    // Given
    UserContext context =
        UserContext.builder().userId(999L).email("persistent@example.com").build();

    // When
    UserContextHolder.setContext(context);
    Long userId1 = getUserIdFromHelper();
    String email1 = getUserEmailFromHelper();
    Long userId2 = UserContextHolder.getUserId();

    // Then
    assertEquals(999L, userId1);
    assertEquals("persistent@example.com", email1);
    assertEquals(userId1, userId2);
  }

  // Helper method to test context persistence
  private Long getUserIdFromHelper() {
    return UserContextHolder.getUserId();
  }

  private String getUserEmailFromHelper() {
    return UserContextHolder.getUserEmail();
  }

  @Test
  @DisplayName("Should isolate contexts between sequential operations")
  void shouldIsolateContextsBetweenSequentialOperations() {
    // First operation
    UserContext context1 = UserContext.builder().userId(111L).email("first@example.com").build();
    UserContextHolder.setContext(context1);
    assertEquals(111L, UserContextHolder.getUserId());
    UserContextHolder.clear();

    // Second operation - context should be clean
    assertNull(UserContextHolder.getContext());

    // Third operation
    UserContext context2 = UserContext.builder().userId(222L).email("second@example.com").build();
    UserContextHolder.setContext(context2);
    assertEquals(222L, UserContextHolder.getUserId());
  }
}
