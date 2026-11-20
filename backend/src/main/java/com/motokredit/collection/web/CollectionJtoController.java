package com.motokredit.collection.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.collection.service.CollectionJtoService;
import com.motokredit.collection.web.dto.JtoListResponse;
import com.motokredit.common.web.ApiException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/collection/jto")
public class CollectionJtoController {

  private final MenuAccessService menuAccessService;
  private final LaporanScopeService laporanScopeService;
  private final CollectionJtoService collectionJtoService;

  public CollectionJtoController(
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService,
      CollectionJtoService collectionJtoService) {
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
    this.collectionJtoService = collectionJtoService;
  }

  @GetMapping
  public ResponseEntity<JtoListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate asOf,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate tglFrom,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate tglTo,
      @RequestParam(required = false) Integer minHariTunggak,
      @RequestParam(required = false) Short kol,
      @RequestParam(required = false) Short kolCif,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_ANGSURAN);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(
        collectionJtoService.list(asOf, tglFrom, tglTo, minHariTunggak, kol, kolCif, filter, scope));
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