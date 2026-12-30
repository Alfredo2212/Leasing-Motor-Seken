package com.motokredit.suratpk.service;

import com.motokredit.suratpk.model.SuratPkMapping;

/** Isi paket add-on yang khusus untuk satu klien. */
public interface SuratPkPaket {

  SuratPkMapping mappingDefault();

  /** Isi workbook template Excel. */
  byte[] template();
}
