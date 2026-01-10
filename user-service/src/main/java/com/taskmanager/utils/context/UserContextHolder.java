package com.taskmanager.utils.context;

/**
 * ThreadLocal holder for user context information. This allows accessing the current user's
 * information from anywhere in the application within the same request thread.
 */
public class UserContextHolder {
  private static final ThreadLocal<UserContext> contextHolder = new ThreadLocal<>();

  /** Set the user context for the current thread */
  public static void setContext(UserContext context) {
    contextHolder.set(context);
  }

  /**
   * Get the user context for the current thread
   *
   * @return UserContext or null if not set
   */
  public static UserContext getContext() {
    return contextHolder.get();
  }

  /**
   * Get the current user ID
   *
   * @return userId or null if not authenticated
   */
  public static Long getUserId() {
    UserContext context = getContext();
    return context != null ? context.getUserId() : null;
  }

  /**
   * Get the current user email
   *
   * @return email or null if not authenticated
   */
  public static String getUserEmail() {
    UserContext context = getContext();
    return context != null ? context.getEmail() : null;
  }

  /** Check if a user is currently authenticated */
  public static boolean isAuthenticated() {
    UserContext context = getContext();
    return context != null && context.isAuthenticated();
  }

  /**
   * Clear the context for the current thread. IMPORTANT: Must be called after request processing to
   * prevent memory leaks
   */
  public static void clear() {
    contextHolder.remove();
  }
}
