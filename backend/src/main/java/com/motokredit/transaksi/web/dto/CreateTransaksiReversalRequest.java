package com.motokredit.transaksi.web.dto;

/**
 * Body POST unified reversal — lookup by {@code kode} transaksi sumber.
 * Overlimit: assigneeUserId + jalur (+ password jika MEJA).
 */
public record CreateTransaksiReversalRequest(
    String kode,
    String alasan,
    Long assigneeUserId,
    String jalur,
    String password) {}
