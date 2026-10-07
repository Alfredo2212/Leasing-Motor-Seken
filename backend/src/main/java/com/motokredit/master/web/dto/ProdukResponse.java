package com.motokredit.master.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProdukResponse(
    Long id,
    String kode,
    String nama,
    boolean aktif,
    String keterangan,
    Long pokokCoaDebitId,
    String pokokCoaDebitLabel,
    Long pokokCoaCreditId,
    String pokokCoaCreditLabel,
    Long bungaCoaDebitId,
    String bungaCoaDebitLabel,
    Long bungaCoaCreditId,
    String bungaCoaCreditLabel,
    Long dendaCoaDebitId,
    String dendaCoaDebitLabel,
    Long dendaCoaCreditId,
    String dendaCoaCreditLabel,
    String modeBungaPelunasan,
    String modePenaltyPelunasan,
    BigDecimal penaltyPctDefault,
    Long penaltyCoaDebitId,
    String penaltyCoaDebitLabel,
    Long penaltyCoaCreditId,
    String penaltyCoaCreditLabel,
    BigDecimal sukuBungaFlatDefault,
    boolean pokokCoaLengkap,
    boolean bungaCoaLengkap,
    boolean dendaCoaLengkap,
    boolean penaltyCoaLengkap,
    boolean pelunasanLengkap,
    List<ProdukBiayaItemResponse> biaya) {}
