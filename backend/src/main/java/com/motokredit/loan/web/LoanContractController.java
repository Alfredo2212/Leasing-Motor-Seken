package com.motokredit.loan.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.loan.service.LoanContractService;
import com.motokredit.loan.service.LoanDroppingService;
import com.motokredit.loan.service.PeringatanKolGrupService;
import com.motokredit.loan.web.dto.ActivationStubJournalItemResponse;
import com.motokredit.loan.web.dto.CreateLoanContractRequest;
import com.motokredit.loan.web.dto.DroppingPreflightResponse;
import com.motokredit.loan.web.dto.InstallmentScheduleItemResponse;
import com.motokredit.loan.web.dto.LoanContractListItemResponse;
import com.motokredit.loan.web.dto.LoanContractMutationResponse;
import com.motokredit.loan.web.dto.LoanContractResponse;
import com.motokredit.loan.web.dto.LoanJadwalPreviewResponse;
import com.motokredit.loan.web.dto.PeringatanKolGrupResponse;
import com.motokredit.loan.web.dto.UpdateLoanContractRequest;
import com.motokredit.otorisasi.service.OtorisasiDroppingService;
import com.motokredit.otorisasi.web.dto.MintaOtorisasiRequest;
import com.motokredit.otorisasi.web.dto.OtorisasiMutationResponse;
import com.motokredit.otorisasi.web.dto.SetujuLangsungRequest;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/kredit")
public class LoanContractController {

  private final LoanContractService loanContractService;
  private final LoanDroppingService loanDroppingService;
  private final OtorisasiDroppingService otorisasiDroppingService;
  private final PeringatanKolGrupService peringatanKolGrupService;
  private final MenuAccessService menuAccessService;
  private final LaporanScopeService laporanScopeService;

  public LoanContractController(
      LoanContractService loanContractService,
      LoanDroppingService loanDroppingService,
      OtorisasiDroppingService otorisasiDroppingService,
      PeringatanKolGrupService peringatanKolGrupService,
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService) {
    this.loanContractService = loanContractService;
    this.loanDroppingService = loanDroppingService;
    this.otorisasiDroppingService = otorisasiDroppingService;
    this.peringatanKolGrupService = peringatanKolGrupService;
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
  }

  @GetMapping
  public ResponseEntity<List<LoanContractListItemResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireAnyMenu(user, MenuCodes.KREDIT, MenuCodes.JADWAL, MenuCodes.DROPPING);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(loanContractService.list(filter, scope));
  }

  /**
   * Picker kredit (Agunan + teller transaksi). Authenticated only — no menu ACL (Phase 1 Option A).
   *
   * <p>{@code activeOnly=false} (default): semua status (Agunan). {@code activeOnly=true}: ACTIVE
   * saja, norek wajib (teller; tanpa batas jumlah hasil).
   */
  @GetMapping("/lookup")
  public ResponseEntity<List<LoanContractListItemResponse>> lookup(
      @RequestParam(required = false) String q,
      @RequestParam(required = false, defaultValue = "false") boolean activeOnly) {
    return ResponseEntity.ok(loanContractService.lookup(q, activeOnly));
  }

  @GetMapping("/{id}")
  public ResponseEntity<LoanContractResponse> get(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.KREDIT, MenuCodes.AGUNAN, MenuCodes.JADWAL);
    return ResponseEntity.ok(loanContractService.get(id));
  }

  /** Section 3.3 — jadwal angsuran setelah Setuju. */
  @GetMapping("/{id}/jadwal")
  public ResponseEntity<List<InstallmentScheduleItemResponse>> jadwal(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.KREDIT, MenuCodes.DROPPING, MenuCodes.JADWAL);
    return ResponseEntity.ok(loanContractService.listJadwal(id));
  }

  /**
   * Estimasi jadwal (generator sama aktivasi) — read-only untuk Dropping / Otorisasi.
   * Tidak menulis DB dan tidak menerbitkan nomor kontrak.
   */
  @GetMapping("/{id}/jadwal/preview")
  public ResponseEntity<LoanJadwalPreviewResponse> jadwalPreview(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireAnyMenu(
        principal.getUser(),
        MenuCodes.KREDIT,
        MenuCodes.DROPPING,
        MenuCodes.OTORISASI_PENDING,
        MenuCodes.OTORISASI_INBOX,
        MenuCodes.OTORISASI_OUTBOX);
    return ResponseEntity.ok(loanContractService.previewJadwal(id));
  }

  /** Section 3.3 — stub jurnal PPKA awal + Pair 1 (bukan GL). */
  @GetMapping("/{id}/activation-journals")
  public ResponseEntity<List<ActivationStubJournalItemResponse>> activationJournals(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.KREDIT, MenuCodes.DROPPING);
    return ResponseEntity.ok(loanContractService.listActivationJournals(id));
  }

  /**
   * Baca saja sebelum Ajukan / Setuju dropping. Tidak mengubah data dan tidak menolak dropping
   * bila pengguna belum menekan Lanjutkan.
   */
  @GetMapping("/{id}/peringatan-kol")
  public ResponseEntity<PeringatanKolGrupResponse> peringatanKol(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireAnyMenu(
        principal.getUser(),
        MenuCodes.KREDIT,
        MenuCodes.DROPPING,
        MenuCodes.OTORISASI_PENDING,
        MenuCodes.OTORISASI_INBOX);
    return ResponseEntity.ok(peringatanKolGrupService.cek(id));
  }

  /** Phase 3.2.1 — gate COA PPKA + daftar kandidat sebelum window otor. */
  @GetMapping("/{id}/dropping/preflight")
  public ResponseEntity<DroppingPreflightResponse> droppingPreflight(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    requireDroppingMenu(principal);
    return ResponseEntity.ok(loanDroppingService.preflight(id));
  }

  /** Phase 3.2.2 — request MENUNGGU aktif (jika ada). */
  @GetMapping("/{id}/dropping/request-aktif")
  public ResponseEntity<?> droppingRequestAktif(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    requireDroppingMenu(principal);
    return otorisasiDroppingService
        .findAktifMenunggu(id)
        .<ResponseEntity<?>>map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.ok(Map.of("message", "Tidak ada request MENUNGGU.")));
  }

  /** Phase 3.2.2 — Minta Otorisasi (remote). */
  @PostMapping("/{id}/dropping/minta-otorisasi")
  public ResponseEntity<OtorisasiMutationResponse> mintaOtorisasi(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody MintaOtorisasiRequest request) {
    requireDroppingMenu(principal);
    Long assigneeId = request == null ? null : request.assigneeUserId();
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(otorisasiDroppingService.mintaOtorisasi(id, assigneeId, principal.getUser()));
  }

  /** Phase 3.2.2 — Otor langsung di meja (hanya Setuju + password assignee). */
  @PostMapping("/{id}/dropping/setuju-langsung")
  public ResponseEntity<OtorisasiMutationResponse> setujuLangsung(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody SetujuLangsungRequest request) {
    requireDroppingMenu(principal);
    Long assigneeId = request == null ? null : request.assigneeUserId();
    String password = request == null ? null : request.password();
    return ResponseEntity.ok(
        otorisasiDroppingService.setujuLangsung(id, assigneeId, password, principal.getUser()));
  }

  /** Phase 3.2.2 — Cabut sebelum putusan. */
  @PostMapping("/{id}/dropping/cabut")
  public ResponseEntity<OtorisasiMutationResponse> cabutDropping(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    requireDroppingMenu(principal);
    return ResponseEntity.ok(otorisasiDroppingService.cabut(id, principal.getUser()));
  }

  @PostMapping
  public ResponseEntity<LoanContractMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody CreateLoanContractRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.KREDIT);
    LoanContractResponse created = loanContractService.create(request, principal.getUser());
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new LoanContractMutationResponse(
            "Draft kredit berhasil disimpan. No. Ref: " + created.noReferensiInternal(),
            created));
  }

  @PutMapping("/{id}")
  public ResponseEntity<LoanContractMutationResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody UpdateLoanContractRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.KREDIT);
    LoanContractResponse updated = loanContractService.update(id, request, principal.getUser());
    return ResponseEntity.ok(
        new LoanContractMutationResponse("Draft kredit berhasil diubah.", updated));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Map<String, String>> delete(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.KREDIT);
    loanContractService.delete(id, principal.getUser());
    return ResponseEntity.ok(Map.of("message", "Draft kredit berhasil dihapus."));
  }

  private void requireDroppingMenu(AppUserDetails principal) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.KREDIT, MenuCodes.DROPPING);
  }

  private String resolveCabangFilter(UserAccount user, String cabang, List<String> scope) {
    if (cabang == null || cabang.isBlank()) {
      String def = laporanScopeService.defaultFilterCabang(user);
      return def != null ? def : scope.get(0);
    }
    String kode = cabang.trim();
    if (LaporanScopeService.KODE_KONSOL.equals(kode)) {
      if (!laporanScopeService.hasKonsol000(user)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Mode 000 tidak ada di scope Master Laporan.");
      }
      return kode;
    }
    if (!laporanScopeService.inScope(user, kode)) {
      throw new ApiException(HttpStatus.FORBIDDEN, "Cabang di luar scope Master Laporan.");
    }
    return kode;
  }
}
