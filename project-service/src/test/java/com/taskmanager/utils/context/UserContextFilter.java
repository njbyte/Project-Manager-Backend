package com.taskmanager.utils.context;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserContextFilter Tests")
class UserContextFilterTest {

  @Mock private HttpServletRequest request;

  @Mock private HttpServletResponse response;

  @Mock private FilterChain filterChain;

  @InjectMocks private UserContextFilter userContextFilter;

  private static final String USER_ID_HEADER = "X-User-Id";
  private static final String USER_EMAIL_HEADER = "X-User-Email";

  @BeforeEach
  void setUp() {
    // Ensure clean state before each test
    UserContextHolder.clear();
  }

  @AfterEach
  void tearDown() {
    // Clean up after each test
    UserContextHolder.clear();
  }

  @Test
  @DisplayName("Should populate UserContext when valid headers are present")
  void shouldPopulateUserContextWhenValidHeadersPresent() throws ServletException, IOException {
    // Given
    String userId = "123";
    String userEmail = "test@example.com";

    when(request.getHeader(USER_ID_HEADER)).thenReturn(userId);
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn(userEmail);

    // When
    userContextFilter.doFilterInternal(request, response, filterChain);

    // Then
    verify(filterChain).doFilter(request, response);
    verify(request).getHeader(USER_ID_HEADER);
    verify(request).getHeader(USER_EMAIL_HEADER);

    // Context should be cleared after filter execution
    assertNull(UserContextHolder.getContext());
  }

  @Test
  @DisplayName("Should set context during filter execution")
  void shouldSetContextDuringFilterExecution() throws ServletException, IOException {
    // Given
    String userId = "456";
    String userEmail = "user@example.com";

    when(request.getHeader(USER_ID_HEADER)).thenReturn(userId);
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn(userEmail);

    // When
    doAnswer(
            invocation -> {
              // Verify context is set during filter chain execution
              UserContext context = UserContextHolder.getContext();
              assertNotNull(context);
              assertEquals(456L, context.getUserId());
              assertEquals("user@example.com", context.getEmail());
              assertTrue(UserContextHolder.isAuthenticated());
              return null;
            })
        .when(filterChain)
        .doFilter(request, response);

    userContextFilter.doFilterInternal(request, response, filterChain);

    // Then
    verify(filterChain).doFilter(request, response);
  }

  @Test
  @DisplayName("Should not populate context when userId header is missing")
  void shouldNotPopulateContextWhenUserIdHeaderMissing() throws ServletException, IOException {
    // Given
    when(request.getHeader(USER_ID_HEADER)).thenReturn(null);
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn("test@example.com");

    // When
    doAnswer(
            invocation -> {
              // Verify context is NOT set
              assertNull(UserContextHolder.getContext());
              return null;
            })
        .when(filterChain)
        .doFilter(request, response);

    userContextFilter.doFilterInternal(request, response, filterChain);

    // Then
    verify(filterChain).doFilter(request, response);
  }

  @Test
  @DisplayName("Should not populate context when email header is missing")
  void shouldNotPopulateContextWhenEmailHeaderMissing() throws ServletException, IOException {
    // Given
    when(request.getHeader(USER_ID_HEADER)).thenReturn("123");
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn(null);

    // When
    doAnswer(
            invocation -> {
              // Verify context is NOT set
              assertNull(UserContextHolder.getContext());
              return null;
            })
        .when(filterChain)
        .doFilter(request, response);

    userContextFilter.doFilterInternal(request, response, filterChain);

    // Then
    verify(filterChain).doFilter(request, response);
  }

  @Test
  @DisplayName("Should not populate context when both headers are missing")
  void shouldNotPopulateContextWhenBothHeadersMissing() throws ServletException, IOException {
    // Given
    when(request.getHeader(USER_ID_HEADER)).thenReturn(null);
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn(null);

    // When
    doAnswer(
            invocation -> {
              // Verify context is NOT set
              assertNull(UserContextHolder.getContext());
              return null;
            })
        .when(filterChain)
        .doFilter(request, response);

    userContextFilter.doFilterInternal(request, response, filterChain);

    // Then
    verify(filterChain).doFilter(request, response);
  }

  @Test
  @DisplayName("Should handle invalid userId format gracefully")
  void shouldHandleInvalidUserIdFormatGracefully() throws ServletException, IOException {
    // Given
    String invalidUserId = "not-a-number";
    String userEmail = "test@example.com";

    when(request.getHeader(USER_ID_HEADER)).thenReturn(invalidUserId);
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn(userEmail);

    // When
    doAnswer(
            invocation -> {
              // Verify context is NOT set due to parse error
              assertNull(UserContextHolder.getContext());
              return null;
            })
        .when(filterChain)
        .doFilter(request, response);

    userContextFilter.doFilterInternal(request, response, filterChain);

    // Then
    verify(filterChain).doFilter(request, response);
    // No exception should be thrown
  }

  @Test
  @DisplayName("Should handle empty userId header")
  void shouldHandleEmptyUserIdHeader() throws ServletException, IOException {
    // Given
    when(request.getHeader(USER_ID_HEADER)).thenReturn("");
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn("test@example.com");

    // When
    doAnswer(
            invocation -> {
              // Verify context is NOT set
              assertNull(UserContextHolder.getContext());
              return null;
            })
        .when(filterChain)
        .doFilter(request, response);

    userContextFilter.doFilterInternal(request, response, filterChain);

    // Then
    verify(filterChain).doFilter(request, response);
  }

  @Test
  @DisplayName("Should handle empty email header")
  void shouldHandleEmptyEmailHeader() throws ServletException, IOException {
    // Given
    when(request.getHeader(USER_ID_HEADER)).thenReturn("123");
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn("");

    // When
    doAnswer(
            invocation -> {
              // Empty string is still truthy, so context will be set
              UserContext context = UserContextHolder.getContext();
              assertNotNull(context);
              assertEquals(123L, context.getUserId());
              assertEquals("", context.getEmail());
              return null;
            })
        .when(filterChain)
        .doFilter(request, response);

    userContextFilter.doFilterInternal(request, response, filterChain);

    // Then
    verify(filterChain).doFilter(request, response);
  }

  @Test
  @DisplayName("Should clear context even if filter chain throws exception")
  void shouldClearContextEvenIfFilterChainThrowsException() throws ServletException, IOException {
    // Given
    String userId = "789";
    String userEmail = "exception@example.com";

    when(request.getHeader(USER_ID_HEADER)).thenReturn(userId);
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn(userEmail);

    ServletException expectedException = new ServletException("Test exception");
    doThrow(expectedException).when(filterChain).doFilter(request, response);

    // When/Then
    assertThrows(
        ServletException.class,
        () -> {
          userContextFilter.doFilterInternal(request, response, filterChain);
        });

    // Context should still be cleared despite exception
    assertNull(UserContextHolder.getContext());
  }

  @Test
  @DisplayName("Should clear context even if IOException occurs")
  void shouldClearContextEvenIfIOExceptionOccurs() throws ServletException, IOException {
    // Given
    String userId = "999";
    String userEmail = "ioerror@example.com";

    when(request.getHeader(USER_ID_HEADER)).thenReturn(userId);
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn(userEmail);

    IOException expectedException = new IOException("Test IO exception");
    doThrow(expectedException).when(filterChain).doFilter(request, response);

    // When/Then
    assertThrows(
        IOException.class,
        () -> {
          userContextFilter.doFilterInternal(request, response, filterChain);
        });

    // Context should still be cleared despite exception
    assertNull(UserContextHolder.getContext());
  }

  @Test
  @DisplayName("Should handle very large userId")
  void shouldHandleVeryLargeUserId() throws ServletException, IOException {
    // Given
    String largeUserId = String.valueOf(Long.MAX_VALUE);
    String userEmail = "large@example.com";

    when(request.getHeader(USER_ID_HEADER)).thenReturn(largeUserId);
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn(userEmail);

    // When
    doAnswer(
            invocation -> {
              UserContext context = UserContextHolder.getContext();
              assertNotNull(context);
              assertEquals(Long.MAX_VALUE, context.getUserId());
              assertEquals("large@example.com", context.getEmail());
              return null;
            })
        .when(filterChain)
        .doFilter(request, response);

    userContextFilter.doFilterInternal(request, response, filterChain);

    // Then
    verify(filterChain).doFilter(request, response);
  }

  @Test
  @DisplayName("Should handle negative userId")
  void shouldHandleNegativeUserId() throws ServletException, IOException {
    // Given
    String negativeUserId = "-123";
    String userEmail = "negative@example.com";

    when(request.getHeader(USER_ID_HEADER)).thenReturn(negativeUserId);
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn(userEmail);

    // When
    doAnswer(
            invocation -> {
              UserContext context = UserContextHolder.getContext();
              assertNotNull(context);
              assertEquals(-123L, context.getUserId());
              assertEquals("negative@example.com", context.getEmail());
              return null;
            })
        .when(filterChain)
        .doFilter(request, response);

    userContextFilter.doFilterInternal(request, response, filterChain);

    // Then
    verify(filterChain).doFilter(request, response);
  }

  @Test
  @DisplayName("Should handle special characters in email")
  void shouldHandleSpecialCharactersInEmail() throws ServletException, IOException {
    // Given
    String userId = "555";
    String specialEmail = "user+test@example.co.uk";

    when(request.getHeader(USER_ID_HEADER)).thenReturn(userId);
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn(specialEmail);

    // When
    doAnswer(
            invocation -> {
              UserContext context = UserContextHolder.getContext();
              assertNotNull(context);
              assertEquals(555L, context.getUserId());
              assertEquals("user+test@example.co.uk", context.getEmail());
              return null;
            })
        .when(filterChain)
        .doFilter(request, response);

    userContextFilter.doFilterInternal(request, response, filterChain);

    // Then
    verify(filterChain).doFilter(request, response);
  }

  @Test
  @DisplayName("Should process multiple requests independently")
  void shouldProcessMultipleRequestsIndependently() throws ServletException, IOException {
    // First request
    when(request.getHeader(USER_ID_HEADER)).thenReturn("111");
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn("first@example.com");

    userContextFilter.doFilterInternal(request, response, filterChain);
    assertNull(UserContextHolder.getContext()); // Cleared after first request

    // Second request
    when(request.getHeader(USER_ID_HEADER)).thenReturn("222");
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn("second@example.com");

    doAnswer(
            invocation -> {
              UserContext context = UserContextHolder.getContext();
              assertNotNull(context);
              assertEquals(222L, context.getUserId());
              assertEquals("second@example.com", context.getEmail());
              return null;
            })
        .when(filterChain)
        .doFilter(request, response);

    userContextFilter.doFilterInternal(request, response, filterChain);
    assertNull(UserContextHolder.getContext()); // Cleared after second request
  }

  @Test
  @DisplayName("Should always call filter chain")
  void shouldAlwaysCallFilterChain() throws ServletException, IOException {
    // Given - no headers
    when(request.getHeader(USER_ID_HEADER)).thenReturn(null);
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn(null);

    // When
    userContextFilter.doFilterInternal(request, response, filterChain);

    // Then - filter chain should still be called
    verify(filterChain).doFilter(request, response);
  }

  @Test
  @DisplayName("Should handle userId with leading/trailing spaces")
  void shouldHandleUserIdWithSpaces() throws ServletException, IOException {
    // Given
    String userIdWithSpaces = " 123 ";
    String userEmail = "spaces@example.com";

    when(request.getHeader(USER_ID_HEADER)).thenReturn(userIdWithSpaces);
    when(request.getHeader(USER_EMAIL_HEADER)).thenReturn(userEmail);

    // When
    doAnswer(
            invocation -> {
              // The trim is not done in the filter, so parse will fail
              // Context should NOT be set
              assertNull(UserContextHolder.getContext());
              return null;
            })
        .when(filterChain)
        .doFilter(request, response);

    userContextFilter.doFilterInternal(request, response, filterChain);

    // Then
    verify(filterChain).doFilter(request, response);
  }
}
