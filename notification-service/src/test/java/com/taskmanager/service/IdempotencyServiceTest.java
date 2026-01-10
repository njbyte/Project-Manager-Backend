package com.taskmanager.service;

import com.taskmanager.model.InboxEntry;
import com.taskmanager.repository.InboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("IdempotencyService Tests")
class IdempotencyServiceTest {

    @Mock
    private InboxRepository inboxRepository;

    @InjectMocks
    private IdempotencyService idempotencyService;

    private String idempotencyKey;
    private String eventId;

    @BeforeEach
    void setUp() {
        idempotencyKey = UUID.randomUUID().toString();
        eventId = UUID.randomUUID().toString();
    }

    @Nested
    @DisplayName("tryStart Tests")
    class TryStartTests {

        @Test
        @DisplayName("Should return true and save entry when key does not exist")
        void shouldReturnTrueWhenKeyDoesNotExist() {
            when(inboxRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(false);

            boolean result = idempotencyService.tryStart(idempotencyKey, eventId);

            assertTrue(result);
            verify(inboxRepository).save(any(InboxEntry.class));
        }

        @Test
        @DisplayName("Should return false when key already exists")
        void shouldReturnFalseWhenKeyExists() {
            when(inboxRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(true);

            boolean result = idempotencyService.tryStart(idempotencyKey, eventId);

            assertFalse(result);
            verify(inboxRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should save inbox entry with PROCESSING status")
        void shouldSaveEntryWithProcessingStatus() {
            when(inboxRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(false);

            idempotencyService.tryStart(idempotencyKey, eventId);

            ArgumentCaptor<InboxEntry> captor = ArgumentCaptor.forClass(InboxEntry.class);
            verify(inboxRepository).save(captor.capture());

            InboxEntry savedEntry = captor.getValue();
            assertEquals(idempotencyKey, savedEntry.idempotencyKey);
            assertEquals(eventId, savedEntry.eventId);
            assertEquals("PROCESSING", savedEntry.status);
            assertNotNull(savedEntry.createdAt);
            assertNull(savedEntry.lastError);
        }
    }

    @Nested
    @DisplayName("markSucceeded Tests")
    class MarkSucceededTests {

        @Test
        @DisplayName("Should update status to SUCCEEDED")
        void shouldMarkAsSucceeded() {
            idempotencyService.markSucceeded(idempotencyKey);

            verify(inboxRepository).markStatus(idempotencyKey, "SUCCEEDED", null);
        }

        @Test
        @DisplayName("Should pass null error when marking as succeeded")
        void shouldPassNullError() {
            idempotencyService.markSucceeded(idempotencyKey);

            verify(inboxRepository).markStatus(eq(idempotencyKey), eq("SUCCEEDED"), isNull());
        }
    }

    @Nested
    @DisplayName("markFailed Tests")
    class MarkFailedTests {

        @Test
        @DisplayName("Should update status to FAILED with error message")
        void shouldMarkAsFailed() {
            String errorMessage = "Processing failed due to network error";

            idempotencyService.markFailed(idempotencyKey, errorMessage);

            verify(inboxRepository).markStatus(idempotencyKey, "FAILED", errorMessage);
        }

        @Test
        @DisplayName("Should handle null error message")
        void shouldHandleNullErrorMessage() {
            idempotencyService.markFailed(idempotencyKey, null);

            verify(inboxRepository).markStatus(idempotencyKey, "FAILED", null);
        }

        @Test
        @DisplayName("Should handle empty error message")
        void shouldHandleEmptyErrorMessage() {
            idempotencyService.markFailed(idempotencyKey, "");

            verify(inboxRepository).markStatus(idempotencyKey, "FAILED", "");
        }
    }

    @Nested
    @DisplayName("Duplicate Prevention Tests")
    class DuplicatePreventionTests {

        @Test
        @DisplayName("Should prevent processing same event twice")
        void shouldPreventDuplicateProcessing() {
            // First call - key does not exist
            when(inboxRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(false);
            boolean firstResult = idempotencyService.tryStart(idempotencyKey, eventId);
            assertTrue(firstResult);

            // Second call - key now exists
            when(inboxRepository.existsByIdempotencyKey(idempotencyKey)).thenReturn(true);
            boolean secondResult = idempotencyService.tryStart(idempotencyKey, eventId);
            assertFalse(secondResult);

            // Save should only be called once
            verify(inboxRepository, times(1)).save(any());
        }
    }
}
