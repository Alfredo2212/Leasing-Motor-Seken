package com.motokredit.master.parameter.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "peringatan_kredit_settings")
public class PeringatanKreditSettings {

  @Id
  private Short id = 1;

  @Column(name = "peringatan_agunan_ganda", nullable = false)
  private boolean peringatanAgunanGanda = true;

  @Column(name = "peringatan_kol_grup", nullable = false)
  private boolean peringatanKolGrup = true;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public Short getId() {
    return id;
  }

  public boolean isPeringatanAgunanGanda() {
    return peringatanAgunanGanda;
  }

  public void setPeringatanAgunanGanda(boolean peringatanAgunanGanda) {
    this.peringatanAgunanGanda = peringatanAgunanGanda;
  }

  public boolean isPeringatanKolGrup() {
    return peringatanKolGrup;
  }

  public void setPeringatanKolGrup(boolean peringatanKolGrup) {
    this.peringatanKolGrup = peringatanKolGrup;
  }

  public void touchUpdatedAt() {
    this.updatedAt = Instant.now();
  }
}
