package com.motokredit.collection.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.collection.service.CollectionKolekService;
import com.motokredit.collection.web.dto.KolekListResponse;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/collection/kolek")
public class CollectionKolekController {

  private final MenuAccessService menuAccessService;
  private final CollectionKolekService collectionKolekService;

  public CollectionKolekController(
      MenuAccessService menuAccessService, CollectionKolekService collectionKolekService) {
    this.menuAccessService = menuAccessService;
    this.collectionKolekService = collectionKolekService;
  }

  @GetMapping
  public ResponseEntity<KolekListResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate asOf,
      @RequestParam(required = false) Short kol,
      @RequestParam(required = false) Short kolCif,
      @RequestParam(required = false) Integer minHariTunggak) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.LAPORAN_ANGSURAN);
    return ResponseEntity.ok(collectionKolekService.list(asOf, kol, kolCif, minHariTunggak));
  }
}
