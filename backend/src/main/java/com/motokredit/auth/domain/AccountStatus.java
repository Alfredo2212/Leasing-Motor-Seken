package com.motokredit.auth.domain;

public enum AccountStatus {
  ACTIVE,
  INACTIVE,
  LOCKED;

  public static AccountStatus fromString(String value) {
    if (value == null || value.isBlank()) {
      return ACTIVE;
    }
    return AccountStatus.valueOf(value.trim().toUpperCase());
  }
}
