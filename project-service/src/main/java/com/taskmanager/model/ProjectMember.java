package com.taskmanager.model;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "project_members")
@Getter
@Setter
@AllArgsConstructor
public class ProjectMember {

  // without this won't know how to handle composite key
  @EmbeddedId private ProjectMemberId id;

  @ManyToOne(fetch = FetchType.LAZY)
  @MapsId("projectId")
  @JoinColumn(name = "project_id")
  private Project project;

  /**
   * NOTE: No @ManyToOne to User entity because User is in different database. We store userId as
   * part of the composite key but treat it as a plain integer.
   */
  @Column(name = "added_at")
  @CreationTimestamp
  private LocalDateTime addedAt;

  public ProjectMember(Long userId, Project project) {
    this.id = new ProjectMemberId(userId, project.getId());
    this.project = project;
  }

  // Convenience getter
  public Long getUserId() {
    return id.getUserId();
  }

  public Long getProjectId() {
    return id.getProjectId();
  }
}
