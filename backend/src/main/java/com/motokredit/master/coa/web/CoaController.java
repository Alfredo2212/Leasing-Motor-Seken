package com.motokredit.master.coa.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.web.dto.MessageResponse;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.coa.web.dto.UpdateCoaRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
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
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_COA);
    return ResponseEntity.ok(coaService.listRoots());
  }

  @GetMapping("/coa/tree")
  public ResponseEntity<List<CoaNodeResponse>> tree(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_COA);
    return ResponseEntity.ok(coaService.listAll());
  }

  /** Leaf untuk dropdown mapping (Master COA / Master Kredit). */
  @GetMapping("/coa/leaves")
  public ResponseEntity<List<CoaNodeResponse>> leaves(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.MASTER_COA, MenuCodes.MASTER_KREDIT);
    return ResponseEntity.ok(coaService.listLeaves());
  }

  @PutMapping("/coa/{id}")
  public ResponseEntity<?> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @Valid @RequestBody UpdateCoaRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_COA);
    CoaNodeResponse updated = coaService.update(id, request);
    return ResponseEntity.ok(Map.of(
        "message", "COA berhasil diubah.",
        "coa", updated));
  }

  @DeleteMapping("/coa/{id}")
  public ResponseEntity<MessageResponse> delete(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_COA);
    coaService.delete(id);
    return ResponseEntity.ok(new MessageResponse("COA berhasil dihapus."));
  }

  /** Stub Master Teller — mapping penuh Module 6. */
  @GetMapping("/teller")
  public ResponseEntity<Map<String, String>> stubTeller(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_TELLER);
    return ResponseEntity.ok(Map.of(
        "message", "Segera dilengkapi di Module 6",
        "status", "STUB"));
  }

  /**
   * Stub Master Kredit jenis biaya — Pair 1/2 = Module 6.
   * Mapping PPKA 3 leaf sudah live di {@code /api/master/kredit/ppka}.
   */
  @GetMapping("/kredit-mapping")
  public ResponseEntity<Map<String, String>> stubKredit(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    return ResponseEntity.ok(Map.of(
        "message",
        "Jenis biaya Pair 1/2 = Module 6. Mapping PPKA: GET/PUT /api/master/kredit/ppka",
        "status", "PARTIAL"));
  }
}
