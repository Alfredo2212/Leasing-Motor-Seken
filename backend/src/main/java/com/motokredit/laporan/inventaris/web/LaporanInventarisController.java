package com.motokredit.laporan.inventaris.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.laporan.inventaris.service.LaporanInventarisService;
import com.motokredit.laporan.inventaris.web.dto.LaporanInventarisJadwalResponse;
import com.motokredit.laporan.inventaris.web.dto.LaporanInventarisListResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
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
  private final LaporanScopeService laporanScopeService;
  private final LaporanInventarisService laporanInventarisService;

  public LaporanInventarisController(
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService,
      LaporanInventarisService laporanInventarisService) {
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
    this.laporanInventarisService = laporanInventarisService;
  }

  /**
   * Layer 1: 1 baris = 1 dokumen Inventaris. Filter tanggal = {@code posisi} (tanggal_set &le;
   * posisi). Default posisi = tanggal sistem.
   *
   * <p>Query: {@code posisi} (opsional), {@code jenis} (BERWUJUD|TIDAK_BERWUJUD, wajib), {@code
   * status} (opsional; blank = semua; filter as-of), {@code userId}, {@code q}, {@code cabang}
   * (001|000 — dimensi home pembuat §17.3).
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
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_INVENTARIS);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(
        laporanInventarisService.list(posisi, to, jenis, status, userId, q, filter, scope));
  }

  /**
   * Jadwal amor tersimpan (urutan no_bulan) + ringkasan header untuk modal. 404 jika dokumen
   * tidak ada. Tidak memerlukan {@code cabang=} (§19.5).
   */
  @GetMapping("/{id}/jadwal")
  public ResponseEntity<LaporanInventarisJadwalResponse> jadwal(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_INVENTARIS);
    return ResponseEntity.ok(laporanInventarisService.jadwal(id));
  }

  private String resolveCabangFilter(UserAccount user, String cabang, List<String> scope) {
    if (cabang == null || cabang.isBlank()) {
      String def = laporanScopeService.defaultFilterCabang(user);
      return def != null ? def : scope.get(0);
    }
    String kode = cabang.trim();
    if (LaporanScopeService.KODE_KONSOL.equals(kode)) {
      if (!laporanScopeService.hasKonsol000(user)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Mode 000 tidak tersedia untuk scope Anda.");
      }
      return kode;
    }
    if (!scope.contains(kode)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Cabang " + kode + " di luar scope laporan.");
    }
    return kode;
  }
}