package com.motokredit.cabang.service;

import com.motokredit.accounting.repo.JournalLineRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Cek apakah sudah ada jurnal bertag {@code kode_cabang} (Cabang §1 no.17–18 kunci rename).
 * PHASE 12.2 — query {@code journal_lines}.
 */
@Component
public class CabangJurnalTagProbe {

  private final JournalLineRepository journalLineRepository;

  @Autowired
  public CabangJurnalTagProbe(JournalLineRepository journalLineRepository) {
    this.journalLineRepository = journalLineRepository;
  }

  /** Tes / stub tanpa Spring. */
  public CabangJurnalTagProbe() {
    this.journalLineRepository = null;
  }

  public boolean hasJurnalBertag(String kodeCabang) {
    if (kodeCabang == null || kodeCabang.isBlank() || journalLineRepository == null) {
      return false;
    }
    return journalLineRepository.existsByKodeCabang(kodeCabang.trim());
  }
}
