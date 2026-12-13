package com.motokredit.pembukuan.bdd.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.pembukuan.amor.web.dto.AmorFlatPreviewResponse;
import com.motokredit.pembukuan.bdd.service.TransaksiBddService;
import com.motokredit.pembukuan.bdd.web.dto.BddIndukResponse;
import com.motokredit.pembukuan.bdd.web.dto.BddMutationResponse;
import com.motokredit.pembukuan.bdd.web.dto.BddPreviewRequest;
import com.motokredit.pembukuan.bdd.web.dto.CreateBddRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pembukuan/bdd")
public class TransaksiBddController {

  private final TransaksiBddService bddService;
  private final MenuAccessService menuAccessService;

  public TransaksiBddController(
      TransaksiBddService bddService, MenuAccessService menuAccessService) {
    this.bddService = bddService;
    this.menuAccessService = menuAccessService;
  }

  /** Status induk COA yang sudah disimpan. Cukup menu transaksi, bukan menu Master Pembukuan. */
  @GetMapping("/induk")
  public ResponseEntity<BddIndukResponse> induk(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_BDD);
    return ResponseEntity.ok(bddService.indukStatus());
  }

  /** Leaf Pair 1 Debet di bawah induk Master BDD. */
  @GetMapping("/pair1-debet-options")
  public ResponseEntity<List<CoaNodeResponse>> pair1DebetOptions(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_BDD);
    return ResponseEntity.ok(bddService.listPair1DebetOptions());
  }

  /**
   * Leaf bebas untuk Pair 1 Kredit / Pair 2 Debet / Pair 2 Kredit (exclude Master Transaksi:
   * Titipan Nasabah, Kas). Non Tunai boleh dipilih.
   */
  @GetMapping("/leaf-options")
  public ResponseEntity<List<CoaNodeResponse>> leafOptions(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_BDD);
    return ResponseEntity.ok(bddService.listFreeLeafOptions());
  }

  /** Dry-run jadwal amortisasi flat — tidak persist. */
  @PostMapping("/preview")
  public ResponseEntity<AmorFlatPreviewResponse> preview(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody BddPreviewRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_BDD);
    return ResponseEntity.ok(bddService.preview(request));
  }

  /** Create BDD — under-limit langsung AKTIF; overlimit → OTOR_TRANSAKSI. */
  @PostMapping
  public ResponseEntity<BddMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateBddRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_BDD);
    return ResponseEntity.ok(bddService.create(principal.getUser(), request));
  }
}
