package com.taskmanager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@AllArgsConstructor
@NoArgsConstructor
@Getter
public class ProjectMemberId implements Serializable {

  @Column(name = "user_id")
  private Long userId;

  @Column(name = "project_id")
  private Long projectId;

  /**
   * CRITICAL: Must override equals for composite key. JPA uses this to identify unique entities.
   * Without this, we'll get duplicate entries or lookup failures.
   */
  @Override
  public boolean equals(Object o) {
    // check reference equality
    if (this == o) return true;

    // check if o is null or different class
    if (o == null || getClass() != o.getClass()) return false;

    ProjectMemberId that = (ProjectMemberId) o;

    return userId.equals(that.userId) && projectId.equals(that.projectId);
  }

  /**
   * CRITICAL: Must override hashCode for composite key. Used in collections (Set, Map) and JPA
   * persistence context. Without this, entity caching and collections won't work properly.
   */
  @Override
  public int hashCode() {
    // generates a hash code based on userId and projectId
    return Objects.hash(userId, projectId);
  }
}
