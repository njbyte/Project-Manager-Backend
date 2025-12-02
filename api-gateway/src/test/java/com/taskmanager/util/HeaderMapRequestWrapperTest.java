package com.taskmanager.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Enumeration;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class HeaderMapRequestWrapperTest {

  @Test
  void addHeader_ShouldAddHeaderSuccessfully() {
    // Arrange
    MockHttpServletRequest originalRequest = new MockHttpServletRequest();
    originalRequest.addHeader("Original-Header", "OriginalValue");

    HeaderMapRequestWrapper wrapper = new HeaderMapRequestWrapper(originalRequest);

    // Act
    wrapper.addHeader("X-User-Id", "123");

    // Assert
    // 1. Check if we can retrieve it specifically
    assertEquals("123", wrapper.getHeader("X-User-Id"));

    // 2. Check if the original header is still there
    assertEquals("OriginalValue", wrapper.getHeader("Original-Header"));
  }

  @Test
  void getHeaderNames_ShouldIncludeNewHeaders() {
    // Arrange
    MockHttpServletRequest originalRequest = new MockHttpServletRequest();
    originalRequest.addHeader("Host", "localhost");

    HeaderMapRequestWrapper wrapper = new HeaderMapRequestWrapper(originalRequest);
    wrapper.addHeader("X-Custom", "Val");

    // Act
    Enumeration<String> headerNames = wrapper.getHeaderNames();
    boolean foundOriginal = false;
    boolean foundNew = false;

    while (headerNames.hasMoreElements()) {
      String name = headerNames.nextElement();
      if ("Host".equalsIgnoreCase(name)) foundOriginal = true;
      if ("X-Custom".equals(name)) foundNew = true;
    }

    // Assert
    assertTrue(foundOriginal, "Should contain original headers");
    assertTrue(foundNew, "Should contain added headers");
  }
}
