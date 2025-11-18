package com.taskmanager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Embeddable
@AllArgsConstructor
@Getter
public class ProjectMemberId implements Serializable {

  @Column(name = "project_id")
  private Long projectId;

  @Column(name = "user_id")
  private Long userId;
}
