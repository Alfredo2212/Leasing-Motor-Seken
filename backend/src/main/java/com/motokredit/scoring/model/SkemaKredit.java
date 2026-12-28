package com.motokredit.scoring.model;

public enum SkemaKredit {
  KTA("KTA"),
  NON_KTA("Non KTA");

  private final String label;

  SkemaKredit(String label) {
    this.label = label;
  }

  public String label() {
    return label;
  }
}
