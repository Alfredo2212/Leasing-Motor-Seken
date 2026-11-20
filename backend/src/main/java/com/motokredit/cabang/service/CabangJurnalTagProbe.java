package com.motokredit.cabang.service;

import org.springframework.stereotype.Component;

/**
 * Cek apakah sudah ada jurnal bertag {@code kode_cabang}. PHASE 12.2 akan mengisi query ke {@code
 * journal_lines}; sementara selalu {@code false} agar rename masih boleh.
 */
@Component
public class CabangJurnalTagProbe {

  public boolean hasJurnalBertag(String kodeCabang) {
    return false;
  }
}
