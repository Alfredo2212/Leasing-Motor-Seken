package com.motokredit.laporan.bdd.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.laporan.bdd.service.LaporanBddService;
import com.motokredit.laporan.bdd.web.dto.LaporanBddJadwalResponse;
import com.motokredit.laporan.bdd.web.dto.LaporanBddListResponse;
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
@RequestMapping("/api/laporan/bdd")
public class LaporanBddController {

  private final MenuAccessService menuAccessService;
  private final LaporanScopeService laporanScopeService;
  private final LaporanBddService laporanBddService;

  public LaporanBddController(
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService,
      LaporanBddService laporanBddService) {
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
    this.laporanBddService = laporanBddService;
  }

  /**
   * Layer 1: 1 baris = 1 dokumen BDD. Filter tanggal = {@code posisi} (tanggal_set &le; posisi).
   * Default posisi = tanggal sistem.
   *
   * <p>Query: {@code posisi} (opsional), {@code status} (opsional; blank = semua; filter as-of
   * AKTIF|SELESAI), {@code userId}, {@code q} (keterangan), {@code cabang} (001|000).
   */
  @GetMapping
  public ResponseEntity<LaporanBddListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate posisi,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) Long userId,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_BDD);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(
        laporanBddService.list(posisi, status, userId, q, filter, scope));
  }

  /**
   * Jadwal amor tersimpan (urutan no_bulan) + ringkasan header untuk modal. 404 jika dokumen
   * tidak ada. Tanpa gate {@code cabang=} (§19.6).
   */
  @GetMapping("/{id}/jadwal")
  public ResponseEntity<LaporanBddJadwalResponse> jadwal(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_BDD);
    return ResponseEntity.ok(laporanBddService.jadwal(id));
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