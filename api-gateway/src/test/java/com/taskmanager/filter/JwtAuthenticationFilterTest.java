package com.taskmanager.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.util.HeaderMapRequestWrapper;
import com.taskmanager.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

  @Mock private JwtUtil jwtUtil;
  @Mock private FilterChain filterChain;

  @InjectMocks private JwtAuthenticationFilter jwtAuthenticationFilter;

  @Test
  void doFilterInternal_ShouldAddHeaders_WhenTokenIsValid() throws ServletException, IOException {
    // Arrange
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader("Authorization", "Bearer valid_token_123");
    MockHttpServletResponse response = new MockHttpServletResponse();

    // Mock the JWT Claims
    Claims claims = Jwts.claims().subject("test@test.com").add("userId", 101L).build();

    when(jwtUtil.extractClaims("valid_token_123")).thenReturn(claims);

    // Act
    jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

    // Assert
    // 1. Verify SecurityContext is set
    assertNotNull(SecurityContextHolder.getContext().getAuthentication());
    assertEquals(
        "test@test.com", SecurityContextHolder.getContext().getAuthentication().getPrincipal());

    // 2. Capture the Request passed to the next filter
    ArgumentCaptor<HttpServletRequest> requestCaptor =
        ArgumentCaptor.forClass(HttpServletRequest.class);
    verify(filterChain).doFilter(requestCaptor.capture(), eq(response));

    HttpServletRequest passedRequest = requestCaptor.getValue();

    // 3. Verify it is wrapped and has our headers
    assertTrue(passedRequest instanceof HeaderMapRequestWrapper);
    assertEquals("101", passedRequest.getHeader("X-User-Id"));
    assertEquals("test@test.com", passedRequest.getHeader("X-User-Email"));

    // Cleanup context for other tests
    SecurityContextHolder.clearContext();
  }

  @Test
  void doFilterInternal_ShouldContinueNormal_WhenNoToken() throws ServletException, IOException {
    // Arrange
    MockHttpServletRequest request = new MockHttpServletRequest(); // No Auth Header
    MockHttpServletResponse response = new MockHttpServletResponse();

    // Act
    jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

    // Assert
    verify(jwtUtil, never()).extractClaims(anyString());
    // Verify original request passed (not wrapped)
    verify(filterChain).doFilter(request, response);
  }

  @Test
  void doFilterInternal_ShouldClearContext_WhenTokenInvalid() throws ServletException, IOException {
    // Arrange
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader("Authorization", "Bearer bad_token");
    MockHttpServletResponse response = new MockHttpServletResponse();

    // Mock Exception
    when(jwtUtil.extractClaims("bad_token")).thenThrow(new RuntimeException("Invalid Token"));

    // Act
    jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

    // Assert
    assertNull(SecurityContextHolder.getContext().getAuthentication());
    // Should still continue chain (to let Security Config decide 401)
    verify(filterChain).doFilter(request, response);
  }
}
