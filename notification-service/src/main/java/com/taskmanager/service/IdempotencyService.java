package com.taskmanager.service;


import com.taskmanager.model.InboxEntry;
import com.taskmanager.repository.InboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Prevent duplicate sends:
 * - Kafka retries
 * - producer duplicates
 * - consumer restarts
 */
@Service
public class IdempotencyService {

    private final InboxRepository inbox;

    public IdempotencyService(InboxRepository inbox) {
        this.inbox = inbox;
    }

    @Transactional
    public boolean tryStart(String idempotencyKey, String eventId) {
        if (inbox.existsByIdempotencyKey(idempotencyKey)) return false;
        inbox.save(new InboxEntry(null, idempotencyKey, eventId, "PROCESSING", Instant.now(), null));
        return true;
    }

    @Transactional
    public void markSucceeded(String idempotencyKey) {
        inbox.markStatus(idempotencyKey, "SUCCEEDED", null);
    }

    @Transactional
    public void markFailed(String idempotencyKey, String error) {
        inbox.markStatus(idempotencyKey, "FAILED", error);
    }
}
