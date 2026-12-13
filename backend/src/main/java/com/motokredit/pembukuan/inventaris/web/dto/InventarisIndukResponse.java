package com.motokredit.pembukuan.inventaris.web.dto;

/** Status induk COA Inventaris untuk halaman transaksi (bukan layar Master). */
public record InventarisIndukResponse(boolean berwujudLengkap, boolean tidakBerwujudLengkap) {}
