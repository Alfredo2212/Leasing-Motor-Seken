package com.motokredit.master.kredit.web.dto;

/**
 * Ketiga field boleh null (draft Master Kredit). Gate dropping/EOD wajib lengkap.
 */
public record UpdateMasterKreditPpkaRequest(
    Long coaAsetPencadanganId,
    Long coaBebanPencadanganId,
    Long coaPendapatanPemulihanId) {}
