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
                new TaskCompletedTemplate(),
                new TaskStatusUpdatedTemplate(),
                new TaskUpdatedTemplate(),
                new ProjectMemberAddedTemplate(),
                new ProjectMemberRemovedTemplate(),
                new ProjectDeletedTemplate()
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
    @DisplayName("TASK_COMPLETED Template Tests")
    class TaskCompletedTemplateTests {

        @Test
        @DisplayName("Should render task completed email")
        void shouldRenderTaskCompletedEmail() {
            NotificationEventV1 event = createEventWithAttributes(
                    NotificationType.TASK_COMPLETED,
                    Map.of(
                            "taskName", "Code Review",
                            "projectName", "Backend API"
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "");

            assertTrue(message.subject().contains("✅"));
            assertTrue(message.subject().contains("Code Review"));
            assertTrue(message.body().contains("completed"));
            assertTrue(message.body().contains("Backend API"));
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
                            "newStatus", "COMPLETED"
                    )
            );

            NotificationMessage message = templateService.render(
                    event, NotificationEventV1.Channel.EMAIL, recipient, "Developer User");

            assertTrue(message.isHtml(), "Task status updated email should be HTML");
            assertTrue(message.subject().contains("🔄"));
            assertTrue(message.subject().contains("Bug Fix"));
            assertTrue(message.body().contains("IN_PROGRESS"));
            assertTrue(message.body().contains("COMPLETED"));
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
            assertTrue(message.subject().contains("✏️"));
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
