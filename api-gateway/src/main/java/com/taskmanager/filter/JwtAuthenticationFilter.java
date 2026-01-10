package com.taskmanager.filter;

import com.taskmanager.util.HeaderMapRequestWrapper;
import com.taskmanager.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.lang.Collections;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
  private final JwtUtil jwtUtil;

  @Override
  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain filterChain)
      throws IOException, ServletException {
    String authHeader = req.getHeader("Authorization");

    if (authHeader != null && authHeader.startsWith("Bearer ")) {
      String token = authHeader.substring(7);
      try {
        Claims claims = jwtUtil.extractClaims(token);
        String email = claims.getSubject();
        // JJWT stores numbers as Integer by default, so we need to handle both cases
        Number userIdNum = claims.get("userId", Number.class);
        Long userId = userIdNum != null ? userIdNum.longValue() : null;

        if (email != null
            && userId != null
            && SecurityContextHolder.getContext().getAuthentication() == null) {
          // Set Spring Security Context (So the Gateway knows that the user is authenticated)
          UsernamePasswordAuthenticationToken authToken =
              new UsernamePasswordAuthenticationToken(email, null, Collections.emptyList());
          SecurityContextHolder.getContext().setAuthentication(authToken);

          // Add user info to request headers for downstream services
          HeaderMapRequestWrapper requestWrapper = new HeaderMapRequestWrapper(req);
          requestWrapper.addHeader("X-User-Id", String.valueOf(userId));
          requestWrapper.addHeader("X-User-Email", email);

          // Continue filter chain with wrapped request
          filterChain.doFilter(requestWrapper, res);
          return;
        }
      } catch (Exception e) {
        // The token was sent, but it is bad (Expired, Fake, Malformed)
        // We MUST ensure the context is empty so they don't get in by accident
        SecurityContextHolder.clearContext();

        // We continue. The Authorization Filter will see the empty context
        // and throw 401 Unauthorized automatically.
      }
    }
    /**
     * If no valid JWT is present, continue the filter chain without modifying the request. user can
     * still access public endpoints /login /register
     */
    filterChain.doFilter(req, res);
  }
}
