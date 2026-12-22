package com.motokredit.transaksi.web.dto;

/**
 * Body POST unified reversal — lookup by {@code kode} transaksi sumber.
 * Jenis non-teller: {@code jenis} + {@code identifier}. Overlimit: assigneeUserId + jalur (+
 * password jika MEJA).
 */
public record CreateTransaksiReversalRequest(
    String kode,
    String alasan,
    Long assigneeUserId,
    String jalur,
    String password,
    String jenis,
    String identifier) {

  public CreateTransaksiReversalRequest(
      String kode, String alasan, Long assigneeUserId, String jalur, String password) {
    this(kode, alasan, assigneeUserId, jalur, password, null, null);
  }
}
