package com.motokredit.license;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.license.service.FactoryWipeService;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Tes daftar CLEAR/PRESERVE tanpa Mockito (JDK agent-safe). PHASE 18.3. */
class FactoryWipeClearTablesTest {

  @Test
  void clearTablesDoNotIncludePreservedCabangRakCatalogs() {
    Set<String> clear = new HashSet<>(FactoryWipeService.CLEAR_TABLES);
    for (String preserved : FactoryWipeService.PRESERVE_CABANG_RAK_TABLES) {
      assertFalse(clear.contains(preserved), () -> "jangan truncate " + preserved);
    }
    assertFalse(clear.contains("users"));
    assertFalse(clear.contains("license_state"));
    assertFalse(clear.contains("chart_of_accounts"));
    assertTrue(clear.contains("journal_entries"));
    assertTrue(clear.contains("transaksi_persediaan"));
    assertTrue(clear.contains("transaksi_persediaan_foto"));
    // FK ke debitur / otorisasi_requests — wajib ikut TRUNCATE (unlock CORE 500 jika absen)
    assertTrue(clear.contains("denah_lokasi_titik"));
    assertTrue(clear.contains("otorisasi_edge_sync"));
  }
}
