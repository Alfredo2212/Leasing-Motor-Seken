package com.motokredit.auth.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "user_sticky_notes")
public class UserStickyNote {

  @Id
  @Column(name = "user_id")
  private Long userId;

  @Column(name = "content", nullable = false, columnDefinition = "TEXT")
  private String content = "";

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  protected UserStickyNote() {
  }

  public UserStickyNote(Long userId) {
    this.userId = userId;
  }

  public Long getUserId() {
    return userId;
  }

  public String getContent() {
    return content;
  }

  public void setContent(String content) {
    this.content = content == null ? "" : content;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
