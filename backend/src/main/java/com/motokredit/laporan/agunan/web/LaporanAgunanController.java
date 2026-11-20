package com.motokredit.laporan.agunan.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.common.web.ImageMediaTypes;
import com.motokredit.laporan.agunan.service.LaporanAgunanService;
import com.motokredit.laporan.agunan.web.dto.LaporanAgunanDetailResponse;
import com.motokredit.laporan.agunan.web.dto.LaporanAgunanListResponse;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/laporan/agunan")
public class LaporanAgunanController {

  private final MenuAccessService menuAccessService;
  private final LaporanScopeService laporanScopeService;
  private final LaporanAgunanService laporanAgunanService;

  public LaporanAgunanController(
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService,
      LaporanAgunanService laporanAgunanService) {
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
    this.laporanAgunanService = laporanAgunanService;
  }

  /**
   * Console Laporan Agunan. Hanya status COMPLETE; COMPLETE tanpa norek tetap tampil.
   *
   * <p>Query: {@code q} (nopol / norek / CIF / nama / merk / tipe / rangka / mesin), {@code cabang}
   * (001|000 — dimensi cabang kontrak §19.8).
   */
  @GetMapping
  public ResponseEntity<LaporanAgunanListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_AGUNAN);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(laporanAgunanService.list(q, filter, scope));
  }

  @GetMapping("/{id}")
  public ResponseEntity<LaporanAgunanDetailResponse> detail(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_AGUNAN);
    return ResponseEntity.ok(laporanAgunanService.detail(id));
  }

  @GetMapping("/{id}/foto/{fotoId}")
  public ResponseEntity<Resource> getFoto(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @PathVariable Long fotoId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_AGUNAN);
    Resource resource = laporanAgunanService.loadFotoResource(id, fotoId);
    String filename = laporanAgunanService.fotoOriginalFilename(id, fotoId);
    String storedPath = laporanAgunanService.fotoFilePath(id, fotoId);
    return ResponseEntity.ok()
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            "inline; filename=\"" + (filename != null ? filename : "foto") + "\"")
        .contentType(ImageMediaTypes.fromPathOrFilename(storedPath != null ? storedPath : filename))
        .body(resource);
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