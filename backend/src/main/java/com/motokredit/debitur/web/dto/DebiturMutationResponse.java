package com.motokredit.debitur.web.dto;

public record DebiturMutationResponse(
    String message, DebiturResponse debitur, Long otorisasiRequestId) {

  public DebiturMutationResponse(String message, DebiturResponse debitur) {
    this(message, debitur, null);
  }
}
