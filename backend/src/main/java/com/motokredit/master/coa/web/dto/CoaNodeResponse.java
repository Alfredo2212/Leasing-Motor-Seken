package com.motokredit.master.coa.web.dto;

public record CoaNodeResponse(
    Long id,
    String kode,
    String nama,
    String keterangan,
    short level,
    Long parentId,
    boolean rootLocked,
    boolean amortisasi,
    boolean coaLabaRugi,
    boolean coaLabaRugiTahunLalu,
    boolean rak,
    String rakKodeCabang,
    boolean usedFlag,
    boolean aktif) {}
