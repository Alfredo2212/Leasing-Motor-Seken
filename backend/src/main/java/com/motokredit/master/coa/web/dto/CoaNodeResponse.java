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
    /** Leaf: jurnal boleh diposting meski saldo akun 0 / tidak cukup. */
    boolean transaksiSaldoNol,
    boolean rak,
    String rakKodeCabang,
    /** Singleton leaf Kas Khasanah (DB: is_khasanah). */
    boolean khasanah,
    /** True jika centang Khasanah leaf ini terkunci karena sudah pernah dijurnal. */
    boolean khasanahLocked,
    boolean usedFlag,
    boolean aktif) {}
