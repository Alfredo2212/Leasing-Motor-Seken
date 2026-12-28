package com.motokredit.scoring.domain;

import com.motokredit.scoring.model.ScoringParameterData;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Parameter Scoring global (singleton). Disalin ke tiap scoring saat dibuat. */
@Entity
@Table(name = "scoring_parameter")
public class ScoringParameter {

  public static final short SINGLETON_ID = 1;

  @Id
  @Column(name = "id")
  private Short id = SINGLETON_ID;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "data", nullable = false, columnDefinition = "jsonb")
  private ScoringParameterData data;

  @Column(name = "updated_by")
  private Long updatedBy;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getId() {
    return id;
  }

  public ScoringParameterData getData() {
    return data;
  }

  public void setData(ScoringParameterData data) {
    this.data = data;
  }

  public Long getUpdatedBy() {
    return updatedBy;
  }

  public void setUpdatedBy(Long updatedBy) {
    this.updatedBy = updatedBy;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
