package com.taskmanager.exception;

public class ForbiddenException extends RuntimeException {
  public ForbiddenException() {
    super("You are not allowed to perform this action.");
  }
}
