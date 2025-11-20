package com.taskmanager.model;

import com.taskmanager.enums.TaskStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "tasks")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class Task {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column private String name;

  /**
   * override default VARCHAR(255) to avoid truncation or SQL errors, not required since I use
   * flyway and Hibernate = none
   */
  @Column(name = "content")
  private String content;

  /**
   * Store enum as string in DB, if EnumType is not specified, it stores it as ordinal Ordinal is
   * not preferred because if we change the order of enum values, it will mess up the data
   */
  @Enumerated(EnumType.STRING)
  @Column
  @Builder.Default // Default value for new tasks, otherwise it will be null
  private TaskStatus status = TaskStatus.TODO;

  @Column(name = "user_id")
  private Long userId;

  @Column(name = "project_id")
  private Long projectId;

  @CreationTimestamp
  @Column(name = "created_at", updatable = false)
  private LocalDateTime createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at")
  private LocalDateTime updatedAt;
}
