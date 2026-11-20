package com.motokredit.access.domain;

import java.io.Serializable;
import java.util.Objects;

public class UserLimitsId implements Serializable {

  private Long userId;
  private String kodeCabang;

  public UserLimitsId() {}

  public UserLimitsId(Long userId, String kodeCabang) {
    this.userId = userId;
    this.kodeCabang = kodeCabang;
  }

  public Long getUserId() {
    return userId;
  }

  public String getKodeCabang() {
    return kodeCabang;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof UserLimitsId that)) {
      return false;
    }
    return Objects.equals(userId, that.userId) && Objects.equals(kodeCabang, that.kodeCabang);
  }

  @Override
  public int hashCode() {
    return Objects.hash(userId, kodeCabang);
  }
}
