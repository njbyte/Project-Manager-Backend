package com.taskmanager.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "notification_inbox", indexes = {
        @Index(name = "idx_inbox_idempotency", columnList = "idempotency_key", unique = true)
})
public class InboxEntry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "idempotency_key", nullable = false, unique = true)
    public String idempotencyKey;

    @Column(name = "event_id", nullable = false)
    public String eventId;

    @Column(name = "status", nullable = false)
    public String status;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    @Column(name = "last_error")
    public String lastError;

    protected InboxEntry() {}

    public InboxEntry(Long id, String idempotencyKey, String eventId, String status, Instant createdAt, String lastError) {
        this.id = id;
        this.idempotencyKey = idempotencyKey;
        this.eventId = eventId;
        this.status = status;
        this.createdAt = createdAt;
        this.lastError = lastError;
    }
}
