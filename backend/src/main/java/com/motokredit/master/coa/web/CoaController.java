package com.motokredit.master.coa.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.web.dto.MessageResponse;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.coa.web.dto.CreateCoaRequest;
import com.motokredit.master.coa.web.dto.SuggestChildKodeResponse;
import com.motokredit.master.coa.web.dto.UpdateCoaRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master")
public class CoaController {

  private final CoaService coaService;
  private final MenuAccessService menuAccessService;

  public CoaController(CoaService coaService, MenuAccessService menuAccessService) {
    this.coaService = coaService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/coa")
  public ResponseEntity<List<CoaNodeResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    return ResponseEntity.ok(coaService.listRoots());
  }

  @GetMapping("/coa/tree")
  public ResponseEntity<List<CoaNodeResponse>> tree(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    return ResponseEntity.ok(coaService.listAll());
  }

  /** Leaf level 5 untuk dropdown mapping (Master Pembukuan / Kredit / Transaksi). */
  @GetMapping("/coa/leaves")
  public ResponseEntity<List<CoaNodeResponse>> leaves(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireAnyMenu(
        principal.getUser(),
        MenuCodes.MASTER_PEMBUKUAN,
        MenuCodes.MASTER_KREDIT,
        MenuCodes.MASTER_TRANSAKSI,
        MenuCodes.TRANSAKSI_LEDGER_LOKAL);
    return ResponseEntity.ok(coaService.listLeaves());
  }

  /** Induk L4 untuk mapping transfer (bapak bank) di Master Transaksi (legacy). */
  @GetMapping("/coa/parents-l4")
  public ResponseEntity<List<CoaNodeResponse>> parentsL4(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireAnyMenu(
        principal.getUser(),
        MenuCodes.MASTER_PEMBUKUAN,
        MenuCodes.MASTER_KREDIT,
        MenuCodes.MASTER_TRANSAKSI);
    return ResponseEntity.ok(coaService.listLevel4Parents());
  }

  /** Induk L2–L4 aktif untuk mapping Non Tunai (bapak bank) di Master Transaksi. */
  @GetMapping("/coa/parents-l2-l4")
  public ResponseEntity<List<CoaNodeResponse>> parentsL2L4(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireAnyMenu(
        principal.getUser(),
        MenuCodes.MASTER_PEMBUKUAN,
        MenuCodes.MASTER_KREDIT,
        MenuCodes.MASTER_TRANSAKSI);
    return ResponseEntity.ok(coaService.listHeaderParentsL2toL4());
  }

  /** Anak aktif di bawah induk — dropdown bank di transaksi transfer. */
  @GetMapping("/coa/{id}/children")
  public ResponseEntity<List<CoaNodeResponse>> children(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireAnyMenu(
        principal.getUser(),
        MenuCodes.MASTER_PEMBUKUAN,
        MenuCodes.MASTER_KREDIT,
        MenuCodes.MASTER_TRANSAKSI,
        MenuCodes.TRANSAKSI_SETORAN);
    return ResponseEntity.ok(coaService.listChildren(id));
  }

  @GetMapping("/coa/{id}/suggest-child")
  public ResponseEntity<SuggestChildKodeResponse> suggestChild(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    return ResponseEntity.ok(coaService.suggestChildKode(id));
  }

  @PostMapping("/coa")
  public ResponseEntity<?> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateCoaRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    CoaNodeResponse created = coaService.create(request);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(Map.of("message", "COA berhasil ditambahkan.", "coa", created));
  }

  @PutMapping("/coa/{id}")
  public ResponseEntity<?> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @Valid @RequestBody UpdateCoaRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    CoaNodeResponse updated = coaService.update(id, request);
    return ResponseEntity.ok(Map.of("message", "COA berhasil diubah.", "coa", updated));
  }

  @DeleteMapping("/coa/{id}")
  public ResponseEntity<MessageResponse> delete(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PEMBUKUAN);
    coaService.delete(id);
    return ResponseEntity.ok(new MessageResponse("COA berhasil dihapus."));
  }

  /**
   * Alias kompatibilitas — jenis biaya live di {@code /api/master/kredit/jenis-biaya}.
   */
  @GetMapping("/kredit-mapping")
  public ResponseEntity<Map<String, String>> stubKredit(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    return ResponseEntity.ok(
        Map.of(
            "message",
            "Jenis biaya Pair 1/2: GET/POST/PUT/DELETE /api/master/kredit/jenis-biaya. Mapping PPKA: GET/PUT /api/master/parameter/kolektibilitas/ppka",
            "status",
            "OK"));
  }
}
