package com.motokredit.laporan.bdd.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.laporan.bdd.service.LaporanBddService;
import com.motokredit.laporan.bdd.web.dto.LaporanBddJadwalResponse;
import com.motokredit.laporan.bdd.web.dto.LaporanBddListResponse;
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
@RequestMapping("/api/laporan/bdd")
public class LaporanBddController {

  private final MenuAccessService menuAccessService;
  private final LaporanBddService laporanBddService;

  public LaporanBddController(
      MenuAccessService menuAccessService, LaporanBddService laporanBddService) {
    this.menuAccessService = menuAccessService;
    this.laporanBddService = laporanBddService;
  }

  /**
   * Layer 1: 1 baris = 1 dokumen BDD. Filter tanggal = {@code posisi} (tanggal_set &le; posisi).
   * Default posisi = tanggal sistem.
   *
   * <p>Query: {@code posisi} (opsional), {@code status} (opsional; blank = semua; filter as-of
   * AKTIF|SELESAI), {@code userId}, {@code q} (keterangan).
   *
   * <p>Clean cut: query param {@code from}/{@code to} tidak didukung (diabaikan Spring jika
   * masih dikirim FE lama).
   */
  @GetMapping
  public ResponseEntity<LaporanBddListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate posisi,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) Long userId,
      @RequestParam(required = false) String q) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_BDD);
    return ResponseEntity.ok(laporanBddService.list(posisi, status, userId, q));
  }

  /**
   * Jadwal amor tersimpan (urutan no_bulan) + ringkasan header untuk modal. 404 jika dokumen
   * tidak ada.
   */
  @GetMapping("/{id}/jadwal")
  public ResponseEntity<LaporanBddJadwalResponse> jadwal(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_BDD);
    return ResponseEntity.ok(laporanBddService.jadwal(id));
  }
}
