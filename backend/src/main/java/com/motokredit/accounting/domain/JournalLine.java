package com.motokredit.accounting.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "journal_lines")
public class JournalLine {

  public static final String SIDE_DEBET = "D";
  public static final String SIDE_KREDIT = "C";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "journal_entry_id", nullable = false)
  private Long journalEntryId;

  @Column(name = "line_no", nullable = false)
  private short lineNo;

  @Column(name = "coa_id", nullable = false)
  private Long coaId;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(nullable = false, length = 1)
  private String side;

  @Column(nullable = false, precision = 18, scale = 2)
  private BigDecimal nominal;

  @Column(name = "keterangan_sistem", length = 255)
  private String keteranganSistem;

  @Column(name = "keterangan_user", length = 1000)
  private String keteranganUser;

  /** Tag cabang baris jurnal (Cabang §2 no.21). Nullable sampai Gate A EOD (PHASE 12.3). */
  @Column(name = "kode_cabang", length = 3)
  private String kodeCabang;

  public Long getId() {
    return id;
  }

  public Long getJournalEntryId() {
    return journalEntryId;
  }

  public void setJournalEntryId(Long journalEntryId) {
    this.journalEntryId = journalEntryId;
  }

  public short getLineNo() {
    return lineNo;
  }

  public void setLineNo(short lineNo) {
    this.lineNo = lineNo;
  }

  public Long getCoaId() {
    return coaId;
  }

  public void setCoaId(Long coaId) {
    this.coaId = coaId;
  }

  public String getSide() {
    return side;
  }

  public void setSide(String side) {
    this.side = side;
  }

  public BigDecimal getNominal() {
    return nominal;
  }

  public void setNominal(BigDecimal nominal) {
    this.nominal = nominal;
  }

  public String getKeteranganSistem() {
    return keteranganSistem;
  }

  public void setKeteranganSistem(String keteranganSistem) {
    this.keteranganSistem = keteranganSistem;
  }

  public String getKeteranganUser() {
    return keteranganUser;
  }

  public void setKeteranganUser(String keteranganUser) {
    this.keteranganUser = keteranganUser;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }

  public void setKodeCabang(String kodeCabang) {
    this.kodeCabang = kodeCabang;
  }
}
