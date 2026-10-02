package com.motokredit.transaksi.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "transaksi_ledger_lokal_lines")
public class TransaksiLedgerLokalLine {

  public static final String SIDE_DEBET = "D";
  public static final String SIDE_KREDIT = "C";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "ledger_id", nullable = false)
  private Long ledgerId;

  @Column(name = "line_no", nullable = false)
  private int lineNo;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(nullable = false, length = 1)
  private String side;

  @Column(name = "coa_id", nullable = false)
  private Long coaId;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal nominal;

  @Column(nullable = false, length = 1000)
  private String keterangan;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt = Instant.now();

  public Long getId() {
    return id;
  }

  public Long getLedgerId() {
    return ledgerId;
  }

  public void setLedgerId(Long ledgerId) {
    this.ledgerId = ledgerId;
  }

  public int getLineNo() {
    return lineNo;
  }

  public void setLineNo(int lineNo) {
    this.lineNo = lineNo;
  }

  public String getSide() {
    return side;
  }

  public void setSide(String side) {
    this.side = side;
  }

  public Long getCoaId() {
    return coaId;
  }

  public void setCoaId(Long coaId) {
    this.coaId = coaId;
  }

  public BigDecimal getNominal() {
    return nominal;
  }

  public void setNominal(BigDecimal nominal) {
    this.nominal = nominal;
  }

  public String getKeterangan() {
    return keterangan;
  }

  public void setKeterangan(String keterangan) {
    this.keterangan = keterangan;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
