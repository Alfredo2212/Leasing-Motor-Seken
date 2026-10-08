package com.motokredit.collection.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.collection.service.CollectionJtoService;
import com.motokredit.collection.web.dto.JtoListResponse;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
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
  private final CollectionJtoService collectionJtoService;

  public CollectionJtoController(
      MenuAccessService menuAccessService, CollectionJtoService collectionJtoService) {
    this.menuAccessService = menuAccessService;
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
      @RequestParam(required = false) Short kolCif) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_ANGSURAN);
    return ResponseEntity.ok(
        collectionJtoService.list(asOf, tglFrom, tglTo, minHariTunggak, kol, kolCif));
  }
}
