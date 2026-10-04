package com.motokredit.pembukuan.rincianaba.web.dto;

import java.util.List;

/** Tree Rincian ABA Deposito — mirror bentuk Tabungan. */
public record RincianAbaDepositoTreeResponse(
    Long parentCoaId,
    String parentCoaLabel,
    boolean parentConfigured,
    List<RincianAbaDepositoLeafResponse> leaves) {}
