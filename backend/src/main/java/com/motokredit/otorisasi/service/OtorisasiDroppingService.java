package com.motokredit.otorisasi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.service.OperasionalListCabangSupport;
import com.motokredit.agunan.domain.Agunan;
import com.motokredit.agunan.repo.AgunanRepository;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.loan.service.DroppingAktivasiHook;
import com.motokredit.master.kredit.service.MasterKreditJenisBiayaService;
import com.motokredit.master.parameter.service.KolektibilitasPpkaService;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.otorisasi.domain.OtorisasiJalur;
import com.motokredit.otorisasi.domain.OtorisasiKeputusan;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.domain.OtorisasiSnapshot;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.web.dto.OtorisasiMutationResponse;
import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;
import com.motokredit.printvalidasi.PrintValidasiService;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Phase 3.2.2 — Minta Otorisasi (REMOTE), Setuju langsung (MEJA), Cabut.
 * Tolak/Revisi assignee = Phase 3.2.3. Aktivasi ACTIVE = Section 3.3 (DroppingAktivasiHook).
 */
@Service
public class OtorisasiDroppingService {

  private final LoanContractRepository loanContractRepository;
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final UserAccountRepository userAccountRepository;
  private final KolektibilitasPpkaService ppkaService;
  private final MasterKreditJenisBiayaService jenisBiayaService;
  private final MasterTransaksiService masterTransaksiService;
  private final OtorisasiKandidatService kandidatService;
  private final PasswordAuthGuard passwordAuthGuard;
  private final DroppingAktivasiHook aktivasiHook;
  private final AgunanRepository agunanRepository;
  private final ObjectMapper objectMapper;
  private final OtorisasiEmailService otorisasiEmailService;
  private final PrintValidasiService printValidasiService;

  public OtorisasiDroppingService(
      LoanContractRepository loanContractRepository,
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      UserAccountRepository userAccountRepository,
      KolektibilitasPpkaService ppkaService,
      MasterKreditJenisBiayaService jenisBiayaService,
      MasterTransaksiService masterTransaksiService,
      OtorisasiKandidatService kandidatService,
      PasswordAuthGuard passwordAuthGuard,
      DroppingAktivasiHook aktivasiHook,
      AgunanRepository agunanRepository,
      ObjectMapper objectMapper,
      OtorisasiEmailService otorisasiEmailService,
      PrintValidasiService printValidasiService) {
    this.loanContractRepository = loanContractRepository;
    this.requestRepository = requestRepository;
    this.snapshotRepository = snapshotRepository;
    this.userAccountRepository = userAccountRepository;
    this.ppkaService = ppkaService;
    this.jenisBiayaService = jenisBiayaService;
    this.masterTransaksiService = masterTransaksiService;
    this.kandidatService = kandidatService;
    this.passwordAuthGuard = passwordAuthGuard;
    this.aktivasiHook = aktivasiHook;
    this.agunanRepository = agunanRepository;
    this.objectMapper = objectMapper;
    this.otorisasiEmailService = otorisasiEmailService;
    this.printValidasiService = printValidasiService;
  }

  @Transactional(readOnly = true)
  public Optional<OtorisasiRequestResponse> findAktifMenunggu(Long loanId) {
    return requestRepository
        .findFirstByLoanContractIdAndJenisAndStatus(
            loanId, HakOtorisasiCodes.DROPPING_KREDIT, OtorisasiRequestStatus.MENUNGGU)
        .map(this::toResponse);
  }

  /** Minta Otorisasi remote → MENUNGGU + kredit MENUNGGU_OTORISASI_DROPPING. */
  @Transactional
  public OtorisasiMutationResponse mintaOtorisasi(
      Long loanId, Long assigneeUserId, UserAccount pengaju) {
    LoanContract loan = requireDraftForAjukan(loanId);
    assertMutasiHomeLoan(loan, pengaju);
    ppkaService.requireCompleteForDropping();
    jenisBiayaService.requireCompleteForLoanBiaya(loanId);
    masterTransaksiService.requireTitipanNasabahCoaId();
    UserAccount assignee = requireKandidatAssignee(assigneeUserId);

    if (requestRepository
        .findFirstByLoanContractIdAndJenisAndStatus(
            loanId, HakOtorisasiCodes.DROPPING_KREDIT, OtorisasiRequestStatus.MENUNGGU)
        .isPresent()) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Sudah ada permintaan otorisasi MENUNGGU untuk kredit ini. Cabut dulu atau tunggu putusan.");
    }

    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.DROPPING_KREDIT);
    req.setStatus(OtorisasiRequestStatus.MENUNGGU);
    req.setJalur(OtorisasiJalur.REMOTE);
    req.setLoanContractId(loan.getId());
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(buildSnapshotRingkas(loan, pengaju, assignee));
    OtorisasiRequest saved = requestRepository.save(req);

    loan.setStatus(LoanContractStatus.MENUNGGU_OTORISASI_DROPPING);
    loan.touchUpdatedAt();
    loanContractRepository.save(loan);

    otorisasiEmailService.sendRequestCore(saved);
    return new OtorisasiMutationResponse(
        "Permintaan otorisasi dropping berhasil dikirim.",
        toResponse(saved),
        loan.getStatus());
  }

  /**
   * Otor langsung di meja: password login assignee + Setuju.
   * Putusan DISETUJUI + snapshot, lalu aktivasi ACTIVE dalam transaksi yang sama
   * (tidak ada langkah aktivasi terpisah).
   */
  @Transactional
  public OtorisasiMutationResponse setujuLangsung(
      Long loanId, Long assigneeUserId, String password, UserAccount pengaju) {
    LoanContract loan = requireLoan(loanId);
    assertMutasiHomeLoan(loan, pengaju);
    refuseIfPengkinianMenunggu(loan);
    if (!LoanContractStatus.DRAFT_INPUT.equals(loan.getStatus())
        && !LoanContractStatus.MENUNGGU_OTORISASI_DROPPING.equals(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Otor langsung hanya untuk kredit DRAFT_INPUT atau MENUNGGU_OTORISASI_DROPPING.");
    }

    ppkaService.requireCompleteForDropping();
    jenisBiayaService.requireCompleteForLoanBiaya(loanId);
    masterTransaksiService.requireTitipanNasabahCoaId();
    UserAccount assignee = requireKandidatAssignee(assigneeUserId);
    verifyAssigneePassword(assignee, password);

    // Cabut MENUNGGU lama bila ada (popup assignee hilang)
    requestRepository
        .findFirstByLoanContractIdAndJenisAndStatus(
            loanId, HakOtorisasiCodes.DROPPING_KREDIT, OtorisasiRequestStatus.MENUNGGU)
        .ifPresent(
            existing -> {
              existing.setStatus(OtorisasiRequestStatus.DIBATALKAN);
              existing.setDecidedAt(Instant.now());
              existing.touchUpdatedAt();
              requestRepository.save(existing);
              otorisasiEmailService.sendStatusCore(existing);
            });

    Instant now = Instant.now();
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.DROPPING_KREDIT);
    req.setStatus(OtorisasiRequestStatus.DISETUJUI);
    req.setJalur(OtorisasiJalur.MEJA);
    req.setLoanContractId(loan.getId());
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setKeterangan(null); // otor langsung Setuju → keterangan kosong
    req.setSnapshotRingkas(buildSnapshotRingkas(loan, pengaju, assignee));
    req.setDecidedAt(now);
    OtorisasiRequest saved = requestRepository.save(req);

    writeSnapshot(saved, OtorisasiKeputusan.SETUJU, pengaju.getId(), assignee.getId(), null, loan);

    // Gate status untuk aktivasi, lalu hook → ACTIVE dalam transaksi yang sama
    loan.setStatus(LoanContractStatus.MENUNGGU_OTORISASI_DROPPING);
    loan.touchUpdatedAt();
    loanContractRepository.save(loan);

    aktivasiHook.onDroppingDisetujui(loan.getId(), saved.getId());
    otorisasiEmailService.sendStatusCore(saved);

    LoanContract aktif = loanContractRepository.findById(loan.getId()).orElse(loan);
    return new OtorisasiMutationResponse(
        buildAktivasiMessage(aktif),
        toResponse(saved),
        aktif.getStatus(),
        aktif.getNomorKontrak(),
        aktif.getNomorRekeningKredit(),
        resolvePrintValidasi(aktif));
  }

  /** Pengaju cabut sebelum putusan → request DIBATALKAN; kredit kembali DRAFT_INPUT. */
  @Transactional
  public OtorisasiMutationResponse cabut(Long loanId, UserAccount pengaju) {
    LoanContract loan = requireLoan(loanId);
    assertMutasiHomeLoan(loan, pengaju);
    OtorisasiRequest req =
        requestRepository
            .findFirstByLoanContractIdAndJenisAndStatus(
                loanId, HakOtorisasiCodes.DROPPING_KREDIT, OtorisasiRequestStatus.MENUNGGU)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Tidak ada permintaan otorisasi MENUNGGU untuk kredit ini."));

    if (!req.getUserPengajuId().equals(pengaju.getId()) && !pengaju.isSa()) {
      throw new ApiException(
          HttpStatus.FORBIDDEN, "Hanya pengaju (atau SA) yang boleh mencabut permintaan otorisasi.");
    }

    req.setStatus(OtorisasiRequestStatus.DIBATALKAN);
    req.setDecidedAt(Instant.now());
    req.touchUpdatedAt();
    requestRepository.save(req);

    loan.setStatus(LoanContractStatus.DRAFT_INPUT);
    loan.touchUpdatedAt();
    loanContractRepository.save(loan);

    otorisasiEmailService.sendStatusCore(req);
    return new OtorisasiMutationResponse(
        "Permintaan otorisasi dicabut. Kredit kembali dapat diedit.",
        toResponse(req),
        loan.getStatus());
  }

  private void refuseIfPengkinianMenunggu(LoanContract loan) {
    if (loan.getDebtorId() != null
        && requestRepository.existsByDebiturIdAndJenisAndStatus(
            loan.getDebtorId(),
            HakOtorisasiCodes.PENGKINIAN_DATA,
            OtorisasiRequestStatus.MENUNGGU)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Pengkinian data nasabah ini masih menunggu otorisasi. Dropping tidak dapat diajukan.");
    }
    for (Agunan agunan : agunanRepository.findByLoanContractIdOrderByCreatedAtDesc(loan.getId())) {
      if (requestRepository.existsByAgunanIdAndJenisAndStatus(
          agunan.getId(), HakOtorisasiCodes.PENGKINIAN_DATA, OtorisasiRequestStatus.MENUNGGU)) {
        throw new ApiException(
            HttpStatus.CONFLICT,
            "Pengkinian data agunan pada kredit ini masih menunggu otorisasi. Dropping tidak dapat diajukan.");
      }
    }
  }

  private LoanContract requireDraftForAjukan(Long loanId) {
    LoanContract loan = requireLoan(loanId);
    refuseIfPengkinianMenunggu(loan);
    if (!LoanContractStatus.DRAFT_INPUT.equals(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Minta Otorisasi hanya untuk kredit status DRAFT_INPUT (status sekarang: "
              + loan.getStatus()
              + ").");
    }
    return loan;
  }

  private LoanContract requireLoan(Long loanId) {
    return loanContractRepository
        .findById(loanId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));
  }

  private void assertMutasiHomeLoan(LoanContract loan, UserAccount actor) {
    UserAccount creator = null;
    if (loan.getCreatedByUserId() != null) {
      creator = userAccountRepository.findById(loan.getCreatedByUserId()).orElse(null);
    }
    OperasionalListCabangSupport.assertMutasiHome(loan, creator, actor);
  }

  private UserAccount requireKandidatAssignee(Long assigneeUserId) {
    if (assigneeUserId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tukang otor (assignee) wajib dipilih.");
    }
    boolean ok =
        kandidatService.listKandidat(HakOtorisasiCodes.DROPPING_KREDIT).stream()
            .anyMatch(k -> k.userId().equals(assigneeUserId));
    if (!ok) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi DROPPING_KREDIT (aktif + HAK).");
    }
    return userAccountRepository
        .findById(assigneeUserId)
        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "User assignee tidak ditemukan."));
  }

  private void verifyAssigneePassword(UserAccount assignee, String password) {
    passwordAuthGuard.requirePassword(
        assignee,
        password,
        "Password tukang otor wajib diisi.",
        "Password tukang otor salah.");
  }

  private void writeSnapshot(
      OtorisasiRequest req,
      String keputusan,
      Long pengajuId,
      Long otorId,
      String catatan,
      LoanContract loan) {
    OtorisasiSnapshot snap = new OtorisasiSnapshot();
    snap.setOtorisasiRequestId(req.getId());
    snap.setKeputusan(keputusan);
    snap.setUserPengajuId(pengajuId);
    snap.setUserOtorId(otorId);
    snap.setCatatan(catatan);
    snap.setPayloadJson(
        req.getSnapshotRingkas() != null
            ? req.getSnapshotRingkas()
            : buildSnapshotRingkas(loan, null, null));
    snapshotRepository.save(snap);
  }

  private String buildSnapshotRingkas(
      LoanContract loan, UserAccount pengaju, UserAccount assignee) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("loanId", loan.getId());
    map.put("noReferensiInternal", loan.getNoReferensiInternal());
    map.put("debtorId", loan.getDebtorId());
    map.put("plafon", loan.getPlafon());
    map.put("tenorBulan", loan.getTenorBulan());
    map.put("sukuBungaFlat", loan.getSukuBungaFlat());
    map.put("statusSaatAjukan", loan.getStatus());
    if (pengaju != null) {
      map.put("pengajuId", pengaju.getId());
      map.put("pengajuUsername", pengaju.getUsername());
      map.put("pengajuNama", pengaju.getFullName());
    }
    if (assignee != null) {
      map.put("assigneeId", assignee.getId());
      map.put("assigneeUsername", assignee.getUsername());
      map.put("assigneeNama", assignee.getFullName());
    }
    try {
      return objectMapper.writeValueAsString(map);
    } catch (JsonProcessingException e) {
      return "{\"loanId\":" + loan.getId() + "}";
    }
  }

  private OtorisasiRequestResponse toResponse(OtorisasiRequest r) {
    return new OtorisasiRequestResponse(
        r.getId(),
        r.getJenis(),
        r.getStatus(),
        r.getJalur(),
        r.getLoanContractId(),
        r.getUserPengajuId(),
        r.getAssigneeUserId(),
        r.getKeterangan(),
        r.getCreatedAt(),
        r.getDecidedAt(),
        r.isViaEdge());
  }

  static String buildAktivasiMessage(LoanContract aktif) {
    return "Otorisasi langsung berhasil (Setuju). Kredit aktif. No. kontrak: "
        + aktif.getNomorKontrak()
        + ", rekening: "
        + aktif.getNomorRekeningKredit()
        + ".";
  }

  /**
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan aktivasi dropping.
   * Hanya disusun jika kredit sudah ACTIVE (jurnal terposting).
   */
  private PrintValidasiHeader resolvePrintValidasi(LoanContract aktif) {
    if (aktif == null
        || aktif.getId() == null
        || !LoanContractStatus.ACTIVE.equals(aktif.getStatus())) {
      return null;
    }
    try {
      return printValidasiService.resolveDroppingPosted(aktif.getId());
    } catch (RuntimeException ex) {
      return null;
    }
  }
}
