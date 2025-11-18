package com.taskmanager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "projects")
@Getter
@Setter
@NoArgsConstructor
public class Project {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "name")
  private String name;

  @Column(name = "description")
  private String description;

  @Column(name = "owner_id")
  private Long ownerId;

  @Column(name = "created_at", updatable = false)
  @CreationTimestamp
  private LocalDateTime createdAt;

  @Column(name = "updated_at")
  @UpdateTimestamp
  private LocalDateTime updatedAt;

  /**
   * Initialize to avoid null pointer issues used hashset to prevent duplicate members since we
   * override equals and hashcode in ProjectMemberId, which are used by HashSet to determine
   * uniqueness.
   */
  @OneToMany(mappedBy = "project", orphanRemoval = true)
  private Set<ProjectMember> members = new HashSet<>();

  public Project(String name, String description, Long ownerId) {
    this.name = name;
    this.description = description;
    this.ownerId = ownerId;
  }

  public void addMember(Long userId) {
    ProjectMember member = new ProjectMember(userId, this);
    this.members.add(member);
  }

  public void removeMember(Long userId) {
    this.members.stream()
        .filter(member -> member.getUserId().equals(userId))
        .findFirst()
        .ifPresent(member -> this.members.remove(member));
  }
}
