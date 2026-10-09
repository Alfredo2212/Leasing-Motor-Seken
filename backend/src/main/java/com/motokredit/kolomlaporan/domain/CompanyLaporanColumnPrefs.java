package com.motokredit.kolomlaporan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "company_laporan_column_prefs")
public class CompanyLaporanColumnPrefs {

  @Id
  @Column(name = "report_key", length = 64, nullable = false)
  private String reportKey;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "columns_json", nullable = false, columnDefinition = "jsonb")
  private List<ColumnPrefItem> columns = new ArrayList<>();

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public String getReportKey() {
    return reportKey;
  }

  public void setReportKey(String reportKey) {
    this.reportKey = reportKey;
  }

  public List<ColumnPrefItem> getColumns() {
    return columns;
  }

  public void setColumns(List<ColumnPrefItem> columns) {
    this.columns = columns != null ? columns : new ArrayList<>();
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
