package com.motokredit.master.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.service.ProdukService;
import com.motokredit.master.web.dto.CreateProdukRequest;
import com.motokredit.master.web.dto.ProdukMutationResponse;
import com.motokredit.master.web.dto.ProdukResponse;
import com.motokredit.master.web.dto.UpdateProdukPelunasanRequest;
import com.motokredit.master.web.dto.UpdateProdukRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master")
public class MasterBasicController {

  private final ProdukService produkService;
  private final MenuAccessService menuAccessService;

  public MasterBasicController(
      ProdukService produkService, MenuAccessService menuAccessService) {
    this.produkService = produkService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/produk")
  public ResponseEntity<List<ProdukResponse>> listProduk(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.MASTER_KREDIT, MenuCodes.KREDIT);
    return ResponseEntity.ok(produkService.list());
  }

  @GetMapping("/produk/{id}")
  public ResponseEntity<ProdukResponse> getProduk(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.MASTER_KREDIT, MenuCodes.KREDIT);
    return ResponseEntity.ok(produkService.get(id));
  }

  @PostMapping("/produk")
  public ResponseEntity<ProdukMutationResponse> createProduk(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateProdukRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    ProdukResponse created = produkService.create(request);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new ProdukMutationResponse("Produk berhasil ditambahkan.", created));
  }

  @PutMapping("/produk/{id}")
  public ResponseEntity<ProdukMutationResponse> updateProduk(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @Valid @RequestBody UpdateProdukRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    ProdukResponse updated = produkService.update(id, request);
    return ResponseEntity.ok(new ProdukMutationResponse("Produk berhasil diubah.", updated));
  }

  @PutMapping("/produk/{id}/pelunasan")
  public ResponseEntity<ProdukMutationResponse> updateProdukPelunasan(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @Valid @RequestBody UpdateProdukPelunasanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    ProdukResponse updated = produkService.updatePelunasan(id, request);
    return ResponseEntity.ok(
        new ProdukMutationResponse("Pengaturan pelunasan produk disimpan.", updated));
  }
}
