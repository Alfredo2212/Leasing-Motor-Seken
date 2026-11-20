package com.motokredit.otorisasi.web;

import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.otorisasi.service.OtorisasiInboxService;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.otorisasi.web.dto.OtorisasiDetailResponse;
import com.motokredit.otorisasi.web.dto.OtorisasiKandidatItemResponse;
import com.motokredit.otorisasi.web.dto.OtorisasiListFilter;
import com.motokredit.otorisasi.web.dto.OtorisasiListItemResponse;
import com.motokredit.otorisasi.web.dto.OtorisasiMutationResponse;
import com.motokredit.otorisasi.web.dto.PutusanOtorisasiRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/otorisasi")
public class OtorisasiController {

  private final OtorisasiKandidatService kandidatService;
  private final OtorisasiInboxService inboxService;
  private final MenuAccessService menuAccessService;

  public OtorisasiController(
      OtorisasiKandidatService kandidatService,
      OtorisasiInboxService inboxService,
      MenuAccessService menuAccessService) {
    this.kandidatService = kandidatService;
    this.inboxService = inboxService;
    this.menuAccessService = menuAccessService;
  }

  /**
   * Kandidat dropdown window otor.
   * Dropping/pelunasan: {@code ?jenis=DROPPING_KREDIT}
   * Transaksi/reversal overlimit: {@code ?jenis=OTOR_TRANSAKSI&nominal=...} (nominal wajib)
   */
  @GetMapping("/kandidat")
  public ResponseEntity<List<OtorisasiKandidatItemResponse>> kandidat(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("jenis") String jenis,
      @RequestParam(value = "nominal", required = false) BigDecimal nominal,
      @RequestParam(value = "limitJenis", required = false) String limitJenis) {
    requireMenuForJenis(principal, jenis);
    return ResponseEntity.ok(kandidatService.listKandidat(jenis, nominal, limitJenis));
  }

  /**
   * Pending — MENUNGGU untuk saya (pengaju atau assignee).
   *
   * <p>Filter opsional: {@code dateFrom}/{@code dateTo} (yyyy-MM-dd, createdAt), {@code jenis},
   * {@code jalur}, {@code q}. Tanpa tanggal = semua (popup). Halaman UI kirim default hari ini.
   */
  @GetMapping("/pending")
  public ResponseEntity<List<OtorisasiListItemResponse>> pending(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(value = "dateFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate dateFrom,
      @RequestParam(value = "dateTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate dateTo,
      @RequestParam(value = "jenis", required = false) String jenis,
      @RequestParam(value = "jalur", required = false) String jalur,
      @RequestParam(value = "q", required = false) String q) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.OTORISASI_PENDING);
    return ResponseEntity.ok(
        inboxService.pending(
            principal.getUser(), new OtorisasiListFilter(dateFrom, dateTo, null, jenis, jalur, q)));
  }

  /**
   * Inbox riwayat — yang pernah saya otor (selesai). Tanggal = decidedAt. {@code status} multi
   * (DISETUJUI,DITOLAK,REVISI,DIBATALKAN).
   */
  @GetMapping("/inbox")
  public ResponseEntity<List<OtorisasiListItemResponse>> inbox(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(value = "dateFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate dateFrom,
      @RequestParam(value = "dateTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate dateTo,
      @RequestParam(value = "status", required = false) List<String> status,
      @RequestParam(value = "jenis", required = false) String jenis,
      @RequestParam(value = "jalur", required = false) String jalur,
      @RequestParam(value = "q", required = false) String q) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.OTORISASI_INBOX);
    return ResponseEntity.ok(
        inboxService.inbox(
            principal.getUser(),
            new OtorisasiListFilter(dateFrom, dateTo, status, jenis, jalur, q)));
  }

  /**
   * Outbox riwayat — yang pernah saya ajukan (selesai). Tanggal = decidedAt. Filter sama seperti
   * inbox.
   */
  @GetMapping("/outbox")
  public ResponseEntity<List<OtorisasiListItemResponse>> outbox(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(value = "dateFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate dateFrom,
      @RequestParam(value = "dateTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate dateTo,
      @RequestParam(value = "status", required = false) List<String> status,
      @RequestParam(value = "jenis", required = false) String jenis,
      @RequestParam(value = "jalur", required = false) String jalur,
      @RequestParam(value = "q", required = false) String q) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.OTORISASI_OUTBOX);
    return ResponseEntity.ok(
        inboxService.outbox(
            principal.getUser(),
            new OtorisasiListFilter(dateFrom, dateTo, status, jenis, jalur, q)));
  }

  @GetMapping("/{id}")
  public ResponseEntity<OtorisasiDetailResponse> detail(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    requireAnyOtorisasiMenu(principal);
    return ResponseEntity.ok(inboxService.detail(id, principal.getUser()));
  }

  /** Putusan assignee: SETUJU / TOLAK / REVISI + password login diri. */
  @PostMapping("/{id}/putusan")
  public ResponseEntity<OtorisasiMutationResponse> putusan(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody PutusanOtorisasiRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.OTORISASI_PENDING);
    String aksi = request == null ? null : request.aksi();
    String password = request == null ? null : request.password();
    String keterangan = request == null ? null : request.keterangan();
    return ResponseEntity.ok(
        inboxService.putusan(id, aksi, password, keterangan, principal.getUser()));
  }

  /** Pengaju cabut permintaan MENUNGGU. */
  @PostMapping("/{id}/cabut")
  public ResponseEntity<OtorisasiMutationResponse> cabut(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.OTORISASI_PENDING);
    return ResponseEntity.ok(inboxService.cabut(id, principal.getUser()));
  }

  private void requireAnyOtorisasiMenu(AppUserDetails principal) {
    menuAccessService.requireAnyMenu(
        principal.getUser(),
        MenuCodes.OTORISASI_PENDING,
        MenuCodes.OTORISASI_INBOX,
        MenuCodes.OTORISASI_OUTBOX);
  }

  private void requireMenuForJenis(AppUserDetails principal, String jenis) {
    String normalized = jenis == null ? "" : jenis.trim();
    if (HakOtorisasiCodes.DROPPING_KREDIT.equals(normalized)) {
      menuAccessService.requireAnyMenu(
          principal.getUser(), MenuCodes.KREDIT, MenuCodes.DROPPING);
      return;
    }
    if (HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(normalized)) {
      menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_PELUNASAN_DIPERCEPAT);
      return;
    }
    if (HakOtorisasiCodes.OTOR_TRANSAKSI.equals(normalized)) {
      menuAccessService.requireAnyMenu(
          principal.getUser(),
          MenuCodes.TRANSAKSI_SETORAN,
          MenuCodes.TRANSAKSI_PENARIKAN,
          MenuCodes.TRANSAKSI_PEMINDAHBUKUAN,
          MenuCodes.TRANSAKSI_PENDAPATAN,
          MenuCodes.TRANSAKSI_BIAYA,
          MenuCodes.TRANSAKSI_KAS_KASANAH,
          MenuCodes.TRANSAKSI_LEDGER_LOKAL,
          MenuCodes.PEMBUKUAN_INVENTARIS,
          MenuCodes.PEMBUKUAN_BDD);
      return;
    }
    if (HakOtorisasiCodes.OTOR_REVERSAL.equals(normalized)) {
      menuAccessService.requireMenu(principal.getUser(), MenuCodes.TRANSAKSI_REVERSAL);
      return;
    }
    if (HakOtorisasiCodes.PENGKINIAN_DATA.equals(normalized)) {
      menuAccessService.requireAnyMenu(
          principal.getUser(), MenuCodes.NASABAH, MenuCodes.AGUNAN);
      return;
    }
    if (HakOtorisasiCodes.OTOR_PERSEDIAAN.equals(normalized)) {
      menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
      return;
    }
    menuAccessService.requireAnyMenu(
        principal.getUser(),
        MenuCodes.KREDIT,
        MenuCodes.DROPPING,
        MenuCodes.OTORISASI_PENDING,
        MenuCodes.OTORISASI_INBOX,
        MenuCodes.OTORISASI_OUTBOX);
  }
}
