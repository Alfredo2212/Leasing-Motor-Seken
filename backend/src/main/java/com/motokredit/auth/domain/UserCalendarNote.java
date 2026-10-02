package com.motokredit.auth.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
    name = "user_calendar_notes",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_user_calendar_notes_user_date",
        columnNames = {"user_id", "note_date"}))
public class UserCalendarNote {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "note_date", nullable = false)
  private LocalDate noteDate;

  @Column(name = "content", nullable = false, columnDefinition = "TEXT")
  private String content = "";

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  protected UserCalendarNote() {
  }

  public UserCalendarNote(Long userId, LocalDate noteDate) {
    this.userId = userId;
    this.noteDate = noteDate;
  }

  public Long getId() {
    return id;
  }

  public Long getUserId() {
    return userId;
  }

  public LocalDate getNoteDate() {
    return noteDate;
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
