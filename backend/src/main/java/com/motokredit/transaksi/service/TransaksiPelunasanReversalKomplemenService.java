package com.motokredit.transaksi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.AutoDebetAllocation;
import com.motokredit.eod.domain.EodRun;
import com.motokredit.eod.domain.LoanFeeAmortStep;
import com.motokredit.eod.repo.AutoDebetAllocationRepository;
import com.motokredit.eod.repo.ContractEodSnapshotRepository;
import com.motokredit.eod.repo.EodRunRepository;
import com.motokredit.eod.repo.LoanFeeAmortStepRepository;
import com.motokredit.eod.service.TunggakDendaKolService;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.domain.LoanFeeAmortState;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.loan.repo.LoanFeeAmortStateRepository;
import com.motokredit.transaksi.domain.TransaksiEarlyPayoff;
import com.motokredit.transaksi.domain.TransaksiEarlyPayoffSnapshot;
import com.motokredit.transaksi.repo.TransaksiEarlyPayoffSnapshotRepository;
import com.motokredit.transaksi.web.dto.TransaksiReversalKomplemenResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Snapshot + undo komplemen pelunasan dipercepat. Reverse data lama tanpa snapshot ditolak.
 * Pair 2 payoff dikenali lewat {@code loan_fee_amort_steps.early_payoff_id} + jenis
 * {@code PENUTUP_PELUNASAN}, bukan jurnal EOD.
 */
@Service
public class TransaksiPelunasanReversalKomplemenService {

  public static final String MSG_SNAPSHOT_HILANG =
      "Pelunasan ini tidak punya snapshot sebelum lunas; reversal data lama ditolak.";
  public static final String MSG_KONTRAK_BUKAN_PAID_OFF =
      "Kontrak tidak lagi lunas karena pelunasan ini.";
  public static final String MSG_EOD_HARI_SAMA =
      "Tidak dapat di-reversal karena EOD hari yang sama sudah menyentuh kontrak/PPKA/KOL.";
  public static final String MSG_AMORT_TIDAK_PASTI =
      "Tidak dapat di-reversal: sisa amortisasi biaya sebelum pelunasan tidak dapat dipastikan.";

  private final TransaksiEarlyPayoffSnapshotRepository snapshotRepository;
  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final LoanFeeAmortStateRepository amortStateRepository;
  private final LoanFeeAmortStepRepository amortStepRepository;
  private final AutoDebetAllocationRepository allocationRepository;
  private final JournalEntryRepository journalEntryRepository;
  private final EodRunRepository eodRunRepository;
  private final ContractEodSnapshotRepository contractEodSnapshotRepository;
  private final TunggakDendaKolService tunggakDendaKolService;
  private final ObjectMapper objectMapper;

  public TransaksiPelunasanReversalKomplemenService(
      TransaksiEarlyPayoffSnapshotRepository snapshotRepository,
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      InstallmentScheduleRepository scheduleRepository,
      LoanFeeAmortStateRepository amortStateRepository,
      LoanFeeAmortStepRepository amortStepRepository,
      AutoDebetAllocationRepository allocationRepository,
      JournalEntryRepository journalEntryRepository,
      EodRunRepository eodRunRepository,
      ContractEodSnapshotRepository contractEodSnapshotRepository,
      TunggakDendaKolService tunggakDendaKolService,
      ObjectMapper objectMapper) {
    this.snapshotRepository = snapshotRepository;
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.scheduleRepository = scheduleRepository;
    this.amortStateRepository = amortStateRepository;
    this.amortStepRepository = amortStepRepository;
    this.allocationRepository = allocationRepository;
    this.journalEntryRepository = journalEntryRepository;
    this.eodRunRepository = eodRunRepository;
    this.contractEodSnapshotRepository = contractEodSnapshotRepository;
    this.tunggakDendaKolService = tunggakDendaKolService;
    this.objectMapper = objectMapper;
  }

  /** Tulis snapshot sebelum saldo/jadwal/kontrak diubah. Idempotent per bukti pelunasan. */
  @Transactional
  public void captureBeforePosted(
      TransaksiEarlyPayoff pending, LoanContract loan, ContractBalance balance) {
    if (pending == null || pending.getId() == null || loan == null || balance == null) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Snapshot pelunasan tidak dapat ditulis: data posting tidak lengkap.");
    }
    if (snapshotRepository.existsById(pending.getId())) {
      return;
    }
    List<InstallmentSchedule> rows =
        scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loan.getId());
    List<LoanFeeAmortState> states =
        amortStateRepository.findByLoanContractIdOrderByIdAsc(loan.getId());

    TransaksiEarlyPayoffSnapshot snap = new TransaksiEarlyPayoffSnapshot();
    snap.setEarlyPayoffId(pending.getId());
    snap.setLoanContractId(loan.getId());
    snap.setSaldoTitipan(nz(balance.getSaldoTitipan()));
    snap.setSaldoBerjalan(nz(balance.getSaldoBerjalan()));
    snap.setSaldoPpkaTercatat(nz(loan.getSaldoPpkaTercatat()));
    snap.setStatusKontrak(loan.getStatus());
    snap.setKolSaatIni(loan.getKolSaatIni());
    snap.setKolCif(loan.getKolCif());
    snap.setJadwalJson(writeJson(toJadwalRows(rows)));
    snap.setAmortJson(writeJson(toAmortRows(states)));
    snapshotRepository.save(snap);
  }

  @Transactional(readOnly = true)
  public String alasanTidakDapatDiundo(TransaksiEarlyPayoff payoff) {
    if (payoff == null || payoff.getId() == null) {
      return MSG_SNAPSHOT_HILANG;
    }
    TransaksiEarlyPayoffSnapshot snap = snapshotRepository.findById(payoff.getId()).orElse(null);
    if (snap == null) {
      return MSG_SNAPSHOT_HILANG;
    }
    LoanContract loan = loanContractRepository.findById(payoff.getLoanContractId()).orElse(null);
    if (loan == null || !LoanContractStatus.PAID_OFF.equals(loan.getStatus())) {
      return MSG_KONTRAK_BUKAN_PAID_OFF;
    }
    if (eodSudahJalanSetelahPelunasan(payoff)) {
      return MSG_EOD_HARI_SAMA;
    }
    try {
      readJadwal(snap);
      readAmort(snap);
    } catch (ApiException ex) {
      return ex.getMessage();
    }
    if (!pair2PayoffDapatDipisah(payoff, snap)) {
      return MSG_AMORT_TIDAK_PASTI;
    }
    return null;
  }

  @Transactional(readOnly = true)
  public List<TransaksiReversalKomplemenResponse> previewKomplemen(TransaksiEarlyPayoff payoff) {
    List<TransaksiReversalKomplemenResponse> out = new ArrayList<>();
    if (payoff == null || payoff.getId() == null) {
      return out;
    }
    out.add(
        new TransaksiReversalKomplemenResponse(
            "Status pelunasan", payoff.getStatus(), TransaksiEarlyPayoff.STATUS_REVERSED));
    LoanContract loan =
        payoff.getLoanContractId() == null
            ? null
            : loanContractRepository.findById(payoff.getLoanContractId()).orElse(null);
    ContractBalance balance =
        payoff.getLoanContractId() == null
            ? null
            : balanceRepository.findById(payoff.getLoanContractId()).orElse(null);
    TransaksiEarlyPayoffSnapshot snap = snapshotRepository.findById(payoff.getId()).orElse(null);
    if (loan != null) {
      out.add(
          new TransaksiReversalKomplemenResponse(
              "Status kontrak",
              loan.getStatus(),
              snap != null && snap.getStatusKontrak() != null
                  ? snap.getStatusKontrak()
                  : LoanContractStatus.ACTIVE));
      out.add(
          new TransaksiReversalKomplemenResponse(
              "Saldo PPKA tercatat",
              money(loan.getSaldoPpkaTercatat()),
              snap == null ? "snapshot tidak ada" : money(snap.getSaldoPpkaTercatat())));
    }
    if (balance != null) {
      out.add(
          new TransaksiReversalKomplemenResponse(
              "Saldo titipan",
              money(balance.getSaldoTitipan()),
              snap == null ? "snapshot tidak ada" : money(snap.getSaldoTitipan())));
      out.add(
          new TransaksiReversalKomplemenResponse(
              "Saldo berjalan",
              money(balance.getSaldoBerjalan()),
              snap == null ? "snapshot tidak ada" : money(snap.getSaldoBerjalan())));
    }
    out.add(
        new TransaksiReversalKomplemenResponse(
            "Jadwal angsuran",
            "status setelah pelunasan",
            snap == null ? "snapshot tidak ada" : "dikembalikan ke snapshot sebelum lunas"));
    out.add(
        new TransaksiReversalKomplemenResponse(
            "Alokasi pelunasan dipercepat", "tercatat", "dibatalkan"));
    out.add(
        new TransaksiReversalKomplemenResponse(
            "KOL CIF", "setelah pelunasan", "dihitung ulang setelah kontrak aktif kembali"));
    return out;
  }

  private static String money(BigDecimal value) {
    return value == null ? "-" : value.toPlainString();
  }

  @Transactional(readOnly = true)
  public List<JournalEntry> loadPayoffJournals(TransaksiEarlyPayoff payoff) {
    List<JournalEntry> entries = new ArrayList<>();
    if (payoff == null || payoff.getId() == null) {
      return entries;
    }
    entries.addAll(
        journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_EARLY_PAYOFF, payoff.getId()));
    List<LoanFeeAmortStep> steps = resolvePair2Steps(payoff);
    if (!steps.isEmpty()) {
      List<Long> stepIds = steps.stream().map(LoanFeeAmortStep::getId).toList();
      entries.addAll(
          journalEntryRepository.findBySourceTypeAndSourceIdInOrderByIdAsc(
              JournalEventTypes.SRC_LOAN_FEE_AMORT_STEP, stepIds));
    }
    entries.sort((a, b) -> Long.compare(idOrZero(a), idOrZero(b)));
    return entries;
  }

  /**
   * Kembalikan komplemen ke snapshot. Gagal → exception, reverse utuh rollback. Tidak menulis
   * jurnal lawan.
   */
  @Transactional
  public void undo(TransaksiEarlyPayoff payoff) {
    String blocked = alasanTidakDapatDiundo(payoff);
    if (blocked != null) {
      throw new ApiException(HttpStatus.CONFLICT, blocked);
    }
    TransaksiEarlyPayoffSnapshot snap =
        snapshotRepository
            .findById(payoff.getId())
            .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, MSG_SNAPSHOT_HILANG));
    LoanContract loan =
        loanContractRepository
            .findById(payoff.getLoanContractId())
            .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "Kredit tidak ditemukan."));
    ContractBalance balance =
        balanceRepository
            .findById(loan.getId())
            .orElseThrow(
                () -> new ApiException(HttpStatus.CONFLICT, "Saldo kontrak tidak ditemukan."));

    BigDecimal titipanPulih = nz(balance.getSaldoTitipan()).add(nz(payoff.getTotal()));
    if (titipanPulih.compareTo(nz(snap.getSaldoTitipan())) != 0) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Saldo titipan setelah pelunasan tidak cocok dengan snapshot; reversal ditolak.");
    }
    balance.setSaldoTitipan(snap.getSaldoTitipan());
    balance.setSaldoBerjalan(snap.getSaldoBerjalan());
    balance.touchUpdatedAt();
    balanceRepository.save(balance);

    restoreJadwal(loan.getId(), readJadwal(snap));
    restoreAmort(loan.getId(), payoff, readAmort(snap));
    hapusAlokasiPelunasan(payoff);

    loan.setStatus(LoanContractStatus.ACTIVE);
    loan.setSaldoPpkaTercatat(snap.getSaldoPpkaTercatat());
    loan.setKolSaatIni(snap.getKolSaatIni());
    loan.touchUpdatedAt();
    loanContractRepository.save(loan);
    tunggakDendaKolService.refreshKolCifAfterReenterActive(loan);
  }

  private void restoreJadwal(Long loanContractId, List<JadwalSnap> snaps) {
    List<InstallmentSchedule> rows =
        scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loanContractId);
    Map<Long, InstallmentSchedule> byId = new HashMap<>();
    for (InstallmentSchedule row : rows) {
      byId.put(row.getId(), row);
    }
    if (byId.size() != snaps.size()) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Jadwal angsuran tidak cocok dengan snapshot pelunasan; reversal ditolak.");
    }
    for (JadwalSnap snap : snaps) {
      InstallmentSchedule row = byId.get(snap.id());
      if (row == null) {
        throw new ApiException(
            HttpStatus.CONFLICT,
            "Jadwal angsuran tidak cocok dengan snapshot pelunasan; reversal ditolak.");
      }
      row.setStatus(snap.status());
      row.setSisaPokok(snap.sisaPokok());
      row.setSisaBunga(snap.sisaBunga());
      row.setDenda(snap.denda());
    }
    scheduleRepository.saveAll(rows);
  }

  private void restoreAmort(Long loanContractId, TransaksiEarlyPayoff payoff, List<AmortSnap> snaps) {
    List<LoanFeeAmortState> states =
        amortStateRepository.findByLoanContractIdOrderByIdAsc(loanContractId);
    Map<Long, LoanFeeAmortState> byId = new HashMap<>();
    for (LoanFeeAmortState state : states) {
      byId.put(state.getId(), state);
    }
    if (byId.size() != snaps.size()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_AMORT_TIDAK_PASTI);
    }
    for (AmortSnap snap : snaps) {
      LoanFeeAmortState state = byId.get(snap.stateId());
      if (state == null) {
        throw new ApiException(HttpStatus.CONFLICT, MSG_AMORT_TIDAK_PASTI);
      }
      state.setSisaBelumDiamor(snap.sisaBelumDiamor());
      state.setJumlahStepSudah(snap.jumlahStepSudah());
      state.setBarisJtoTerakhirAmor(snap.barisJtoTerakhirAmor());
      state.touchUpdatedAt();
    }
    amortStateRepository.saveAll(states);
    // Step Pair 2 tetap sebagai jejak audit; jurnal asli tidak dihapus.
    if (!pair2PayoffDapatDipisah(payoff, null)) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_AMORT_TIDAK_PASTI);
    }
  }

  private void hapusAlokasiPelunasan(TransaksiEarlyPayoff payoff) {
    List<AutoDebetAllocation> rows =
        allocationRepository.findByLoanContractIdAndSumberAndBusinessDate(
            payoff.getLoanContractId(),
            AutoDebetAllocation.SUMBER_PELUNASAN_DIPERCEPAT,
            payoff.getTanggalSistem());
    if (rows != null && !rows.isEmpty()) {
      allocationRepository.deleteAll(rows);
    }
  }

  private boolean eodSudahJalanSetelahPelunasan(TransaksiEarlyPayoff payoff) {
    if (payoff.getTanggalSistem() == null) {
      return true;
    }
    if (eodRunRepository.existsByBusinessDateAndStatus(
        payoff.getTanggalSistem(), EodRun.STATUS_SUCCESS)) {
      return true;
    }
    if (contractEodSnapshotRepository
        .findByLoanContractIdAndBusinessDate(payoff.getLoanContractId(), payoff.getTanggalSistem())
        .isPresent()) {
      return true;
    }
    Instant postedAt = payoff.getUpdatedAt() != null ? payoff.getUpdatedAt() : payoff.getCreatedAt();
    List<JournalEntry> journals =
        journalEntryRepository.findByLoanContractIdOrderByIdAsc(payoff.getLoanContractId());
    if (journals == null) {
      return false;
    }
    for (JournalEntry journal : journals) {
      if (journal == null || journal.getBusinessDate() == null) {
        continue;
      }
      if (!payoff.getTanggalSistem().equals(journal.getBusinessDate())) {
        continue;
      }
      if (postedAt != null
          && journal.getCreatedAt() != null
          && journal.getCreatedAt().isBefore(postedAt)) {
        continue;
      }
      if (isEodJournal(journal)) {
        return true;
      }
    }
    return false;
  }

  private static boolean isEodJournal(JournalEntry journal) {
    if (journal.getEodRunId() != null) {
      return true;
    }
    String event = journal.getEventType();
    String source = journal.getSourceType();
    return JournalEventTypes.SRC_EOD_PPKA.equals(source)
        || JournalEventTypes.SRC_EOD_CLOSEOUT.equals(source)
        || JournalEventTypes.SRC_AUTO_DEBET.equals(source)
        || JournalEventTypes.AUTO_DEBET_POKOK.equals(event)
        || JournalEventTypes.AUTO_DEBET_BUNGA.equals(event)
        || JournalEventTypes.AUTO_DEBET_DENDA.equals(event)
        || (JournalEventTypes.PPKA_ADJUST.equals(event)
            && JournalEventTypes.SRC_EOD_PPKA.equals(source))
        || (JournalEventTypes.LOAN_FEE_AMORT.equals(event)
            && (JournalEventTypes.SRC_EOD_CLOSEOUT.equals(source)
                || journal.getEodRunId() != null));
  }

  /**
   * Pair 2 payoff harus tertaut ke bukti ini. Data baru: {@code early_payoff_id}. Jika state
   * snapshot punya sisa &gt; 0 tetapi step tertaut tidak ada, reverse ditolak.
   */
  private boolean pair2PayoffDapatDipisah(
      TransaksiEarlyPayoff payoff, TransaksiEarlyPayoffSnapshot snap) {
    List<AmortSnap> amort;
    try {
      amort =
          snap != null
              ? readAmort(snap)
              : snapshotRepository
                  .findById(payoff.getId())
                  .map(this::readAmort)
                  .orElse(List.of());
    } catch (ApiException ex) {
      return false;
    }
    boolean adaSisa = false;
    for (AmortSnap row : amort) {
      if (row.sisaBelumDiamor() != null && row.sisaBelumDiamor().compareTo(BigDecimal.ZERO) > 0) {
        adaSisa = true;
        break;
      }
    }
    if (!adaSisa) {
      return true;
    }
    List<LoanFeeAmortStep> linked = amortStepRepository.findByEarlyPayoffIdOrderByIdAsc(payoff.getId());
    if (linked != null && !linked.isEmpty()) {
      for (LoanFeeAmortStep step : linked) {
        if (!LoanFeeAmortStep.JENIS_PENUTUP_PELUNASAN.equals(step.getJenis())) {
          return false;
        }
        if (step.getEodRunId() != null) {
          return false;
        }
      }
      return true;
    }
    return false;
  }

  private List<LoanFeeAmortStep> resolvePair2Steps(TransaksiEarlyPayoff payoff) {
    List<LoanFeeAmortStep> linked =
        amortStepRepository.findByEarlyPayoffIdOrderByIdAsc(payoff.getId());
    if (linked != null && !linked.isEmpty()) {
      return linked.stream()
          .filter(s -> LoanFeeAmortStep.JENIS_PENUTUP_PELUNASAN.equals(s.getJenis()))
          .filter(s -> s.getEodRunId() == null)
          .toList();
    }
    return List.of();
  }

  private List<JadwalSnap> toJadwalRows(List<InstallmentSchedule> rows) {
    List<JadwalSnap> out = new ArrayList<>();
    if (rows == null) {
      return out;
    }
    for (InstallmentSchedule row : rows) {
      out.add(
          new JadwalSnap(
              row.getId(),
              row.getNoAngsuran(),
              row.getStatus(),
              nz(row.getSisaPokok()),
              nz(row.getSisaBunga()),
              nz(row.getDenda())));
    }
    return out;
  }

  private List<AmortSnap> toAmortRows(List<LoanFeeAmortState> states) {
    List<AmortSnap> out = new ArrayList<>();
    if (states == null) {
      return out;
    }
    for (LoanFeeAmortState state : states) {
      out.add(
          new AmortSnap(
              state.getId(),
              nz(state.getSisaBelumDiamor()),
              state.getJumlahStepSudah(),
              state.getBarisJtoTerakhirAmor()));
    }
    return out;
  }

  private List<JadwalSnap> readJadwal(TransaksiEarlyPayoffSnapshot snap) {
    try {
      List<JadwalSnap> rows =
          objectMapper.readValue(snap.getJadwalJson(), new TypeReference<List<JadwalSnap>>() {});
      return rows == null ? List.of() : rows;
    } catch (JsonProcessingException e) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Snapshot jadwal pelunasan rusak; reversal ditolak.");
    }
  }

  private List<AmortSnap> readAmort(TransaksiEarlyPayoffSnapshot snap) {
    try {
      List<AmortSnap> rows =
          objectMapper.readValue(snap.getAmortJson(), new TypeReference<List<AmortSnap>>() {});
      return rows == null ? List.of() : rows;
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_AMORT_TIDAK_PASTI);
    }
  }

  private String writeJson(Object value) {
    try {
      return objectMapper.writeValueAsString(value);
    } catch (JsonProcessingException e) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Snapshot pelunasan gagal ditulis.");
    }
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }

  private static long idOrZero(JournalEntry entry) {
    return entry == null || entry.getId() == null ? 0L : entry.getId();
  }

  public record JadwalSnap(
      Long id,
      int noAngsuran,
      String status,
      BigDecimal sisaPokok,
      BigDecimal sisaBunga,
      BigDecimal denda) {}

  public record AmortSnap(
      Long stateId, BigDecimal sisaBelumDiamor, int jumlahStepSudah, int barisJtoTerakhirAmor) {}
}
