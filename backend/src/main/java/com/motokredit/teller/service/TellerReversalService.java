package com.motokredit.teller.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.teller.domain.MasterTellerCoaMap;
import com.motokredit.master.teller.service.MasterTellerService;
import com.motokredit.otorisasi.domain.OtorisasiJalur;
import com.motokredit.otorisasi.domain.OtorisasiKeputusan;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.domain.OtorisasiSnapshot;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.teller.domain.TellerDeposit;
import com.motokredit.teller.domain.TellerDepositReversal;
import com.motokredit.teller.repo.TellerDepositRepository;
import com.motokredit.teller.repo.TellerDepositReversalRepository;
import com.motokredit.teller.web.dto.CreateTellerReversalRequest;
import com.motokredit.teller.web.dto.TellerDepositReversalResponse;
import com.motokredit.teller.web.dto.TellerReversalEligibleResponse;
import com.motokredit.teller.web.dto.TellerReversalMutationResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Section 4A.3 — Reversal setoran POSTED hari ini milik login; overlimit → OTOR_REVERSAL.
 * Bukti: baris {@code teller_deposit_reversals} untuk MENUNGGU / POSTED / DITOLAK / REVISI.
 * Phase 6.3.1 — jurnal AUTO mirror {@code TELLER_DEPOSIT_REVERSED}.
 */
@Service
public class TellerReversalService {

  private static final Set<String> BLOCKING_REV_STATUS =
      Set.of(TellerDepositReversal.STATUS_MENUNGGU_OTOR, TellerDepositReversal.STATUS_POSTED);

  private final TellerDepositRepository depositRepository;
  private final TellerDepositReversalRepository reversalRepository;
  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final DebiturRepository debiturRepository;
  private final MasterTellerService masterTellerService;
  private final HakLimitService hakLimitService;
  private final OtorisasiKandidatService kandidatService;
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final UserAccountRepository userAccountRepository;
  private final PasswordEncoder passwordEncoder;
  private final ObjectMapper objectMapper;
  private final SystemDateService systemDateService;
  private final JurnalService jurnalService;

  public TellerReversalService(
      TellerDepositRepository depositRepository,
      TellerDepositReversalRepository reversalRepository,
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      DebiturRepository debiturRepository,
      MasterTellerService masterTellerService,
      HakLimitService hakLimitService,
      OtorisasiKandidatService kandidatService,
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      UserAccountRepository userAccountRepository,
      PasswordEncoder passwordEncoder,
      ObjectMapper objectMapper,
      SystemDateService systemDateService,
      JurnalService jurnalService) {
    this.depositRepository = depositRepository;
    this.reversalRepository = reversalRepository;
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.debiturRepository = debiturRepository;
    this.masterTellerService = masterTellerService;
    this.hakLimitService = hakLimitService;
    this.kandidatService = kandidatService;
    this.requestRepository = requestRepository;
    this.snapshotRepository = snapshotRepository;
    this.userAccountRepository = userAccountRepository;
    this.passwordEncoder = passwordEncoder;
    this.objectMapper = objectMapper;
    this.systemDateService = systemDateService;
    this.jurnalService = jurnalService;
  }

  @Transactional(readOnly = true)
  public List<TellerReversalEligibleResponse> listEligible(UserAccount teller) {
    LocalDate today = systemDate();
    List<TellerDeposit> posted =
        depositRepository.findByUserTellerIdAndTanggalSetorAndStatusOrderByCreatedAtDesc(
            teller.getId(), today, TellerDeposit.STATUS_POSTED);
    return posted.stream()
        .filter(d -> !hasBlockingReversal(d.getId()))
        .map(this::toEligible)
        .toList();
  }

  /**
   * Dalam limit → POSTED + deposit REVERSED + saldo turun. Overlimit → REMOTE (MENUNGGU) atau MEJA
   * (Setuju + POSTED). Bukti reversal selalu dibuat.
   */
  @Transactional
  public TellerReversalMutationResponse create(
      UserAccount pengaju, CreateTellerReversalRequest request) {
    if (request == null || request.depositId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "depositId wajib diisi.");
    }
    String alasan = request.alasan() == null ? "" : request.alasan().trim();
    if (alasan.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Alasan reversal wajib diisi.");
    }

    TellerDeposit deposit = requireEligibleDeposit(request.depositId(), pengaju.getId());
    LoanContract loan = requireLoanForReverse(deposit.getLoanContractId());

    // Gate COA — mapping setoran metode asal harus lengkap (mirror pakai snapshot deposit)
    MasterTellerCoaMap mapping =
        masterTellerService.requireCompleteForSetoran(pengaju.getId(), deposit.getMetode());
    Long[] mirror = resolveMirrorCoa(deposit, mapping);

    if (!needsOtorisasi(pengaju.getId(), deposit.getNominal())) {
      TellerDepositReversalResponse body =
          applyPosted(deposit, pengaju.getId(), alasan, mirror[0], mirror[1], null, null);
      return TellerReversalMutationResponse.posted(
          "Reversal berhasil. Saldo titipan diperbarui.", body);
    }

    if (request.assigneeUserId() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nominal melebihi limit reversal. Pilih tukang otor.");
    }

    UserAccount assignee =
        requireKandidatAssignee(request.assigneeUserId(), deposit.getNominal());
    String jalur = normalizeJalur(request.jalur());

    if (OtorisasiJalur.REMOTE.equals(jalur)) {
      TellerDepositReversal pending =
          newPendingReversal(deposit, pengaju.getId(), alasan);
      OtorisasiRequest saved =
          createRequest(
              OtorisasiRequestStatus.MENUNGGU,
              OtorisasiJalur.REMOTE,
              loan,
              pengaju,
              assignee,
              deposit,
              alasan,
              pending.getId(),
              null);
      pending.setOtorisasiRequestId(saved.getId());
      pending.touchUpdatedAt();
      reversalRepository.save(pending);
      return TellerReversalMutationResponse.menunggu(
          "Permintaan otorisasi reversal berhasil dikirim. Saldo belum berubah.",
          toReversalResponse(pending, requireBalance(loan.getId()).getSaldoTitipan()),
          toRequestResponse(saved));
    }

    // MEJA — password + Setuju langsung
    verifyAssigneePassword(assignee, request.password());
    Instant now = Instant.now();
    TellerDepositReversal pending =
        newPendingReversal(deposit, pengaju.getId(), alasan);
    OtorisasiRequest saved =
        createRequest(
            OtorisasiRequestStatus.DISETUJUI,
            OtorisasiJalur.MEJA,
            loan,
            pengaju,
            assignee,
            deposit,
            alasan,
            pending.getId(),
            now);
    writeSnapshot(
        saved, OtorisasiKeputusan.SETUJU, pengaju.getId(), assignee.getId(), null);
    pending.setOtorisasiRequestId(saved.getId());
    pending.touchUpdatedAt();
    reversalRepository.save(pending);

    TellerDepositReversalResponse body =
        applyPosted(
            deposit,
            pengaju.getId(),
            alasan,
            mirror[0],
            mirror[1],
            saved.getId(),
            pending);
    return TellerReversalMutationResponse.posted(
        "Otorisasi langsung berhasil (Setuju). Reversal POSTED; saldo titipan diperbarui.",
        body);
  }

  /** Inbox Setuju OTOR_REVERSAL — efek REVERSED + saldo turun. */
  @Transactional
  public TellerDepositReversalResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_REVERSAL.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan OTOR_REVERSAL.");
    }
    TellerDepositReversal pending =
        reversalRepository
            .findByOtorisasiRequestId(req.getId())
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.CONFLICT,
                        "Bukti reversal tidak ditemukan untuk request otorisasi ini."));
    if (!TellerDepositReversal.STATUS_MENUNGGU_OTOR.equals(pending.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Reversal sudah diproses (status: " + pending.getStatus() + ").");
    }

    TellerDeposit deposit =
        depositRepository
            .findById(pending.getDepositId())
            .orElseThrow(
                () -> new ApiException(HttpStatus.CONFLICT, "Setoran asal tidak ditemukan."));
    if (!TellerDeposit.STATUS_POSTED.equals(deposit.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Setoran ini sudah di-reversal.");
    }

    Long pengajuId = req.getUserPengajuId();
    MasterTellerCoaMap mapping =
        masterTellerService.requireCompleteForSetoran(pengajuId, deposit.getMetode());
    Long[] mirror = resolveMirrorCoa(deposit, mapping);

    return applyPosted(
        deposit,
        pengajuId,
        pending.getAlasan(),
        mirror[0],
        mirror[1],
        req.getId(),
        pending);
  }

  /** Tolak — bukti DITOLAK; deposit tetap POSTED. */
  @Transactional
  public void applyOtorTolak(OtorisasiRequest req) {
    updatePendingStatus(req, TellerDepositReversal.STATUS_DITOLAK);
  }

  /** Revisi — bukti REVISI; deposit tetap POSTED; boleh ajukan ulang. */
  @Transactional
  public void applyOtorRevisi(OtorisasiRequest req) {
    updatePendingStatus(req, TellerDepositReversal.STATUS_REVISI);
  }

  @Transactional(readOnly = true)
  public boolean needsOtorisasi(Long tellerUserId, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(tellerUserId);
    BigDecimal limit = lim.limitReversal();
    if (limit == null) {
      return true;
    }
    return nominal.compareTo(limit) > 0;
  }

  private void updatePendingStatus(OtorisasiRequest req, String newStatus) {
    if (req == null || !HakOtorisasiCodes.OTOR_REVERSAL.equals(req.getJenis())) {
      return;
    }
    reversalRepository
        .findByOtorisasiRequestId(req.getId())
        .ifPresent(
            rev -> {
              if (TellerDepositReversal.STATUS_MENUNGGU_OTOR.equals(rev.getStatus())) {
                rev.setStatus(newStatus);
                rev.touchUpdatedAt();
                reversalRepository.save(rev);
              }
            });
  }

  private TellerDepositReversalResponse applyPosted(
      TellerDeposit deposit,
      Long pengajuId,
      String alasan,
      Long coaDebitId,
      Long coaCreditId,
      Long otorisasiRequestId,
      TellerDepositReversal existingPending) {
    ContractBalance balance = requireBalance(deposit.getLoanContractId());
    balance.setSaldoTitipan(balance.getSaldoTitipan().subtract(deposit.getNominal()));
    balance.touchUpdatedAt();
    balanceRepository.save(balance);

    deposit.setStatus(TellerDeposit.STATUS_REVERSED);
    deposit.touchUpdatedAt();
    depositRepository.save(deposit);

    TellerDepositReversal rev;
    if (existingPending != null) {
      rev = existingPending;
      rev.setStatus(TellerDepositReversal.STATUS_POSTED);
      rev.setCoaDebitId(coaDebitId);
      rev.setCoaCreditId(coaCreditId);
      if (otorisasiRequestId != null) {
        rev.setOtorisasiRequestId(otorisasiRequestId);
      }
      rev.touchUpdatedAt();
    } else {
      rev = new TellerDepositReversal();
      rev.setDepositId(deposit.getId());
      rev.setLoanContractId(deposit.getLoanContractId());
      rev.setUserPengajuId(pengajuId);
      rev.setNominal(deposit.getNominal());
      rev.setAlasan(alasan);
      rev.setStatus(TellerDepositReversal.STATUS_POSTED);
      rev.setCoaDebitId(coaDebitId);
      rev.setCoaCreditId(coaCreditId);
      rev.setOtorisasiRequestId(otorisasiRequestId);
    }
    TellerDepositReversal saved = reversalRepository.save(rev);

    jurnalService.postPair(
        systemDate(),
        JournalEventTypes.TELLER_DEPOSIT_REVERSED,
        "Reversal setoran #" + deposit.getId(),
        coaDebitId,
        coaCreditId,
        deposit.getNominal(),
        JournalEventTypes.SRC_TELLER_REVERSAL,
        saved.getId(),
        deposit.getLoanContractId(),
        null);

    return toReversalResponse(saved, balance.getSaldoTitipan());
  }

  private TellerDepositReversal newPendingReversal(
      TellerDeposit deposit, Long pengajuId, String alasan) {
    TellerDepositReversal rev = new TellerDepositReversal();
    rev.setDepositId(deposit.getId());
    rev.setLoanContractId(deposit.getLoanContractId());
    rev.setUserPengajuId(pengajuId);
    rev.setNominal(deposit.getNominal());
    rev.setAlasan(alasan);
    rev.setStatus(TellerDepositReversal.STATUS_MENUNGGU_OTOR);
    return reversalRepository.save(rev);
  }

  private Long[] resolveMirrorCoa(TellerDeposit deposit, MasterTellerCoaMap mapping) {
    // Mirror: tukar Dr↔Cr. Prefer snapshot deposit; fallback mapping Master.
    Long srcDebit = deposit.getCoaDebitId() != null ? deposit.getCoaDebitId() : mapping.getCoaDebitId();
    Long srcCredit =
        deposit.getCoaCreditId() != null ? deposit.getCoaCreditId() : mapping.getCoaCreditId();
    return new Long[] {srcCredit, srcDebit};
  }

  private boolean hasBlockingReversal(Long depositId) {
    return reversalRepository.existsByDepositIdAndStatusIn(depositId, BLOCKING_REV_STATUS);
  }

  private TellerDeposit requireEligibleDeposit(Long depositId, Long loginUserId) {
    TellerDeposit deposit =
        depositRepository
            .findById(depositId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Setoran tidak ditemukan."));

    if (!deposit.getUserTellerId().equals(loginUserId)) {
      throw new ApiException(
          HttpStatus.FORBIDDEN, "Hanya setoran milik Anda yang dapat di-reversal.");
    }
    if (!TellerDeposit.STATUS_POSTED.equals(deposit.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Setoran ini sudah di-reversal.");
    }
    if (!systemDate().equals(deposit.getTanggalSetor())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Reversal hanya untuk setoran tanggal sistem hari ini.");
    }
    if (hasBlockingReversal(deposit.getId())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Setoran ini sudah di-reversal atau masih menunggu otorisasi reversal.");
    }
    return deposit;
  }

  private LoanContract requireLoanForReverse(Long loanContractId) {
    LoanContract loan =
        loanContractRepository
            .findById(loanContractId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));
    if (LoanContractStatus.PAID_OFF.equals(loan.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Kredit sudah lunas");
    }
    return loan;
  }

  private OtorisasiRequest createRequest(
      String status,
      String jalur,
      LoanContract loan,
      UserAccount pengaju,
      UserAccount assignee,
      TellerDeposit deposit,
      String alasan,
      Long reversalId,
      Instant decidedAt) {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_REVERSAL);
    req.setStatus(status);
    req.setJalur(jalur);
    req.setLoanContractId(loan.getId());
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(
        buildSnapshotRingkas(loan, pengaju, assignee, deposit, alasan, reversalId));
    if (decidedAt != null) {
      req.setDecidedAt(decidedAt);
    }
    return requestRepository.save(req);
  }

  private void writeSnapshot(
      OtorisasiRequest req, String keputusan, Long pengajuId, Long otorId, String catatan) {
    OtorisasiSnapshot snap = new OtorisasiSnapshot();
    snap.setOtorisasiRequestId(req.getId());
    snap.setKeputusan(keputusan);
    snap.setUserPengajuId(pengajuId);
    snap.setUserOtorId(otorId);
    snap.setCatatan(catatan);
    snap.setPayloadJson(req.getSnapshotRingkas() != null ? req.getSnapshotRingkas() : "{}");
    snapshotRepository.save(snap);
  }

  private String buildSnapshotRingkas(
      LoanContract loan,
      UserAccount pengaju,
      UserAccount assignee,
      TellerDeposit deposit,
      String alasan,
      Long reversalId) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.OTOR_REVERSAL);
    map.put("reversalId", reversalId);
    map.put("depositId", deposit.getId());
    map.put("loanContractId", loan.getId());
    map.put("nomorRekeningKredit", deposit.getNomorRekeningKredit());
    map.put("noReferensiInternal", loan.getNoReferensiInternal());
    map.put("nomorKontrak", loan.getNomorKontrak());
    map.put("nominal", deposit.getNominal());
    map.put("metode", deposit.getMetode());
    map.put("keteranganSetoran", deposit.getKeterangan());
    map.put("alasan", alasan);
    map.put("tanggalSetor", deposit.getTanggalSetor().toString());
    map.put("tanggalSistem", systemDate().toString());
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
      return "{\"depositId\":" + deposit.getId() + "}";
    }
  }

  private UserAccount requireKandidatAssignee(Long assigneeUserId, BigDecimal nominal) {
    if (!kandidatService.isKandidatDenganLimit(
        assigneeUserId, HakOtorisasiCodes.OTOR_REVERSAL, nominal)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi OTOR_REVERSAL dengan limit mencukupi.");
    }
    return userAccountRepository
        .findById(assigneeUserId)
        .orElseThrow(
            () -> new ApiException(HttpStatus.BAD_REQUEST, "User assignee tidak ditemukan."));
  }

  private void verifyAssigneePassword(UserAccount assignee, String password) {
    if (password == null || password.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Password tukang otor wajib diisi.");
    }
    if (!passwordEncoder.matches(password, assignee.getPasswordHash())) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Password tukang otor salah.");
    }
  }

  private String normalizeJalur(String jalur) {
    if (jalur == null || jalur.isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Jalur otorisasi wajib diisi (REMOTE atau MEJA).");
    }
    String j = jalur.trim().toUpperCase();
    if (!OtorisasiJalur.REMOTE.equals(j) && !OtorisasiJalur.MEJA.equals(j)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jalur otorisasi harus REMOTE atau MEJA.");
    }
    return j;
  }

  private ContractBalance requireBalance(Long loanContractId) {
    return balanceRepository
        .findById(loanContractId)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.CONFLICT,
                    "Saldo titipan belum tersedia untuk kredit ini (belum aktif?)."));
  }

  private LocalDate systemDate() {
    return systemDateService.current();
  }

  private TellerReversalEligibleResponse toEligible(TellerDeposit d) {
    LoanContract loan = loanContractRepository.findById(d.getLoanContractId()).orElse(null);
    Debitur debtor =
        loan == null ? null : debiturRepository.findById(loan.getDebtorId()).orElse(null);
    ContractBalance balance = balanceRepository.findById(d.getLoanContractId()).orElse(null);
    return new TellerReversalEligibleResponse(
        d.getId(),
        d.getLoanContractId(),
        d.getNomorRekeningKredit(),
        loan == null ? null : loan.getNomorKontrak(),
        loan == null ? null : loan.getNoReferensiInternal(),
        loan == null ? null : loan.getDebtorId(),
        debtor == null ? null : debtor.getCif(),
        debtor == null ? null : debtor.getNamaLengkap(),
        d.getNominal(),
        d.getMetode(),
        d.getKeterangan(),
        d.getTanggalSetor(),
        d.getStatus(),
        balance == null ? null : balance.getSaldoTitipan(),
        d.getCreatedAt());
  }

  private TellerDepositReversalResponse toReversalResponse(
      TellerDepositReversal r, BigDecimal saldoTitipan) {
    return new TellerDepositReversalResponse(
        r.getId(),
        r.getDepositId(),
        r.getLoanContractId(),
        r.getNominal(),
        r.getAlasan(),
        r.getStatus(),
        r.getCoaDebitId(),
        r.getCoaCreditId(),
        r.getOtorisasiRequestId(),
        saldoTitipan,
        r.getCreatedAt());
  }

  private OtorisasiRequestResponse toRequestResponse(OtorisasiRequest r) {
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
        r.getDecidedAt());
  }
}
