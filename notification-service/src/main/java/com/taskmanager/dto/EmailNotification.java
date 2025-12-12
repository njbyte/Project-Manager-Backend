package com.taskmanager.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EmailNotification {

    private String to;
    private String subject;
    private String body;
}