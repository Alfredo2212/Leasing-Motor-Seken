package com.motokredit.laporan.inventaris.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.laporan.inventaris.service.LaporanInventarisService;
import com.motokredit.laporan.inventaris.web.dto.LaporanInventarisJadwalResponse;
import com.motokredit.laporan.inventaris.web.dto.LaporanInventarisListResponse;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/laporan/inventaris")
public class LaporanInventarisController {

  private final MenuAccessService menuAccessService;
  private final LaporanInventarisService laporanInventarisService;

  public LaporanInventarisController(
      MenuAccessService menuAccessService, LaporanInventarisService laporanInventarisService) {
    this.menuAccessService = menuAccessService;
    this.laporanInventarisService = laporanInventarisService;
  }

  /**
   * Layer 1: 1 baris = 1 dokumen Inventaris. Filter tanggal = {@code posisi} (tanggal_set &le;
   * posisi). Default posisi = tanggal sistem.
   *
   * <p>Query: {@code posisi} (opsional), {@code jenis} (BERWUJUD|TIDAK_BERWUJUD, wajib), {@code
   * status} (opsional; blank = semua; filter as-of), {@code userId}, {@code q}.
   *
   * <p>Deprecated bridge (hingga FE Phase 3): jika {@code posisi} kosong dan {@code to} diisi,
   * {@code posisi = to}. Query param {@code from} (jika masih dikirim) diabaikan.
   */
  @GetMapping
  public ResponseEntity<LaporanInventarisListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate posisi,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam String jenis,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) Long userId,
      @RequestParam(required = false) String q) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_INVENTARIS);
    // Query param "from" (jika masih dikirim FE lama) diabaikan Spring secara default.
    return ResponseEntity.ok(
        laporanInventarisService.list(posisi, to, jenis, status, userId, q));
  }

  /**
   * Jadwal amor tersimpan (urutan no_bulan) + ringkasan header untuk modal. 404 jika dokumen
   * tidak ada.
   */
  @GetMapping("/{id}/jadwal")
  public ResponseEntity<LaporanInventarisJadwalResponse> jadwal(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_INVENTARIS);
    return ResponseEntity.ok(laporanInventarisService.jadwal(id));
  }
}
