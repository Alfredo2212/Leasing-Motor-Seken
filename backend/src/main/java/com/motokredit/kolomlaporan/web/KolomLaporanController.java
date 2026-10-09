package com.motokredit.kolomlaporan.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.kolomlaporan.service.KolomLaporanService;
import com.motokredit.kolomlaporan.web.dto.AllKolomLaporanPrefsResponse;
import com.motokredit.kolomlaporan.web.dto.KolomLaporanMutationResponse;
import com.motokredit.kolomlaporan.web.dto.ReportColumnPrefsDto;
import com.motokredit.kolomlaporan.web.dto.UpdateKolomLaporanRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/setting/kolom-laporan")
public class KolomLaporanController {

  private final KolomLaporanService kolomLaporanService;
  private final MenuAccessService menuAccessService;

  public KolomLaporanController(
      KolomLaporanService kolomLaporanService, MenuAccessService menuAccessService) {
    this.kolomLaporanService = kolomLaporanService;
    this.menuAccessService = menuAccessService;
  }

  /** Baca: semua user terautentikasi (halaman laporan butuh prefs). */
  @GetMapping
  public ResponseEntity<AllKolomLaporanPrefsResponse> getAll(
      @AuthenticationPrincipal AppUserDetails principal) {
    requireAuthenticated(principal);
    return ResponseEntity.ok(kolomLaporanService.getAll());
  }

  @GetMapping("/{reportKey}")
  public ResponseEntity<ReportColumnPrefsDto> getOne(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable String reportKey) {
    requireAuthenticated(principal);
    return ResponseEntity.ok(kolomLaporanService.getOne(reportKey));
  }

  @PutMapping("/{reportKey}")
  public ResponseEntity<KolomLaporanMutationResponse> save(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable String reportKey,
      @Valid @RequestBody UpdateKolomLaporanRequest request) {
    requireMutate(principal);
    ReportColumnPrefsDto updated = kolomLaporanService.save(reportKey, request);
    return ResponseEntity.ok(
        new KolomLaporanMutationResponse("Pengaturan kolom laporan disimpan.", updated));
  }

  @DeleteMapping("/{reportKey}")
  public ResponseEntity<KolomLaporanMutationResponse> reset(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable String reportKey) {
    requireMutate(principal);
    kolomLaporanService.reset(reportKey);
    return ResponseEntity.ok(
        new KolomLaporanMutationResponse(
            "Pengaturan kolom laporan dikembalikan ke default.",
            new ReportColumnPrefsDto(reportKey, List.of())));
  }

  private void requireAuthenticated(AppUserDetails principal) {
    if (principal == null || principal.getUser() == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Belum login atau sesi berakhir");
    }
  }

  private void requireMutate(AppUserDetails principal) {
    requireAuthenticated(principal);
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.SETTING_KOLOM_LAPORAN);
  }
}
