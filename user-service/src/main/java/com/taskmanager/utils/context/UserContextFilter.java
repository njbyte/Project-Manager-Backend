package com.taskmanager.utils.context;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Filter that extracts user information from request headers (set by API Gateway) and populates the
 * UserContextHolder for the current thread.
 */
@Slf4j
@Component
public class UserContextFilter extends OncePerRequestFilter {

  private static final String USER_ID_HEADER = "X-User-Id";
  private static final String USER_EMAIL_HEADER = "X-User-Email";

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {

    try {
      // Extract user info from headers
      String userIdHeader = request.getHeader(USER_ID_HEADER);
      String userEmail = request.getHeader(USER_EMAIL_HEADER);

      log.info("UserContextFilter - URI: {}, X-User-Id: {}, X-User-Email: {}", 
          request.getRequestURI(), userIdHeader, userEmail);

      if (userIdHeader != null && userEmail != null) {
        try {
          Long userId = Long.parseLong(userIdHeader);

          UserContext context = UserContext.builder().userId(userId).email(userEmail).build();

          UserContextHolder.setContext(context);
          log.debug("User context set: userId={}, email={}", userId, userEmail);
        } catch (NumberFormatException e) {
          log.warn("Invalid user ID format in header: {}", userIdHeader);
        }
      } else {
        log.debug("No user context headers found - request is unauthenticated");
      }

      // Continue the filter chain
      filterChain.doFilter(request, response);

    } finally {
      // CRITICAL: Always clear the context after request to prevent memory leaks
      // and context bleeding between requests
      UserContextHolder.clear();
    }
  }
}
