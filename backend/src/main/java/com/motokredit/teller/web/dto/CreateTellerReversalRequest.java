package com.motokredit.teller.web.dto;

/**
 * Body POST unified reversal — lookup by {@code kode} transaksi sumber.
 * Overlimit: assigneeUserId + jalur (+ password jika MEJA).
 */
public record CreateTellerReversalRequest(
    String kode,
    String alasan,
    Long assigneeUserId,
    String jalur,
    String password) {}
