package com.motokredit.pembukuan.inventaris.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.pembukuan.amor.web.dto.AmorFlatPreviewResponse;
import com.motokredit.pembukuan.inventaris.service.TransaksiInventarisService;
import com.motokredit.pembukuan.inventaris.web.dto.CreateInventarisRequest;
import com.motokredit.pembukuan.inventaris.web.dto.InventarisIndukResponse;
import com.motokredit.pembukuan.inventaris.web.dto.InventarisMutationResponse;
import com.motokredit.pembukuan.inventaris.web.dto.InventarisPengaturanResponse;
import com.motokredit.pembukuan.inventaris.web.dto.InventarisPreviewRequest;
import com.motokredit.pembukuan.inventaris.web.dto.SettleInventarisRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pembukuan/inventaris")
public class TransaksiInventarisController {

  private final TransaksiInventarisService inventarisService;
  private final MenuAccessService menuAccessService;

  public TransaksiInventarisController(
      TransaksiInventarisService inventarisService, MenuAccessService menuAccessService) {
    this.inventarisService = inventarisService;
    this.menuAccessService = menuAccessService;
  }

  /** Status induk COA yang sudah disimpan. Cukup menu transaksi, bukan menu Master Pembukuan. */
  @GetMapping("/induk")
  public ResponseEntity<InventarisIndukResponse> induk(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_INVENTARIS);
    return ResponseEntity.ok(inventarisService.indukStatus());
  }

  /** Leaf Pair 1 Debet di bawah induk Master Inventaris (Berwujud / Tidak Berwujud). */
  @GetMapping("/pair1-debet-options")
  public ResponseEntity<List<CoaNodeResponse>> pair1DebetOptions(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("jenis") String jenis) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_INVENTARIS);
    return ResponseEntity.ok(inventarisService.listPair1DebetOptions(jenis));
  }

  /**
   * Leaf bebas untuk Pair 1 Kredit / Pair 2 Debet / Pair 2 Kredit (exclude Master Transaksi:
   * Titipan Nasabah, Kas). Non Tunai boleh dipilih.
   */
  @GetMapping("/leaf-options")
  public ResponseEntity<List<CoaNodeResponse>> leafOptions(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_INVENTARIS);
    return ResponseEntity.ok(inventarisService.listFreeLeafOptions());
  }

  /** Dry-run jadwal amortisasi flat — tidak persist. */
  @PostMapping("/preview")
  public ResponseEntity<AmorFlatPreviewResponse> preview(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody InventarisPreviewRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_INVENTARIS);
    return ResponseEntity.ok(inventarisService.preview(request));
  }

  /**
   * Lookup inventaris AKTIF by nomor untuk mode pengaturan (autofill). Jenis harus cocok tab aktif.
   * Tidak memposting jurnal / mengubah status.
   */
  @GetMapping("/by-nomor")
  public ResponseEntity<InventarisPengaturanResponse> byNomor(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("nomor") String nomor,
      @RequestParam("jenis") String jenis) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_INVENTARIS);
    return ResponseEntity.ok(inventarisService.getByNomorForPengaturan(nomor, jenis));
  }

  /** Create Inventaris — under-limit langsung AKTIF; overlimit → OTOR_TRANSAKSI. */
  @PostMapping
  public ResponseEntity<InventarisMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateInventarisRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_INVENTARIS);
    return ResponseEntity.ok(inventarisService.create(principal.getUser(), request));
  }

  /**
   * Penyelesaian inventaris AKTIF — langsung SELESAI (tanpa otor). Posting jurnal settle + batalkan
   * sisa baris PENDING.
   */
  @PostMapping("/penyelesaian")
  public ResponseEntity<InventarisMutationResponse> penyelesaian(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody SettleInventarisRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_INVENTARIS);
    return ResponseEntity.ok(inventarisService.selesaikan(principal.getUser(), request));
  }
}
