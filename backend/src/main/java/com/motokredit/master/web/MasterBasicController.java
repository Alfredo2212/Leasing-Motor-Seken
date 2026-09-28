package com.motokredit.master.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.service.BankKasService;
import com.motokredit.master.service.ProdukService;
import com.motokredit.master.service.PusatService;
import com.motokredit.master.web.dto.BankKasMutationResponse;
import com.motokredit.master.web.dto.BankKasResponse;
import com.motokredit.master.web.dto.CreateBankKasRequest;
import com.motokredit.master.web.dto.CreateProdukRequest;
import com.motokredit.master.web.dto.ProdukMutationResponse;
import com.motokredit.master.web.dto.ProdukResponse;
import com.motokredit.master.web.dto.PusatMutationResponse;
import com.motokredit.master.web.dto.PusatResponse;
import com.motokredit.master.web.dto.UpdateBankKasRequest;
import com.motokredit.master.web.dto.UpdateProdukRequest;
import com.motokredit.master.web.dto.UpdatePusatRequest;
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

  private final PusatService pusatService;
  private final ProdukService produkService;
  private final BankKasService bankKasService;
  private final MenuAccessService menuAccessService;

  public MasterBasicController(
      PusatService pusatService,
      ProdukService produkService,
      BankKasService bankKasService,
      MenuAccessService menuAccessService) {
    this.pusatService = pusatService;
    this.produkService = produkService;
    this.bankKasService = bankKasService;
    this.menuAccessService = menuAccessService;
  }

  // --- Pusat ---

  @GetMapping("/pusat")
  public ResponseEntity<PusatResponse> getPusat(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PUSAT);
    return ResponseEntity.ok(pusatService.get());
  }

  @PutMapping("/pusat")
  public ResponseEntity<PusatMutationResponse> updatePusat(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdatePusatRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PUSAT);
    PusatResponse updated = pusatService.update(request);
    return ResponseEntity.ok(new PusatMutationResponse("Data pusat disimpan.", updated));
  }

  @PostMapping("/pusat")
  public void createPusat(@AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PUSAT);
    pusatService.rejectCreate();
  }

  // --- Produk ---

  @GetMapping("/produk")
  public ResponseEntity<List<ProdukResponse>> listProduk(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PRODUK);
    return ResponseEntity.ok(produkService.list());
  }

  @PostMapping("/produk")
  public ResponseEntity<ProdukMutationResponse> createProduk(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateProdukRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PRODUK);
    ProdukResponse created = produkService.create(request);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new ProdukMutationResponse("Produk berhasil ditambahkan.", created));
  }

  @PutMapping("/produk/{id}")
  public ResponseEntity<ProdukMutationResponse> updateProduk(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @Valid @RequestBody UpdateProdukRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PRODUK);
    ProdukResponse updated = produkService.update(id, request);
    return ResponseEntity.ok(new ProdukMutationResponse("Produk berhasil diubah.", updated));
  }

  // --- Bank & Kas ---

  @GetMapping("/bank-kas")
  public ResponseEntity<List<BankKasResponse>> listBankKas(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_BANK_KAS);
    return ResponseEntity.ok(bankKasService.list());
  }

  @PostMapping("/bank-kas")
  public ResponseEntity<BankKasMutationResponse> createBankKas(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateBankKasRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_BANK_KAS);
    BankKasResponse created = bankKasService.create(request);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new BankKasMutationResponse("Bank/kas berhasil ditambahkan.", created));
  }

  @PutMapping("/bank-kas/{id}")
  public ResponseEntity<BankKasMutationResponse> updateBankKas(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @Valid @RequestBody UpdateBankKasRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_BANK_KAS);
    BankKasResponse updated = bankKasService.update(id, request);
    return ResponseEntity.ok(new BankKasMutationResponse("Bank/kas berhasil diubah.", updated));
  }
}
