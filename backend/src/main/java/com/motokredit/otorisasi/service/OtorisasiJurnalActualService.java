package com.motokredit.otorisasi.service;

import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.JurnalAttributionHelper;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.eod.domain.LoanFeeAmortStep;
import com.motokredit.eod.repo.LoanFeeAmortStepRepository;
import com.motokredit.loan.domain.ActivationStubJournal;
import com.motokredit.loan.repo.ActivationStubJournalRepository;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.web.dto.OtorisasiJurnalBlockResponse;
import com.motokredit.otorisasi.web.dto.OtorisasiJurnalLineResponse;
import com.motokredit.pembukuan.bdd.domain.TransaksiBdd;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddRepository;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisRepository;
import com.motokredit.transaksi.domain.TransaksiDeposit;
import com.motokredit.transaksi.domain.TransaksiEarlyPayoff;
import com.motokredit.transaksi.domain.TransaksiExpense;
import com.motokredit.transaksi.domain.TransaksiIncome;
import com.motokredit.transaksi.domain.TransaksiKasKasanah;
import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.domain.TransaksiTransfer;
import com.motokredit.transaksi.domain.TransaksiWithdrawal;
import com.motokredit.transaksi.repo.TransaksiDepositRepository;
import com.motokredit.transaksi.repo.TransaksiEarlyPayoffRepository;
import com.motokredit.transaksi.repo.TransaksiExpenseRepository;
import com.motokredit.transaksi.repo.TransaksiIncomeRepository;
import com.motokredit.transaksi.repo.TransaksiKasKasanahRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalRepository;
import com.motokredit.transaksi.repo.TransaksiReversalRepository;
import com.motokredit.transaksi.repo.TransaksiTransferRepository;
import com.motokredit.transaksi.repo.TransaksiWithdrawalRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Baca jurnal ter-post untuk detail otorisasi yang sudah diputus (mode {@code ACTUAL}).
 *
 * <p>Linkage mengikuti konvensi posting yang ada: bukti bisnis via {@code otorisasiRequestId},
 * lalu {@code journal_entries.source_type + source_id}. Tidak menulis jurnal / mengubah posting.
 */
@Service
public class OtorisasiJurnalActualService {

  private static final String MSG_TIDAK_DISETUJUI =
      "Tidak ada jurnal ter-post untuk permintaan yang tidak disetujui.";
  private static final String MSG_TIDAK_DITEMUKAN =
      "Tidak ada jurnal ter-post untuk permintaan ini.";

  private final JournalEntryRepository entryRepository;
  private final JournalLineRepository lineRepository;
  private final ChartOfAccountRepository coaRepository;
  private final ActivationStubJournalRepository stubJournalRepository;
  private final TransaksiDepositRepository depositRepository;
  private final TransaksiWithdrawalRepository withdrawalRepository;
  private final TransaksiTransferRepository transferRepository;
  private final TransaksiIncomeRepository incomeRepository;
  private final TransaksiExpenseRepository expenseRepository;
  private final TransaksiKasKasanahRepository kasKasanahRepository;
  private final TransaksiLedgerLokalRepository ledgerLokalRepository;
  private final TransaksiInventarisRepository inventarisRepository;
  private final TransaksiBddRepository bddRepository;
  private final TransaksiReversalRepository reversalRepository;
  private final TransaksiEarlyPayoffRepository earlyPayoffRepository;
  private final LoanFeeAmortStepRepository amortStepRepository;
  private final UserAccountRepository userAccountRepository;

  public OtorisasiJurnalActualService(
      JournalEntryRepository entryRepository,
      JournalLineRepository lineRepository,
      ChartOfAccountRepository coaRepository,
      ActivationStubJournalRepository stubJournalRepository,
      TransaksiDepositRepository depositRepository,
      TransaksiWithdrawalRepository withdrawalRepository,
      TransaksiTransferRepository transferRepository,
      TransaksiIncomeRepository incomeRepository,
      TransaksiExpenseRepository expenseRepository,
      TransaksiKasKasanahRepository kasKasanahRepository,
      TransaksiLedgerLokalRepository ledgerLokalRepository,
      TransaksiInventarisRepository inventarisRepository,
      TransaksiBddRepository bddRepository,
      TransaksiReversalRepository reversalRepository,
      TransaksiEarlyPayoffRepository earlyPayoffRepository,
      LoanFeeAmortStepRepository amortStepRepository,
      UserAccountRepository userAccountRepository) {
    this.entryRepository = entryRepository;
    this.lineRepository = lineRepository;
    this.coaRepository = coaRepository;
    this.stubJournalRepository = stubJournalRepository;
    this.depositRepository = depositRepository;
    this.withdrawalRepository = withdrawalRepository;
    this.transferRepository = transferRepository;
    this.incomeRepository = incomeRepository;
    this.expenseRepository = expenseRepository;
    this.kasKasanahRepository = kasKasanahRepository;
    this.ledgerLokalRepository = ledgerLokalRepository;
    this.inventarisRepository = inventarisRepository;
    this.bddRepository = bddRepository;
    this.reversalRepository = reversalRepository;
    this.earlyPayoffRepository = earlyPayoffRepository;
    this.amortStepRepository = amortStepRepository;
    this.userAccountRepository = userAccountRepository;
  }

  @Transactional(readOnly = true)
  public OtorisasiJurnalBlockResponse buildForDetail(OtorisasiRequest req) {
    if (req == null) {
      return OtorisasiJurnalBlockResponse.none("Request otorisasi tidak valid.");
    }
    if (!OtorisasiRequestStatus.DISETUJUI.equals(req.getStatus())) {
      return OtorisasiJurnalBlockResponse.none(MSG_TIDAK_DISETUJUI);
    }

    ResolvedSources sources = resolveSources(req);
    if (sources.entries().isEmpty()) {
      return OtorisasiJurnalBlockResponse.none(MSG_TIDAK_DITEMUKAN);
    }
    List<OtorisasiJurnalLineResponse> lines = mapEntries(sources.entries(), sources.groupKeys());
    if (lines.isEmpty()) {
      return OtorisasiJurnalBlockResponse.none(MSG_TIDAK_DITEMUKAN);
    }
    JournalEntry first = sources.entries().get(0);
    Long createdByUserId = first.getCreatedByUserId();
    Long authorizedByUserId = first.getAuthorizedByUserId();
    Map<Long, String> usernameById = loadUsernames(createdByUserId, authorizedByUserId);
    return OtorisasiJurnalBlockResponse.actual(
        lines,
        createdByUserId,
        JurnalAttributionHelper.createdByUsername(createdByUserId, usernameById),
        authorizedByUserId,
        JurnalAttributionHelper.authorizedByUsername(
            createdByUserId, authorizedByUserId, usernameById));
  }

  private Map<Long, String> loadUsernames(Long createdByUserId, Long authorizedByUserId) {
    Set<Long> ids = new HashSet<>();
    if (createdByUserId != null) {
      ids.add(createdByUserId);
    }
    if (authorizedByUserId != null) {
      ids.add(authorizedByUserId);
    }
    if (ids.isEmpty()) {
      return Map.of();
    }
    Map<Long, String> out = new HashMap<>();
    for (UserAccount u : userAccountRepository.findAllById(ids)) {
      if (u.getId() != null && u.getUsername() != null && !u.getUsername().isBlank()) {
        out.put(u.getId(), u.getUsername().trim());
      }
    }
    return out;
  }

  private ResolvedSources resolveSources(OtorisasiRequest req) {
    String jenis = req.getJenis() == null ? "" : req.getJenis().trim();
    if (HakOtorisasiCodes.DROPPING_KREDIT.equals(jenis)) {
      return resolveDropping(req.getId());
    }
    if (HakOtorisasiCodes.OTOR_TRANSAKSI.equals(jenis)) {
      return resolveOtorTransaksi(req.getId());
    }
    if (HakOtorisasiCodes.OTOR_REVERSAL.equals(jenis)) {
      return resolveReversal(req.getId());
    }
    if (HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(jenis)) {
      return resolvePelunasan(req.getId());
    }
    return ResolvedSources.empty();
  }

  private ResolvedSources resolveDropping(Long otorisasiRequestId) {
    List<ActivationStubJournal> stubs =
        stubJournalRepository.findByOtorisasiRequestIdOrderByIdAsc(otorisasiRequestId);
    if (stubs.isEmpty()) {
      return ResolvedSources.empty();
    }
    Map<Long, String> groupBySourceId = new LinkedHashMap<>();
    int pair1Idx = 0;
    List<Long> stubIds = new ArrayList<>(stubs.size());
    for (ActivationStubJournal stub : stubs) {
      stubIds.add(stub.getId());
      String jenis = stub.getJenis() == null ? "STUB" : stub.getJenis();
      if (ActivationStubJournal.JENIS_PAIR1_BIAYA.equals(jenis)) {
        pair1Idx++;
        groupBySourceId.put(stub.getId(), jenis + "#" + pair1Idx);
      } else {
        groupBySourceId.put(stub.getId(), jenis);
      }
    }
    List<JournalEntry> entries =
        entryRepository.findBySourceTypeAndSourceIdInOrderByIdAsc(
            JournalEventTypes.SRC_LOAN_ACTIVATION, stubIds);
    return new ResolvedSources(entries, groupBySourceId);
  }

  private ResolvedSources resolveOtorTransaksi(Long otorisasiRequestId) {
    Optional<TransaksiDeposit> deposit = depositRepository.findByOtorisasiRequestId(otorisasiRequestId);
    if (deposit.isPresent()) {
      return singleSource(
          JournalEventTypes.SRC_TRANSAKSI_DEPOSIT,
          deposit.get().getId(),
          JournalEventTypes.TRANSAKSI_DEPOSIT);
    }
    Optional<TransaksiWithdrawal> withdrawal =
        withdrawalRepository.findByOtorisasiRequestId(otorisasiRequestId);
    if (withdrawal.isPresent()) {
      return singleSource(
          JournalEventTypes.SRC_TRANSAKSI_WITHDRAWAL,
          withdrawal.get().getId(),
          JournalEventTypes.TRANSAKSI_WITHDRAWAL);
    }
    Optional<TransaksiTransfer> transfer =
        transferRepository.findByOtorisasiRequestId(otorisasiRequestId);
    if (transfer.isPresent()) {
      return singleSource(
          JournalEventTypes.SRC_TRANSAKSI_TRANSFER,
          transfer.get().getId(),
          JournalEventTypes.TRANSAKSI_TRANSFER);
    }
    Optional<TransaksiIncome> income = incomeRepository.findByOtorisasiRequestId(otorisasiRequestId);
    if (income.isPresent()) {
      return singleSource(
          JournalEventTypes.SRC_TRANSAKSI_INCOME,
          income.get().getId(),
          JournalEventTypes.TRANSAKSI_INCOME);
    }
    Optional<TransaksiExpense> expense =
        expenseRepository.findByOtorisasiRequestId(otorisasiRequestId);
    if (expense.isPresent()) {
      return singleSource(
          JournalEventTypes.SRC_TRANSAKSI_EXPENSE,
          expense.get().getId(),
          JournalEventTypes.TRANSAKSI_EXPENSE);
    }
    Optional<TransaksiKasKasanah> kas =
        kasKasanahRepository.findByOtorisasiRequestId(otorisasiRequestId);
    if (kas.isPresent()) {
      return singleSource(
          JournalEventTypes.SRC_TRANSAKSI_KAS_KASANAH,
          kas.get().getId(),
          JournalEventTypes.TRANSAKSI_KAS_KASANAH);
    }
    Optional<TransaksiLedgerLokal> ledger =
        ledgerLokalRepository.findByOtorisasiRequestId(otorisasiRequestId);
    if (ledger.isPresent()) {
      return singleSource(
          JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL,
          ledger.get().getId(),
          JournalEventTypes.TRANSAKSI_LEDGER_LOKAL);
    }
    Optional<TransaksiInventaris> inventaris =
        inventarisRepository.findByOtorisasiRequestId(otorisasiRequestId);
    if (inventaris.isPresent()) {
      return singleSource(
          JournalEventTypes.SRC_TRANSAKSI_INVENTARIS,
          inventaris.get().getId(),
          JournalEventTypes.TRANSAKSI_INVENTARIS);
    }
    Optional<TransaksiBdd> bdd = bddRepository.findByOtorisasiRequestId(otorisasiRequestId);
    if (bdd.isPresent()) {
      return singleSource(
          JournalEventTypes.SRC_TRANSAKSI_BDD,
          bdd.get().getId(),
          JournalEventTypes.TRANSAKSI_BDD);
    }
    return ResolvedSources.empty();
  }

  private ResolvedSources resolveReversal(Long otorisasiRequestId) {
    Optional<TransaksiReversal> rev = reversalRepository.findByOtorisasiRequestId(otorisasiRequestId);
    if (rev.isEmpty()) {
      return ResolvedSources.empty();
    }
    return singleSource(
        JournalEventTypes.SRC_TRANSAKSI_REVERSAL,
        rev.get().getId(),
        JournalEventTypes.TRANSAKSI_REVERSAL);
  }

  private ResolvedSources resolvePelunasan(Long otorisasiRequestId) {
    Optional<TransaksiEarlyPayoff> payoff =
        earlyPayoffRepository.findByOtorisasiRequestId(otorisasiRequestId);
    if (payoff.isEmpty()) {
      return ResolvedSources.empty();
    }
    TransaksiEarlyPayoff ep = payoff.get();
    List<JournalEntry> entries =
        new ArrayList<>(
            entryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
                JournalEventTypes.SRC_EARLY_PAYOFF, ep.getId()));

    Map<Long, String> groupBySourceId = new HashMap<>();
    // Amortisasi penutup ikut di-post saat approve (selaras preview Phase 1).
    List<LoanFeeAmortStep> amortSteps =
        amortStepRepository.findByEarlyPayoffIdOrderByIdAsc(ep.getId());
    if (amortSteps == null || amortSteps.isEmpty()) {
      amortSteps =
          amortStepRepository.findByLoanContractIdAndBusinessDateAndJenisOrderByIdAsc(
              ep.getLoanContractId(),
              ep.getTanggalSistem(),
              LoanFeeAmortStep.JENIS_PENUTUP_PELUNASAN);
    }
    if (!amortSteps.isEmpty()) {
      List<Long> stepIds = amortSteps.stream().map(LoanFeeAmortStep::getId).toList();
      List<JournalEntry> amortEntries =
          entryRepository.findBySourceTypeAndSourceIdInOrderByIdAsc(
              JournalEventTypes.SRC_LOAN_FEE_AMORT_STEP, stepIds);
      int n = 0;
      for (LoanFeeAmortStep step : amortSteps) {
        n++;
        groupBySourceId.put(step.getId(), "AMORT_PELUNASAN#" + n);
      }
      entries.addAll(amortEntries);
    }
    return new ResolvedSources(entries, groupBySourceId);
  }

  private ResolvedSources singleSource(String sourceType, Long sourceId, String defaultGroupKey) {
    List<JournalEntry> entries =
        entryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(sourceType, sourceId);
    Map<Long, String> groupKeys = Map.of(sourceId, defaultGroupKey);
    return new ResolvedSources(entries, groupKeys);
  }

  private List<OtorisasiJurnalLineResponse> mapEntries(
      List<JournalEntry> entries, Map<Long, String> groupBySourceId) {
    if (entries.isEmpty()) {
      return List.of();
    }
    List<Long> entryIds = entries.stream().map(JournalEntry::getId).toList();
    List<JournalLine> allLines =
        lineRepository.findByJournalEntryIdInOrderByJournalEntryIdAscLineNoAsc(entryIds);
    Map<Long, List<JournalLine>> linesByEntry = new HashMap<>();
    for (JournalLine ln : allLines) {
      linesByEntry.computeIfAbsent(ln.getJournalEntryId(), k -> new ArrayList<>()).add(ln);
    }

    Map<Long, ChartOfAccount> coaById = new HashMap<>();
    for (ChartOfAccount c : coaRepository.findAll()) {
      coaById.put(c.getId(), c);
    }

    List<OtorisasiJurnalLineResponse> out = new ArrayList<>();
    for (JournalEntry e : entries) {
      String groupKey = resolveGroupKey(e, groupBySourceId);
      for (JournalLine ln : linesByEntry.getOrDefault(e.getId(), List.of())) {
        ChartOfAccount c = coaById.get(ln.getCoaId());
        BigDecimal nominal = ln.getNominal() == null ? BigDecimal.ZERO.setScale(2) : ln.getNominal();
        BigDecimal debit =
            JournalLine.SIDE_DEBET.equals(ln.getSide()) ? nominal : BigDecimal.ZERO.setScale(2);
        BigDecimal kredit =
            JournalLine.SIDE_KREDIT.equals(ln.getSide()) ? nominal : BigDecimal.ZERO.setScale(2);
        out.add(
            new OtorisasiJurnalLineResponse(
                ln.getCoaId(),
                c != null ? c.getKode() : null,
                c != null ? c.getNama() : null,
                ln.getSide(),
                debit,
                kredit,
                nominal,
                ln.getKeteranganSistem(),
                ln.getKeteranganUser(),
                e.getEventType(),
                groupKey,
                ln.getKodeCabang()));
      }
    }
    return out;
  }

  private static String resolveGroupKey(JournalEntry e, Map<Long, String> groupBySourceId) {
    if (e.getSourceId() != null && groupBySourceId != null) {
      String mapped = groupBySourceId.get(e.getSourceId());
      if (mapped != null && !mapped.isBlank()) {
        return mapped;
      }
    }
    return e.getEventType();
  }

  private record ResolvedSources(List<JournalEntry> entries, Map<Long, String> groupKeys) {
    static ResolvedSources empty() {
      return new ResolvedSources(List.of(), Map.of());
    }
  }
}
