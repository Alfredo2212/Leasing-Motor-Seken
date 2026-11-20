package com.xentrix.edge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "edge_collector_pantau_settings")
public class EdgeCollectorPantauSettings {

  public static final short SINGLETON_ID = 1;

  @Id
  private Short id = SINGLETON_ID;

  @Column(name = "setoran_on", nullable = false)
  private boolean setoranOn = true;

  @Column(name = "npl_on", nullable = false)
  private boolean nplOn = true;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt = Instant.now();

  public boolean isSetoranOn() {
    return setoranOn;
  }

  public void setSetoranOn(boolean setoranOn) {
    this.setoranOn = setoranOn;
  }

  public boolean isNplOn() {
    return nplOn;
  }

  public void setNplOn(boolean nplOn) {
    this.nplOn = nplOn;
  }

  public void setUpdatedAt(Instant updatedAt) {
    this.updatedAt = updatedAt;
  }
}
