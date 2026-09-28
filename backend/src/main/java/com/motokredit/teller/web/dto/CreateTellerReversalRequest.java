package com.motokredit.teller.web.dto;

/**
 * Body POST reverse. Overlimit: assigneeUserId + jalur (+ password jika MEJA).
 */
public record CreateTellerReversalRequest(
    Long depositId,
    String alasan,
    Long assigneeUserId,
    String jalur,
    String password) {}
