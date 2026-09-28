package com.motokredit.penomoran.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "penomoran_settings")
public class PenomoranSettings {

  @Id
  private Short id = 1;

  @Column(name = "kode_tengah_kontrak", nullable = false, length = 32)
  private String kodeTengahKontrak;

  @Column(name = "prefix_rekening", nullable = false, length = 32)
  private String prefixRekening;

  @Column(name = "kontrak_pernah_terbit", nullable = false)
  private boolean kontrakPernahTerbit = false;

  @Column(name = "rekening_pernah_terbit", nullable = false)
  private boolean rekeningPernahTerbit = false;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getId() {
    return id;
  }

  public String getKodeTengahKontrak() {
    return kodeTengahKontrak;
  }

  public void setKodeTengahKontrak(String kodeTengahKontrak) {
    this.kodeTengahKontrak = kodeTengahKontrak;
  }

  public String getPrefixRekening() {
    return prefixRekening;
  }

  public void setPrefixRekening(String prefixRekening) {
    this.prefixRekening = prefixRekening;
  }

  public boolean isKontrakPernahTerbit() {
    return kontrakPernahTerbit;
  }

  public void setKontrakPernahTerbit(boolean kontrakPernahTerbit) {
    this.kontrakPernahTerbit = kontrakPernahTerbit;
  }

  public boolean isRekeningPernahTerbit() {
    return rekeningPernahTerbit;
  }

  public void setRekeningPernahTerbit(boolean rekeningPernahTerbit) {
    this.rekeningPernahTerbit = rekeningPernahTerbit;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
