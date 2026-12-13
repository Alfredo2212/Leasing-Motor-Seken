package com.motokredit.pembukuan.persediaan.web.dto;

/** Status induk COA Persediaan untuk halaman transaksi (bukan layar Master). */
public record PersediaanIndukResponse(boolean kendaraanLengkap, boolean lainnyaLengkap) {}
