package com.motokredit.transaksi.web.dto;

/** Satu pecahan + qty vault cabang. Dipakai service stok; UI menyusul di phase berikutnya. */
public record KasKasanahDenominasiQtyResponse(Long denominasiId, int nilai, int qty) {}
