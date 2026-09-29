package com.motokredit.master.parameter.web.dto;

/**
 * Ketiga field boleh null (draft). Gate dropping/EOD wajib lengkap.
 */
public record UpdateKolektibilitasPpkaRequest(
    Long coaAsetPencadanganId,
    Long coaBebanPencadanganId,
    Long coaPendapatanPemulihanId) {}
