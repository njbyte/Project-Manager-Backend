package com.taskmanager.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ResolvedAudience Tests")
class ResolvedAudienceTest {

    @Nested
    @DisplayName("Constructor Tests")
    class ConstructorTests {

        @Test
        @DisplayName("Should create ResolvedAudience with recipients and actor")
        void shouldCreateWithRecipientsAndActor() {
            ResolvedRecipient recipient = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");
            ResolvedRecipient actor = new ResolvedRecipient(50L, "Admin", "admin@example.com", "en");

            ResolvedAudience audience = new ResolvedAudience(List.of(recipient), actor);

            assertEquals(1, audience.recipients().size());
            assertEquals(recipient, audience.recipients().get(0));
            assertEquals(actor, audience.actor());
        }

        @Test
        @DisplayName("Should create ResolvedAudience with recipients only using convenience constructor")
        void shouldCreateWithRecipientsOnly() {
            ResolvedRecipient recipient = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");

            ResolvedAudience audience = new ResolvedAudience(List.of(recipient));

            assertEquals(1, audience.recipients().size());
            assertNull(audience.actor());
        }

        @Test
        @DisplayName("Should create ResolvedAudience with empty recipients list")
        void shouldCreateWithEmptyRecipients() {
            ResolvedAudience audience = new ResolvedAudience(List.of(), null);

            assertTrue(audience.recipients().isEmpty());
            assertNull(audience.actor());
        }

        @Test
        @DisplayName("Should create ResolvedAudience with null actor")
        void shouldCreateWithNullActor() {
            ResolvedRecipient recipient = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");

            ResolvedAudience audience = new ResolvedAudience(List.of(recipient), null);

            assertNull(audience.actor());
        }
    }

    @Nested
    @DisplayName("hasActor Tests")
    class HasActorTests {

        @Test
        @DisplayName("Should return true when actor is present")
        void shouldReturnTrueWhenActorPresent() {
            ResolvedRecipient actor = new ResolvedRecipient(50L, "Admin", "admin@example.com", "en");
            ResolvedAudience audience = new ResolvedAudience(List.of(), actor);

            assertTrue(audience.hasActor());
        }

        @Test
        @DisplayName("Should return false when actor is null")
        void shouldReturnFalseWhenActorIsNull() {
            ResolvedAudience audience = new ResolvedAudience(List.of(), null);

            assertFalse(audience.hasActor());
        }

        @Test
        @DisplayName("Should return false when using convenience constructor")
        void shouldReturnFalseWithConvenienceConstructor() {
            ResolvedAudience audience = new ResolvedAudience(List.of());

            assertFalse(audience.hasActor());
        }
    }

    @Nested
    @DisplayName("actorName Tests")
    class ActorNameTests {

        @Test
        @DisplayName("Should return actor name when actor is present")
        void shouldReturnActorNameWhenPresent() {
            ResolvedRecipient actor = new ResolvedRecipient(50L, "Admin User", "admin@example.com", "en");
            ResolvedAudience audience = new ResolvedAudience(List.of(), actor);

            assertEquals("Admin User", audience.actorName());
        }

        @Test
        @DisplayName("Should return empty string when actor is null")
        void shouldReturnEmptyStringWhenActorNull() {
            ResolvedAudience audience = new ResolvedAudience(List.of(), null);

            assertEquals("", audience.actorName());
        }

        @Test
        @DisplayName("Should return empty string with convenience constructor")
        void shouldReturnEmptyStringWithConvenienceConstructor() {
            ResolvedAudience audience = new ResolvedAudience(List.of());

            assertEquals("", audience.actorName());
        }
    }

    @Nested
    @DisplayName("Multiple Recipients Tests")
    class MultipleRecipientsTests {

        @Test
        @DisplayName("Should handle multiple recipients")
        void shouldHandleMultipleRecipients() {
            List<ResolvedRecipient> recipients = List.of(
                    new ResolvedRecipient(100L, "John Doe", "john@example.com", "en"),
                    new ResolvedRecipient(200L, "Jane Smith", "jane@example.com", "fr"),
                    new ResolvedRecipient(300L, "Bob Wilson", "bob@example.com", "de")
            );

            ResolvedAudience audience = new ResolvedAudience(recipients, null);

            assertEquals(3, audience.recipients().size());
        }

        @Test
        @DisplayName("Should preserve recipient order")
        void shouldPreserveRecipientOrder() {
            ResolvedRecipient first = new ResolvedRecipient(100L, "First", "first@example.com", "en");
            ResolvedRecipient second = new ResolvedRecipient(200L, "Second", "second@example.com", "en");
            ResolvedRecipient third = new ResolvedRecipient(300L, "Third", "third@example.com", "en");

            ResolvedAudience audience = new ResolvedAudience(List.of(first, second, third), null);

            assertEquals(first, audience.recipients().get(0));
            assertEquals(second, audience.recipients().get(1));
            assertEquals(third, audience.recipients().get(2));
        }
    }
}
