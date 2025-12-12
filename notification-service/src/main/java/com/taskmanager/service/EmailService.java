package com.taskmanager.service;

public interface EmailService {
    void sendTaskAssignedEmail(String to, String subject, String body);
}
