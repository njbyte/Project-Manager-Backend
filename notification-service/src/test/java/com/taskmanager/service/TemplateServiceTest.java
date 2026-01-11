package com.taskmanager.service;

import com.taskmanager.client.ProjectClient;
import com.taskmanager.domain.NotificationMessage;
import com.taskmanager.domain.ResolvedRecipient;
import com.taskmanager.events.NotificationEventV1;
import com.taskmanager.events.enums.NotificationType;
import com.taskmanager.service.template.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TemplateService Tests")
class TemplateServiceTest {

    @Mock
    private ProjectClient projectClient;

    private TemplateService templateService;
    private ResolvedRecipient recipient;
    private String eventId;

    @BeforeEach
    void setUp() {
        eventId = UUID.randomUUID().toString();
        recipient = new ResolvedRecipient(100L, "John Doe", "john@example.com", "en");
        
        // Initialize with all template implementations
        List<EmailTemplate> templates = List.of(
                new TaskAssignedTemplate(),
                new TaskStatusUpdatedTemplate(),
                new TaskUpdatedTemplate(),
                new ProjectMemberAddedTemplate(),
                new ProjectMemberRemovedTemplate(),
                new ProjectDeletedTemplate(),
                new PasswordResetTemplate()
        );
        templateService = new TemplateService(projectClient, templates);
    }

    @Nested
    @DisplayName("TASK_ASSIGNED Template Tests")
    class TaskAssignedTemplateTests {

        @Test
        @DisplayName("Should render task assigned HTML email with all attributes")
        void shouldRenderTaskAssignedEmail() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.TASK_ASSIGNED,
                    Map.of(
                            "taskName", "Implement Login Feature",
                            "taskDescription", "Create login functionality",
                            "projectName", "MyProject",
                            "assignedBy", "Admin User"
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertEquals(NotificationEventV1.Channel.EMAIL, message.channel());
            assertTrue(message.isHtml(), "Task assigned email should be HTML");
            assertTrue(message.subject().contains("Implement Login Feature"));
            assertTrue(message.body().contains("John Doe"));
            assertTrue(message.body().contains("Implement Login Feature"));
            assertTrue(message.body().contains("Create login functionality"));
            assertTrue(message.body().contains("MyProject"));
            assertTrue(message.body().contains("Admin User"));
            assertTrue(message.body().contains("<!DOCTYPE html>"));
            assertTrue(message.body().contains("Syncro"));
        }

        @Test
        @DisplayName("Should render task assigned email with missing optional attributes")
        void shouldRenderTaskAssignedWithMissingOptionalAttributes() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.TASK_ASSIGNED,
                    Map.of("taskName", "Simple Task")
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.subject().contains("Simple Task"));
            assertTrue(message.body().contains("Simple Task"));
            assertFalse(message.body().contains("Assigned by")); // No assignedBy section
        }

        @Test
        @DisplayName("Should use default task name when not provided")
        void shouldUseDefaultTaskName() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.TASK_ASSIGNED, Map.of()
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.subject().contains("Unnamed Task"));
        }

        @Test
        @DisplayName("Should escape HTML special characters in task assigned template")
        void shouldEscapeHtmlSpecialCharacters() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.TASK_ASSIGNED,
                    Map.of(
                            "taskName", "Task <script>alert('xss')</script>",
                            "taskDescription", "Description with & and <tags>",
                            "projectName", "Project \"Test\""
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.body().contains("&lt;script&gt;"));
            assertTrue(message.body().contains("&amp;"));
            assertFalse(message.body().contains("<script>"));
        }
    }

    @Nested
    @DisplayName("TASK_STATUS_UPDATED Template Tests")
    class TaskStatusUpdatedTemplateTests {

        @Test
        @DisplayName("Should render task status updated HTML email with status transition")
        void shouldRenderStatusTransition() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.TASK_STATUS_UPDATED,
                    Map.of(
                            "taskName", "Bug Fix",
                            "projectName", "Core Module",
                            "oldStatus", "IN_PROGRESS",
                            "newStatus", "DONE"
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "Developer User");

            assertTrue(message.isHtml(), "Task status updated email should be HTML");
            
            assertTrue(message.subject().contains("Bug Fix"));
            assertTrue(message.body().contains("In Progress")); // Formatted status
            assertTrue(message.body().contains("Closed")); // Formatted status (DONE -> Closed)
            assertTrue(message.body().contains("Developer User"));
            assertTrue(message.body().contains("<!DOCTYPE html>"));
        }

        @Test
        @DisplayName("Should render without actor when actor name is empty")
        void shouldRenderWithoutActorWhenEmpty() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.TASK_STATUS_UPDATED,
                    Map.of(
                            "taskName", "Task",
                            "newStatus", "DONE"
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertFalse(message.body().contains("Updated by"));
        }

        @Test
        @DisplayName("Should include actor name in status update notification")
        void shouldIncludeActorName() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.TASK_STATUS_UPDATED,
                    Map.of(
                            "taskName", "Feature Task",
                            "newStatus", "DONE"
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "Jane Smith");

            assertTrue(message.body().contains("Updated by"));
            assertTrue(message.body().contains("Jane Smith"));
        }
    }

    @Nested
    @DisplayName("TASK_UPDATED Template Tests")
    class TaskUpdatedTemplateTests {

        @Test
        @DisplayName("Should render task updated HTML email")
        void shouldRenderTaskUpdatedEmail() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.TASK_UPDATED,
                    Map.of(
                            "taskName", "Updated Task",
                            "taskDescription", "New description",
                            "projectName", "ProjectX"
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.isHtml(), "Task updated email should be HTML");
            
            assertTrue(message.subject().contains("Updated Task"));
            assertTrue(message.body().contains("assigned to has been updated"));
            assertTrue(message.body().contains("New description"));
            assertTrue(message.body().contains("ProjectX"));
            assertTrue(message.body().contains("<!DOCTYPE html>"));
        }

        @Test
        @DisplayName("Should escape HTML special characters in task updated template")
        void shouldEscapeHtmlSpecialCharactersInTaskUpdated() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.TASK_UPDATED,
                    Map.of(
                            "taskName", "Task <script>alert('xss')</script>",
                            "taskDescription", "Desc with & and <tags>"
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.body().contains("&lt;script&gt;"));
            assertFalse(message.body().contains("<script>alert"));
        }
    }

    @Nested
    @DisplayName("PROJECT_MEMBER_ADDED Template Tests")
    class ProjectMemberAddedTemplateTests {

        @Test
        @DisplayName("Should render project member added HTML email")
        void shouldRenderProjectMemberAddedEmail() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PROJECT_MEMBER_ADDED,
                    Map.of("projectName", "New Project")
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.isHtml(), "Project member added email should be HTML");
            assertTrue(message.subject().contains("🎉"));
            assertTrue(message.subject().contains("New Project"));
            assertTrue(message.body().contains("Welcome"));
            assertTrue(message.body().contains("added to a new project"));
            assertTrue(message.body().contains("<!DOCTYPE html>"));
            assertTrue(message.body().contains("Syncro"));
        }

        @Test
        @DisplayName("Should escape HTML special characters in project member added template")
        void shouldEscapeHtmlSpecialCharactersInProjectMemberAdded() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PROJECT_MEMBER_ADDED,
                    Map.of("projectName", "Project <script>xss</script>")
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.body().contains("&lt;script&gt;"));
            assertFalse(message.body().contains("<script>xss"));
        }
    }

    @Nested
    @DisplayName("PROJECT_MEMBER_REMOVED Template Tests")
    class ProjectMemberRemovedTemplateTests {

        @Test
        @DisplayName("Should render project member removed HTML email with reason")
        void shouldRenderProjectMemberRemovedWithReason() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PROJECT_MEMBER_REMOVED,
                    Map.of(
                            "projectName", "Old Project",
                            "reason", "Project completed"
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.isHtml(), "Project member removed email should be HTML");
            assertTrue(message.subject().contains("📢"));
            assertTrue(message.subject().contains("Old Project"));
            assertTrue(message.body().contains("removed from a project"));
            assertTrue(message.body().contains("Project completed"));
            assertTrue(message.body().contains("<!DOCTYPE html>"));
        }

        @Test
        @DisplayName("Should render without reason when not provided")
        void shouldRenderWithoutReason() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PROJECT_MEMBER_REMOVED,
                    Map.of("projectName", "Project")
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertFalse(message.body().contains("Reason"));
        }
    }

    @Nested
    @DisplayName("PROJECT_DELETED Template Tests")
    class ProjectDeletedTemplateTests {

        @Test
        @DisplayName("Should render project deleted HTML email with all details")
        void shouldRenderProjectDeletedEmailWithAllDetails() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PROJECT_DELETED,
                    Map.of(
                            "projectName", "Important Project",
                            "memberCount", 5
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "Admin User");

            assertTrue(message.isHtml(), "Project deleted email should be HTML");
            assertTrue(message.subject().contains("⚠️"));
            assertTrue(message.subject().contains("Project Deleted"));
            assertTrue(message.subject().contains("Important Project"));
            assertTrue(message.body().contains("Important Project"));
            assertTrue(message.body().contains("Admin User"));
            assertTrue(message.body().contains("5 member(s)"));
            assertTrue(message.body().contains("deleted"));
            assertTrue(message.body().contains("<!DOCTYPE html>"));
        }

        @Test
        @DisplayName("Should render project deleted email without actor name")
        void shouldRenderProjectDeletedWithoutActorName() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PROJECT_DELETED,
                    Map.of("projectName", "Test Project")
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, null);

            assertTrue(message.body().contains("A project administrator"));
        }

        @Test
        @DisplayName("Should include consequences information")
        void shouldIncludeConsequencesInfo() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PROJECT_DELETED,
                    Map.of("projectName", "Deleted Project")
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.body().contains("tasks associated with this project have been removed"));
            assertTrue(message.body().contains("no longer have access"));
        }

        @Test
        @DisplayName("Should not show member count when zero")
        void shouldNotShowMemberCountWhenZero() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PROJECT_DELETED,
                    Map.of(
                            "projectName", "Empty Project",
                            "memberCount", 0
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertFalse(message.body().contains("Team Size"));
        }

        @Test
        @DisplayName("Should include recipient name in greeting")
        void shouldIncludeRecipientName() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PROJECT_DELETED,
                    Map.of("projectName", "Project")
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.body().contains("John Doe"));
        }

        @Test
        @DisplayName("Should escape HTML special characters in project deleted template")
        void shouldEscapeHtmlSpecialCharactersInProjectDeleted() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PROJECT_DELETED,
                    Map.of("projectName", "Project <script>xss</script>")
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "Attacker <script>");

            assertTrue(message.body().contains("&lt;script&gt;"));
            assertFalse(message.body().contains("<script>xss"));
        }
    }

    @Nested
    @DisplayName("Project Name Resolution Tests")
    class ProjectNameResolutionTests {

        @Test
        @DisplayName("Should use project name from attributes when available")
        void shouldUseProjectNameFromAttributes() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.TASK_ASSIGNED,
                    Map.of(
                            "taskName", "Task",
                            "projectName", "Attribute Project"
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.body().contains("Attribute Project"));
            verify(projectClient, never()).getProjectName(anyLong());
        }

        @Test
        @DisplayName("Should resolve project name via gRPC when not in attributes")
        void shouldResolveProjectNameViaGrpc() {
            NotificationEventV1 event = createEventWithEntities(
                    NotificationType.TASK_ASSIGNED,
                    Map.of("taskName", "Task"),
                    10L // projectId
            );
            when(projectClient.getProjectName(10L)).thenReturn("gRPC Project");

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.body().contains("gRPC Project"));
            verify(projectClient).getProjectName(10L);
        }

        @Test
        @DisplayName("Should use Unknown Project when project name cannot be resolved")
        void shouldUseUnknownProjectWhenCannotResolve() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.TASK_ASSIGNED,
                    Map.of("taskName", "Task")
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.body().contains("Unknown Project"));
        }
    }

    @Nested
    @DisplayName("Null Safety Tests")
    class NullSafetyTests {

        @Test
        @DisplayName("Should handle null attributes map")
        void shouldHandleNullAttributes() {
            NotificationEventV1 event = new NotificationEventV1(
                    1, eventId, NotificationType.TASK_ASSIGNED, Instant.now(),
                    new NotificationEventV1.Producer("task-service", "1.0.0"),
                    null, UUID.randomUUID().toString(),
                    new NotificationEventV1.Audience(List.of()),
                    null, null, null  // null attributes
            );

            assertDoesNotThrow(() -> templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, ""));
        }

        @Test
        @DisplayName("Should handle blank attribute values")
        void shouldHandleBlankAttributeValues() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.TASK_ASSIGNED,
                    Map.of(
                            "taskName", "   ",  // blank
                            "taskDescription", ""  // empty
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            // Should use default "Unnamed Task" when taskName is blank
            assertTrue(message.subject().contains("Unnamed Task"));
        }
    }

    @Nested
    @DisplayName("PASSWORD_RESET Template Tests")
    class PasswordResetTemplateTests {

        @Test
        @DisplayName("Should render password reset HTML email with all attributes")
        void shouldRenderPasswordResetEmail() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PASSWORD_RESET,
                    Map.of(
                            "userName", "John Doe",
                            "resetLink", "http://localhost:5173/reset-password?token=abc123",
                            "resetToken", "abc123",
                            "userEmail", "john@example.com",
                            "expirationMinutes", 30
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, null);

            assertEquals(NotificationEventV1.Channel.EMAIL, message.channel());
            assertTrue(message.isHtml(), "Password reset email should be HTML");
            assertTrue(message.subject().contains("Reset Your Password"));
            assertTrue(message.body().contains("John Doe"));
            assertTrue(message.body().contains("http://localhost:5173/reset-password?token=abc123"));
            assertTrue(message.body().contains("30 minutes"));
            assertTrue(message.body().contains("<!DOCTYPE html>"));
            assertTrue(message.body().contains("Reset My Password"));
            assertTrue(message.body().contains("Security Tips"));
        }

        @Test
        @DisplayName("Should render password reset email with default values when attributes missing")
        void shouldRenderPasswordResetWithDefaultValues() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PASSWORD_RESET,
                    Map.of(
                            "resetLink", "http://localhost:3000/reset"
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, null);

            assertTrue(message.subject().contains("Reset Your Password"));
            assertTrue(message.body().contains("User")); // Default userName
            assertTrue(message.body().contains("30 minutes")); // Default expiration
        }

        @Test
        @DisplayName("Should escape HTML in reset link to prevent XSS")
        void shouldEscapeHtmlInResetLink() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PASSWORD_RESET,
                    Map.of(
                            "userName", "<script>alert('xss')</script>",
                            "resetLink", "http://example.com?param=<script>"
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, null);

            assertFalse(message.body().contains("<script>"));
            assertTrue(message.body().contains("&lt;script&gt;"));
        }

        @Test
        @DisplayName("Should include warning about link expiration")
        void shouldIncludeExpirationWarning() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PASSWORD_RESET,
                    Map.of(
                            "resetLink", "http://localhost:5173/reset",
                            "expirationMinutes", 15
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, null);

            assertTrue(message.body().contains("15 minutes"));
            assertTrue(message.body().contains("Important"));
        }

        @Test
        @DisplayName("Should include fallback link text")
        void shouldIncludeFallbackLinkText() {
            String resetLink = "http://localhost:5173/reset-password?token=test123";
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.PASSWORD_RESET,
                    Map.of("resetLink", resetLink)
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, null);

            // The link should appear twice: once in button, once as fallback text
            String body = message.body();
            int firstOccurrence = body.indexOf(resetLink);
            int secondOccurrence = body.indexOf(resetLink, firstOccurrence + 1);
            assertTrue(secondOccurrence > firstOccurrence, "Reset link should appear twice (button and fallback)");
        }
    }

    private NotificationEventV1 createEventWithAttributes(NotificationType type, Map<String, Object> attributes) {
        return new NotificationEventV1(
                1, eventId, type, Instant.now(),
                new NotificationEventV1.Producer("task-service", "1.0.0"),
                null, UUID.randomUUID().toString(),
                new NotificationEventV1.Audience(List.of(
                        new NotificationEventV1.Audience.UserIds(List.of(100L))
                )),
                null,  // null entities
                attributes,
                new NotificationEventV1.Delivery(
                        List.of(NotificationEventV1.Channel.EMAIL),
                        NotificationEventV1.Priority.NORMAL
                )
        );
    }

    private NotificationEventV1 createEventWithEntities(
            NotificationType type, Map<String, Object> attributes, Long projectId) {
        return new NotificationEventV1(
                1, eventId, type, Instant.now(),
                new NotificationEventV1.Producer("task-service", "1.0.0"),
                null, UUID.randomUUID().toString(),
                new NotificationEventV1.Audience(List.of(
                        new NotificationEventV1.Audience.UserIds(List.of(100L))
                )),
                new NotificationEventV1.Entities(1L, projectId, 50L, 100L),
                attributes,
                new NotificationEventV1.Delivery(
                        List.of(NotificationEventV1.Channel.EMAIL),
                        NotificationEventV1.Priority.NORMAL
                )
        );
    }
}
