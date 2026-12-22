package com.motokredit.transaksi.web.dto;

/** Satu aspek komplemen yang akan dikembalikan saat reverse: nilai sekarang → setelah reverse. */
public record TransaksiReversalKomplemenResponse(String aspek, String sebelum, String sesudah) {}
