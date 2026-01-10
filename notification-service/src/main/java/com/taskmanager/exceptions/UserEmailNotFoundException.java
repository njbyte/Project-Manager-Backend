package com.taskmanager.exceptions;

public class UserEmailNotFoundException extends NotificationException {

    public UserEmailNotFoundException(Long userId) {
        super("Email not found for user with id: " + userId);
    }
}