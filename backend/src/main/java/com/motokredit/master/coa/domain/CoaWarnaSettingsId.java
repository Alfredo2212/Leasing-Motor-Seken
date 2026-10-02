package com.motokredit.master.coa.domain;

import java.io.Serializable;
import java.util.Objects;

public class CoaWarnaSettingsId implements Serializable {

  private String rootKode;
  private short level;

  public CoaWarnaSettingsId() {}

  public CoaWarnaSettingsId(String rootKode, short level) {
    this.rootKode = rootKode;
    this.level = level;
  }

  public String getRootKode() {
    return rootKode;
  }

  public void setRootKode(String rootKode) {
    this.rootKode = rootKode;
  }

  public short getLevel() {
    return level;
  }

  public void setLevel(short level) {
    this.level = level;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof CoaWarnaSettingsId that)) return false;
    return level == that.level && Objects.equals(rootKode, that.rootKode);
  }

  @Override
  public int hashCode() {
    return Objects.hash(rootKode, level);
  }
}
