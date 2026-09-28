package com.motokredit.master.coa.web.dto;

/** Usulan kode anak berikutnya di bawah parent. */
public record SuggestChildKodeResponse(Long parentId, short childLevel, String suggestedKode) {}
