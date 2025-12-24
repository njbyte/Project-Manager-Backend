package com.taskmanager.model;



import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "notifications")
public class NotificationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public Long userId;

    @Column(nullable = false)
    public String type;

    @Column(nullable = false)
    public String channel;

    @Column(nullable = false)
    public String subject;

    @Lob
    @Column(nullable = false)
    public String body;

    @Column(nullable = false)
    public Instant createdAt;

    protected NotificationEntity() {}
}
