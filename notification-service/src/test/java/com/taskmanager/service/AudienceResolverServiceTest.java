package com.taskmanager.service;

import com.taskmanager.client.ProjectClient;
import com.taskmanager.client.UserClient;
import com.taskmanager.domain.ResolvedAudience;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.dto.ProjectDto;
import com.taskmanager.dto.UserDto;
import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.events.enums.NotificationType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AudienceResolverService Tests")
class AudienceResolverServiceTest {

    @Mock
    private UserClient userClient;

    @Mock
    private ProjectClient projectClient;

    @InjectMocks
    private AudienceResolverService audienceResolverService;

    private String eventId;

    @BeforeEach
    void setUp() {
        eventId = UUID.randomUUID().toString();
    }

    @Nested
    @DisplayName("Null/Empty Audience Tests")
    class NullEmptyAudienceTests {

        @Test
        @DisplayName("Should return empty audience when audience is null")
        void shouldReturnEmptyWhenAudienceIsNull() {
            NotificationEventV1 event = createEventWithAudience(null);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertTrue(result.recipients().isEmpty());
            assertNull(result.actor());
            verifyNoInteractions(userClient);
        }

        @Test
        @DisplayName("Should return empty audience when selectors is null")
        void shouldReturnEmptyWhenSelectorsIsNull() {
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(null);
            NotificationEventV1 event = createEventWithAudience(audience);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertTrue(result.recipients().isEmpty());
            assertNull(result.actor());
            verifyNoInteractions(userClient);
        }

        @Test
        @DisplayName("Should return empty audience when selectors list is empty")
        void shouldReturnEmptyWhenSelectorsEmpty() {
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(List.of());
            NotificationEventV1 event = createEventWithAudience(audience);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertTrue(result.recipients().isEmpty());
            verifyNoInteractions(userClient);
        }
    }

    @Nested
    @DisplayName("UserIds Selector Tests")
    class UserIdsSelectorTests {

        @Test
        @DisplayName("Should resolve recipients from UserIds selector")
        void shouldResolveUserIdsSelector() {
            List<Long> userIds = List.of(100L, 200L);
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(
                    List.of(new NotificationEventV1.Audience.UserIds(userIds))
            );
            NotificationEventV1 event = createEventWithAudience(audience);

            List<UserDto> users = List.of(
                    new UserDto(100L, "John", "Doe", "john@example.com", "en"),
                    new UserDto(200L, "Jane", "Smith", "jane@example.com", "fr")
            );
            when(userClient.getUsersByIds(anyCollection())).thenReturn(users);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertEquals(2, result.recipients().size());
            assertTrue(result.recipients().stream()
                    .anyMatch(r -> r.email().equals("john@example.com")));
            assertTrue(result.recipients().stream()
                    .anyMatch(r -> r.email().equals("jane@example.com")));
        }

        @Test
        @DisplayName("Should handle null userIds in selector")
        void shouldHandleNullUserIdsInSelector() {
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(
                    List.of(new NotificationEventV1.Audience.UserIds(null))
            );
            NotificationEventV1 event = createEventWithAudience(audience);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertTrue(result.recipients().isEmpty());
            verifyNoInteractions(userClient);
        }

        @Test
        @DisplayName("Should combine multiple UserIds selectors")
        void shouldCombineMultipleUserIdsSelectors() {
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(List.of(
                    new NotificationEventV1.Audience.UserIds(List.of(100L)),
                    new NotificationEventV1.Audience.UserIds(List.of(200L, 300L))
            ));
            NotificationEventV1 event = createEventWithAudience(audience);

            List<UserDto> users = List.of(
                    new UserDto(100L, "John", "Doe", "john@example.com", "en"),
                    new UserDto(200L, "Jane", "Smith", "jane@example.com", "fr"),
                    new UserDto(300L, "Bob", "Wilson", "bob@example.com", "en")
            );
            when(userClient.getUsersByIds(anyCollection())).thenReturn(users);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertEquals(3, result.recipients().size());
        }

        @Test
        @DisplayName("Should deduplicate user IDs")
        void shouldDeduplicateUserIds() {
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(List.of(
                    new NotificationEventV1.Audience.UserIds(List.of(100L, 100L)),
                    new NotificationEventV1.Audience.UserIds(List.of(100L))
            ));
            NotificationEventV1 event = createEventWithAudience(audience);

            List<UserDto> users = List.of(
                    new UserDto(100L, "John", "Doe", "john@example.com", "en")
            );
            when(userClient.getUsersByIds(anyCollection())).thenReturn(users);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertEquals(1, result.recipients().size());
        }
    }

    @Nested
    @DisplayName("ProjectOwners Selector Tests")
    class ProjectOwnersSelectorTests {

        @Test
        @DisplayName("Should resolve project owner from ProjectOwners selector")
        void shouldResolveProjectOwnersSelector() {
            Long projectId = 10L;
            Long ownerId = 500L;
            
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(
                    List.of(new NotificationEventV1.Audience.ProjectOwners(projectId))
            );
            NotificationEventV1 event = createEventWithAudience(audience);

            ProjectDto project = new ProjectDto(projectId, "Test Project", "Description", ownerId);
            when(projectClient.getProjectById(projectId)).thenReturn(Optional.of(project));

            UserDto owner = new UserDto(ownerId, "Owner", "User", "owner@example.com", "en");
            when(userClient.getUsersByIds(anyCollection())).thenReturn(List.of(owner));

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertEquals(1, result.recipients().size());
            assertEquals("owner@example.com", result.recipients().get(0).email());
            verify(projectClient).getProjectById(projectId);
        }

        @Test
        @DisplayName("Should handle project not found")
        void shouldHandleProjectNotFound() {
            Long projectId = 10L;
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(
                    List.of(new NotificationEventV1.Audience.ProjectOwners(projectId))
            );
            NotificationEventV1 event = createEventWithAudience(audience);

            when(projectClient.getProjectById(projectId)).thenReturn(Optional.empty());

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertTrue(result.recipients().isEmpty());
            verify(projectClient).getProjectById(projectId);
            verifyNoInteractions(userClient);
        }

        @Test
        @DisplayName("Should handle null project ID in selector")
        void shouldHandleNullProjectId() {
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(
                    List.of(new NotificationEventV1.Audience.ProjectOwners(null))
            );
            NotificationEventV1 event = createEventWithAudience(audience);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertTrue(result.recipients().isEmpty());
            verify(projectClient, never()).getProjectById(any());
        }
    }

    @Nested
    @DisplayName("Actor Resolution Tests")
    class ActorResolutionTests {

        @Test
        @DisplayName("Should resolve actor in single batch call with recipients")
        void shouldResolveActorInBatchCall() {
            Long recipientId = 100L;
            Long actorId = 50L;
            
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(
                    List.of(new NotificationEventV1.Audience.UserIds(List.of(recipientId)))
            );
            NotificationEventV1 event = createEventWithAudienceAndActor(audience, actorId);

            List<UserDto> users = List.of(
                    new UserDto(recipientId, "John", "Doe", "john@example.com", "en"),
                    new UserDto(actorId, "Admin", "User", "admin@example.com", "en")
            );
            when(userClient.getUsersByIds(anyCollection())).thenReturn(users);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertEquals(1, result.recipients().size());
            assertTrue(result.hasActor());
            assertEquals("Admin User", result.actorName());
            assertEquals(actorId, result.actor().userId());
            
            // Verify single batch call was made
            verify(userClient, times(1)).getUsersByIds(anyCollection());
        }

        @Test
        @DisplayName("Should handle null actor user ID")
        void shouldHandleNullActorUserId() {
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(
                    List.of(new NotificationEventV1.Audience.UserIds(List.of(100L)))
            );
            NotificationEventV1 event = createEventWithAudienceAndActor(audience, null);

            List<UserDto> users = List.of(
                    new UserDto(100L, "John", "Doe", "john@example.com", "en")
            );
            when(userClient.getUsersByIds(anyCollection())).thenReturn(users);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertFalse(result.hasActor());
            assertEquals("", result.actorName());
        }

        @Test
        @DisplayName("Should handle actor not found in user service")
        void shouldHandleActorNotFound() {
            Long recipientId = 100L;
            Long actorId = 999L; // Non-existent actor
            
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(
                    List.of(new NotificationEventV1.Audience.UserIds(List.of(recipientId)))
            );
            NotificationEventV1 event = createEventWithAudienceAndActor(audience, actorId);

            // Only recipient is returned, actor not found
            List<UserDto> users = List.of(
                    new UserDto(recipientId, "John", "Doe", "john@example.com", "en")
            );
            when(userClient.getUsersByIds(anyCollection())).thenReturn(users);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertEquals(1, result.recipients().size());
            assertFalse(result.hasActor());
            assertNull(result.actor());
        }
    }

    @Nested
    @DisplayName("Combined Selectors Tests")
    class CombinedSelectorsTests {

        @Test
        @DisplayName("Should combine UserIds and ProjectOwners selectors")
        void shouldCombineUserIdsAndProjectOwners() {
            Long projectId = 10L;
            Long ownerId = 500L;
            Long userId = 100L;
            
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(List.of(
                    new NotificationEventV1.Audience.UserIds(List.of(userId)),
                    new NotificationEventV1.Audience.ProjectOwners(projectId)
            ));
            NotificationEventV1 event = createEventWithAudience(audience);

            ProjectDto project = new ProjectDto(projectId, "Test Project", "Description", ownerId);
            when(projectClient.getProjectById(projectId)).thenReturn(Optional.of(project));

            List<UserDto> users = List.of(
                    new UserDto(userId, "John", "Doe", "john@example.com", "en"),
                    new UserDto(ownerId, "Owner", "User", "owner@example.com", "en")
            );
            when(userClient.getUsersByIds(anyCollection())).thenReturn(users);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertEquals(2, result.recipients().size());
        }

        @Test
        @DisplayName("Should not duplicate when owner is also in UserIds")
        void shouldNotDuplicateOwnerInUserIds() {
            Long projectId = 10L;
            Long ownerId = 100L; // Owner is same as user in UserIds
            
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(List.of(
                    new NotificationEventV1.Audience.UserIds(List.of(ownerId)),
                    new NotificationEventV1.Audience.ProjectOwners(projectId)
            ));
            NotificationEventV1 event = createEventWithAudience(audience);

            ProjectDto project = new ProjectDto(projectId, "Test Project", "Description", ownerId);
            when(projectClient.getProjectById(projectId)).thenReturn(Optional.of(project));

            List<UserDto> users = List.of(
                    new UserDto(ownerId, "John", "Doe", "john@example.com", "en")
            );
            when(userClient.getUsersByIds(anyCollection())).thenReturn(users);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertEquals(1, result.recipients().size());
        }
    }

    @Nested
    @DisplayName("User Not Found Tests")
    class UserNotFoundTests {

        @Test
        @DisplayName("Should filter out users not returned by user service")
        void shouldFilterOutMissingUsers() {
            NotificationEventV1.Audience audience = new NotificationEventV1.Audience(
                    List.of(new NotificationEventV1.Audience.UserIds(List.of(100L, 200L, 300L)))
            );
            NotificationEventV1 event = createEventWithAudience(audience);

            // Only return 2 out of 3 users
            List<UserDto> users = List.of(
                    new UserDto(100L, "John", "Doe", "john@example.com", "en"),
                    new UserDto(300L, "Bob", "Wilson", "bob@example.com", "en")
            );
            when(userClient.getUsersByIds(anyCollection())).thenReturn(users);

            ResolvedAudience result = audienceResolverService.resolve(event);

            assertEquals(2, result.recipients().size());
            assertTrue(result.recipients().stream()
                    .noneMatch(r -> r.userId() == 200L));
        }
    }

    private NotificationEventV1 createEventWithAudience(NotificationEventV1.Audience audience) {
        return new NotificationEventV1(
                1, eventId, NotificationType.TASK_ASSIGNED, Instant.now(),
                new NotificationEventV1.Producer("task-service", "1.0.0"),
                null, UUID.randomUUID().toString(),
                audience,
                null,
                Map.of("taskName", "Test Task"),
                null
        );
    }

    private NotificationEventV1 createEventWithAudienceAndActor(
            NotificationEventV1.Audience audience, Long actorUserId) {
        return new NotificationEventV1(
                1, eventId, NotificationType.TASK_ASSIGNED, Instant.now(),
                new NotificationEventV1.Producer("task-service", "1.0.0"),
                null, UUID.randomUUID().toString(),
                audience,
                new NotificationEventV1.Entities(1L, 10L, actorUserId, 100L),
                Map.of("taskName", "Test Task"),
                null
        );
    }
}
