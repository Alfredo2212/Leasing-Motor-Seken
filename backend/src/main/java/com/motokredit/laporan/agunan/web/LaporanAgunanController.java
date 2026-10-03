package com.motokredit.laporan.agunan.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ImageMediaTypes;
import com.motokredit.laporan.agunan.service.LaporanAgunanService;
import com.motokredit.laporan.agunan.web.dto.LaporanAgunanDetailResponse;
import com.motokredit.laporan.agunan.web.dto.LaporanAgunanListResponse;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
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
  private final LaporanAgunanService laporanAgunanService;

  public LaporanAgunanController(
      MenuAccessService menuAccessService, LaporanAgunanService laporanAgunanService) {
    this.menuAccessService = menuAccessService;
    this.laporanAgunanService = laporanAgunanService;
  }

  /**
   * Console Laporan Agunan. Hanya status COMPLETE; COMPLETE tanpa norek tetap tampil.
   *
   * <p>Query: {@code q} (nopol / norek / CIF / nama / merk / tipe / rangka / mesin).
   */
  @GetMapping
  public ResponseEntity<LaporanAgunanListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_AGUNAN);
    return ResponseEntity.ok(laporanAgunanService.list(q));
  }

  /**
   * Detail read-only agunan COMPLETE (field agunan + norek ringkas + metadata foto). DRAFT /
   * tidak ada → 404.
   */
  @GetMapping("/{id}")
  public ResponseEntity<LaporanAgunanDetailResponse> detail(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_AGUNAN);
    return ResponseEntity.ok(laporanAgunanService.detail(id));
  }

  /**
   * Binary foto agunan COMPLETE untuk user ber-menu Laporan Agunan (Opsi B — jalur laporan
   * terpisah dari CRUD Agunan).
   */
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
}
