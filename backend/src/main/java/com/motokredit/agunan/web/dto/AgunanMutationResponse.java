package com.motokredit.agunan.web.dto;

public record AgunanMutationResponse(
    String message, AgunanResponse data, Long otorisasiRequestId) {

  public AgunanMutationResponse(String message, AgunanResponse data) {
    this(message, data, null);
  }
}
