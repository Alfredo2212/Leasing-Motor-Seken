package com.motokredit.transaksi.service;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.AutoDebetAllocation;
import com.motokredit.eod.domain.LoanFeeAmortStep;
import com.motokredit.eod.repo.AutoDebetAllocationRepository;
import com.motokredit.eod.repo.ContractEodSnapshotRepository;
import com.motokredit.eod.repo.LoanFeeAmortStepRepository;
import com.motokredit.eod.service.TunggakDendaKolService;
import com.motokredit.loan.domain.ActivationStubJournal;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.domain.LoanFeeAmortState;
import com.motokredit.loan.repo.ActivationStubJournalRepository;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.loan.repo.LoanFeeAmortStateRepository;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.pembukuan.persediaan.repo.PersediaanConvertJejakRepository;
import com.motokredit.transaksi.domain.TransaksiEarlyPayoff;
import com.motokredit.transaksi.repo.TransaksiEarlyPayoffRepository;
import com.motokredit.transaksi.web.dto.TransaksiReversalKomplemenResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Undo komplemen dropping/aktivasi. Reverse hanya jika kontrak belum punya kehidupan setelah
 * aktivasi. Jejak stub ditandai reversed; nomor kontrak/rekening tetap menempel.
 */
@Service
public class TransaksiDroppingReversalKomplemenService {

  public static final String MSG_PENGAJU_TIDAK_DITEMUKAN =
      "Pengaju dropping tidak ditemukan. Tidak dapat menentukan pemilik reversal.";
  public static final String MSG_KONTRAK_BUKAN_ACTIVE =
      "Dropping hanya dapat di-reversal jika kontrak masih ACTIVE karena aktivasi ini.";
  public static final String MSG_SUDAH_REVERSED =
      "Transaksi sudah di-reversal atau status tidak eligible.";
  public static final String MSG_STUB_HILANG =
      "Jejak aktivasi dropping tidak ditemukan; tidak bisa mirror reversal.";
  public static final String MSG_JURNAL_HILANG =
      "Jurnal transaksi sumber tidak ditemukan; tidak bisa mirror reversal.";
  public static final String MSG_EOD_MENYENTUH =
      "Tidak dapat di-reversal karena EOD atau auto debet sudah menyentuh kontrak.";
  public static final String MSG_KEHIDUPAN =
      "Tidak dapat di-reversal karena kontrak sudah punya kehidupan setelah aktivasi.";
  public static final String MSG_BALANCE_HILANG =
      "Saldo kontrak aktivasi tidak ditemukan; reversal dropping ditolak.";
  private final LoanContractRepository loanContractRepository;
  private final ActivationStubJournalRepository stubJournalRepository;
  private final OtorisasiRequestRepository otorisasiRequestRepository;
  private final JournalEntryRepository journalEntryRepository;
  private final ContractBalanceRepository balanceRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final LoanFeeAmortStateRepository amortStateRepository;
  private final LoanFeeAmortStepRepository amortStepRepository;
  private final AutoDebetAllocationRepository allocationRepository;
  private final ContractEodSnapshotRepository contractEodSnapshotRepository;
  private final TunggakDendaKolService tunggakDendaKolService;
  private final PersediaanConvertJejakRepository convertJejakRepository;
  private final TransaksiEarlyPayoffRepository earlyPayoffRepository;

  public TransaksiDroppingReversalKomplemenService(
      LoanContractRepository loanContractRepository,
      ActivationStubJournalRepository stubJournalRepository,
      OtorisasiRequestRepository otorisasiRequestRepository,
      JournalEntryRepository journalEntryRepository,
      ContractBalanceRepository balanceRepository,
      InstallmentScheduleRepository scheduleRepository,
      LoanFeeAmortStateRepository amortStateRepository,
      LoanFeeAmortStepRepository amortStepRepository,
      AutoDebetAllocationRepository allocationRepository,
      ContractEodSnapshotRepository contractEodSnapshotRepository,
      TunggakDendaKolService tunggakDendaKolService,
      PersediaanConvertJejakRepository convertJejakRepository,
      TransaksiEarlyPayoffRepository earlyPayoffRepository) {
    this.loanContractRepository = loanContractRepository;
    this.stubJournalRepository = stubJournalRepository;
    this.otorisasiRequestRepository = otorisasiRequestRepository;
    this.journalEntryRepository = journalEntryRepository;
    this.balanceRepository = balanceRepository;
    this.scheduleRepository = scheduleRepository;
    this.amortStateRepository = amortStateRepository;
    this.amortStepRepository = amortStepRepository;
    this.allocationRepository = allocationRepository;
    this.contractEodSnapshotRepository = contractEodSnapshotRepository;
    this.tunggakDendaKolService = tunggakDendaKolService;
    this.convertJejakRepository = convertJejakRepository;
    this.earlyPayoffRepository = earlyPayoffRepository;
  }

  @Transactional(readOnly = true)
  public DroppingSource resolve(LoanContract loan, String identifier) {
    if (loan == null || loan.getId() == null) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Dropping / aktivasi tidak ditemukan.");
    }
    List<ActivationStubJournal> stubs =
        stubJournalRepository.findByLoanContractIdOrderByIdAsc(loan.getId());
    if (stubs == null || stubs.isEmpty()) {
      throw new ApiException(
          HttpStatus.NOT_FOUND,
          "Dropping / aktivasi tidak ditemukan. Pastikan nomor kontrak atau nomor rekening benar.");
    }
    Long pengajuId = resolvePengajuId(stubs);
    if (pengajuId == null) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_PENGAJU_TIDAK_DITEMUKAN);
    }
    List<JournalEntry> journals = loadActivationJournals(stubs);
    LocalDate tanggal = tanggalAktivasi(journals);
    Instant createdAt = waktuAktivasi(stubs, journals);
    String tampilan =
        identifier != null && !identifier.isBlank()
            ? identifier.trim()
            : firstNonBlank(loan.getNomorKontrak(), loan.getNomorRekeningKredit(), String.valueOf(loan.getId()));
    return new DroppingSource(
        loan.getId(),
        tampilan,
        pengajuId,
        loan.getStatus(),
        tanggal,
        loan.getPlafon() == null ? BigDecimal.ZERO : loan.getPlafon(),
        loan.getNomorRekeningKredit(),
        createdAt);
  }

  @Transactional(readOnly = true)
  public String alasanTidakDapatDiundo(Long loanContractId) {
    if (loanContractId == null) {
      return MSG_STUB_HILANG;
    }
    LoanContract loan = loanContractRepository.findById(loanContractId).orElse(null);
    if (loan == null) {
      return MSG_STUB_HILANG;
    }
    if (LoanContractStatus.REVERSED.equals(loan.getStatus())) {
      return MSG_SUDAH_REVERSED;
    }
    if (!LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
      return MSG_KONTRAK_BUKAN_ACTIVE;
    }
    List<ActivationStubJournal> stubs =
        stubJournalRepository.findByLoanContractIdOrderByIdAsc(loan.getId());
    if (stubs == null || stubs.isEmpty()) {
      return MSG_STUB_HILANG;
    }
    if (stubs.stream().anyMatch(ActivationStubJournal::isReversed)) {
      return MSG_SUDAH_REVERSED;
    }
    if (resolvePengajuId(stubs) == null) {
      return MSG_PENGAJU_TIDAK_DITEMUKAN;
    }
    List<JournalEntry> journals = loadActivationJournals(stubs);
    if (journals.isEmpty() || !setiapStubPunyaJurnal(stubs, journals)) {
      return MSG_JURNAL_HILANG;
    }
    LocalDate tanggal = tanggalAktivasi(journals);
    if (tanggal == null) {
      return MSG_JURNAL_HILANG;
    }
    if (eodAtauAutoDebetMenyentuh(loan.getId(), tanggal)) {
      return MSG_EOD_MENYENTUH;
    }
    if (jadwalSudahHidup(loan.getId()) || amortSudahHidup(loan.getId())) {
      return MSG_KEHIDUPAN;
    }
    if (adaConvertAgunan(loan.getId())) {
      return MSG_KEHIDUPAN;
    }
    ContractBalance balance = balanceRepository.findById(loan.getId()).orElse(null);
    if (balance == null) {
      return MSG_BALANCE_HILANG;
    }
    if (nz(balance.getSaldoBerjalan()).compareTo(nz(loan.getPlafon())) != 0) {
      return MSG_KEHIDUPAN;
    }
    return null;
  }

  @Transactional(readOnly = true)
  public List<TransaksiReversalKomplemenResponse> previewKomplemen(Long loanContractId) {
    List<TransaksiReversalKomplemenResponse> out = new ArrayList<>();
    if (loanContractId == null) {
      return out;
    }
    LoanContract loan = loanContractRepository.findById(loanContractId).orElse(null);
    if (loan == null) {
      return out;
    }
    out.add(
        new TransaksiReversalKomplemenResponse(
            "Status kontrak", loan.getStatus(), LoanContractStatus.REVERSED));
    out.add(
        new TransaksiReversalKomplemenResponse(
            "Nomor kontrak / rekening",
            firstNonBlank(loan.getNomorKontrak(), loan.getNomorRekeningKredit(), "-"),
            "tetap menempel, tidak dipakai ulang"));
    List<InstallmentSchedule> jadwal =
        scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loan.getId());
    int n = jadwal == null ? 0 : jadwal.size();
    out.add(
        new TransaksiReversalKomplemenResponse(
            "Jadwal angsuran", n + " baris", "dihapus"));
    out.add(
        new TransaksiReversalKomplemenResponse(
            "Saldo kontrak aktivasi", "ada", "dihapus jika belum ada mutasi titipan"));
    out.add(
        new TransaksiReversalKomplemenResponse(
            "Saldo PPKA tercatat",
            loan.getSaldoPpkaTercatat() == null ? "-" : loan.getSaldoPpkaTercatat().toPlainString(),
            "0 / nilai sebelum drop"));
    out.add(
        new TransaksiReversalKomplemenResponse(
            "Seed amortisasi biaya",
            "ada",
            amortStepRepository.findByLoanContractIdOrderByIdAsc(loan.getId()).isEmpty()
                ? "dibatalkan"
                : "dibatalkan; sisa menjadi 0, jejak amortisasi pelunasan tetap disimpan"));
    out.add(
        new TransaksiReversalKomplemenResponse(
            "Stub aktivasi", "hidup", "ditandai reversed"));
    out.add(
        new TransaksiReversalKomplemenResponse(
            "KOL CIF", "termasuk kontrak ini", "dihitung ulang tanpa kontrak ini"));
    return out;
  }

  @Transactional(readOnly = true)
  public List<JournalEntry> loadActivationJournals(Long loanContractId) {
    if (loanContractId == null) {
      return List.of();
    }
    return loadActivationJournals(
        stubJournalRepository.findByLoanContractIdOrderByIdAsc(loanContractId));
  }

  /**
   * Kembalikan komplemen ke kondisi sebelum Setuju. Nomor kontrak/rekening tidak dilepas. Gagal →
   * exception, reverse utuh rollback.
   */
  @Transactional
  public void undo(Long loanContractId) {
    String blocked = alasanTidakDapatDiundo(loanContractId);
    if (blocked != null) {
      throw new ApiException(HttpStatus.CONFLICT, blocked);
    }
    LoanContract loan =
        loanContractRepository
            .findByIdForUpdate(loanContractId)
            .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, MSG_STUB_HILANG));
    ContractBalance balance =
        balanceRepository
            .findById(loan.getId())
            .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, MSG_BALANCE_HILANG));

    List<InstallmentSchedule> jadwal =
        scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loan.getId());
    if (jadwal != null && !jadwal.isEmpty()) {
      scheduleRepository.deleteAll(jadwal);
    }

    List<LoanFeeAmortState> states =
        amortStateRepository.findByLoanContractIdOrderByIdAsc(loan.getId());
    if (states != null && !states.isEmpty()) {
      // State yang dirujuk step audit tidak boleh dihapus (FK); cukup dinolkan.
      Set<Long> dirujukStep =
          amortStepRepository.findByLoanContractIdOrderByIdAsc(loan.getId()).stream()
              .map(LoanFeeAmortStep::getLoanFeeAmortStateId)
              .collect(Collectors.toSet());
      List<LoanFeeAmortState> dihapus = new ArrayList<>();
      for (LoanFeeAmortState state : states) {
        if (dirujukStep.contains(state.getId())) {
          state.setSisaBelumDiamor(BigDecimal.ZERO);
          state.touchUpdatedAt();
          amortStateRepository.save(state);
        } else {
          dihapus.add(state);
        }
      }
      amortStateRepository.deleteAll(dihapus);
    }

    balanceRepository.delete(balance);

    List<ActivationStubJournal> stubs =
        stubJournalRepository.findByLoanContractIdOrderByIdAsc(loan.getId());
    for (ActivationStubJournal stub : stubs) {
      stub.setReversed(true);
    }
    stubJournalRepository.saveAll(stubs);

    loan.setStatus(LoanContractStatus.REVERSED);
    loan.setSaldoPpkaTercatat(null);
    loan.setKolSaatIni(null);
    loan.touchUpdatedAt();
    loanContractRepository.save(loan);
    tunggakDendaKolService.refreshKolCifAfterLeftActive(loan);
  }

  public Instant waktuAktivasiUntukTurunan(Long loanContractId) {
    List<ActivationStubJournal> stubs =
        stubJournalRepository.findByLoanContractIdOrderByIdAsc(loanContractId);
    return waktuAktivasi(stubs, loadActivationJournals(stubs));
  }

  private List<JournalEntry> loadActivationJournals(List<ActivationStubJournal> stubs) {
    List<JournalEntry> entries = new ArrayList<>();
    if (stubs == null || stubs.isEmpty()) {
      return entries;
    }
    List<Long> stubIds = new ArrayList<>();
    for (ActivationStubJournal stub : stubs) {
      if (stub != null && stub.getId() != null) {
        stubIds.add(stub.getId());
      }
    }
    if (stubIds.isEmpty()) {
      return entries;
    }
    entries.addAll(
        journalEntryRepository.findBySourceTypeAndSourceIdInOrderByIdAsc(
            JournalEventTypes.SRC_LOAN_ACTIVATION, stubIds));
    return entries;
  }

  private Long resolvePengajuId(List<ActivationStubJournal> stubs) {
    Long requestId = null;
    for (ActivationStubJournal stub : stubs) {
      if (stub == null || stub.getOtorisasiRequestId() == null) {
        continue;
      }
      if (requestId == null) {
        requestId = stub.getOtorisasiRequestId();
      } else if (!requestId.equals(stub.getOtorisasiRequestId())) {
        return null;
      }
    }
    if (requestId == null) {
      return null;
    }
    return otorisasiRequestRepository
        .findById(requestId)
        .map(OtorisasiRequest::getUserPengajuId)
        .orElse(null);
  }

  private static boolean setiapStubPunyaJurnal(
      List<ActivationStubJournal> stubs, List<JournalEntry> journals) {
    for (ActivationStubJournal stub : stubs) {
      if (stub == null || stub.getId() == null) {
        return false;
      }
      boolean found = false;
      for (JournalEntry journal : journals) {
        if (journal != null && stub.getId().equals(journal.getSourceId())) {
          found = true;
          break;
        }
      }
      if (!found) {
        return false;
      }
    }
    return true;
  }

  private static LocalDate tanggalAktivasi(List<JournalEntry> journals) {
    LocalDate tanggal = null;
    if (journals == null) {
      return null;
    }
    for (JournalEntry journal : journals) {
      if (journal == null || journal.getBusinessDate() == null) {
        continue;
      }
      if (JournalEventTypes.LOAN_DISBURSED.equals(journal.getEventType())) {
        return journal.getBusinessDate();
      }
      if (tanggal == null) {
        tanggal = journal.getBusinessDate();
      }
    }
    return tanggal;
  }

  private static Instant waktuAktivasi(
      List<ActivationStubJournal> stubs, List<JournalEntry> journals) {
    Instant waktu = null;
    if (journals != null) {
      for (JournalEntry journal : journals) {
        if (journal != null && journal.getCreatedAt() != null) {
          if (waktu == null || journal.getCreatedAt().isBefore(waktu)) {
            waktu = journal.getCreatedAt();
          }
        }
      }
    }
    if (waktu != null) {
      return waktu;
    }
    if (stubs != null) {
      for (ActivationStubJournal stub : stubs) {
        if (stub != null && stub.getCreatedAt() != null) {
          if (waktu == null || stub.getCreatedAt().isBefore(waktu)) {
            waktu = stub.getCreatedAt();
          }
        }
      }
    }
    return waktu;
  }

  private boolean eodAtauAutoDebetMenyentuh(Long loanContractId, LocalDate tanggalAktivasi) {
    if (contractEodSnapshotRepository
        .findByLoanContractIdAndBusinessDate(loanContractId, tanggalAktivasi)
        .isPresent()) {
      return true;
    }
    for (LoanFeeAmortStep step :
        amortStepRepository.findByLoanContractIdOrderByIdAsc(loanContractId)) {
      if (!isJejakPelunasanReversed(step)) {
        return true;
      }
    }
    List<AutoDebetAllocation> alokasi =
        allocationRepository.findByLoanContractIdOrderByBusinessDateAscIdAsc(loanContractId);
    if (alokasi != null && !alokasi.isEmpty()) {
      return true;
    }
    List<JournalEntry> journals =
        journalEntryRepository.findByLoanContractIdOrderByIdAsc(loanContractId);
    if (journals == null) {
      return false;
    }
    for (JournalEntry journal : journals) {
      if (journal == null) {
        continue;
      }
      if (isEodJournal(journal)) {
        return true;
      }
    }
    return false;
  }

  /** Step audit dari pelunasan yang terbukti sudah di-reverse; bukan aktivitas EOD. */
  private boolean isJejakPelunasanReversed(LoanFeeAmortStep step) {
    return step.getEarlyPayoffId() != null
        && step.getEodRunId() == null
        && LoanFeeAmortStep.JENIS_PENUTUP_PELUNASAN.equals(step.getJenis())
        && earlyPayoffRepository
            .findById(step.getEarlyPayoffId())
            .filter(p -> TransaksiEarlyPayoff.STATUS_REVERSED.equals(p.getStatus()))
            .isPresent();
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
            && (JournalEventTypes.SRC_EOD_CLOSEOUT.equals(source) || journal.getEodRunId() != null));
  }

  private boolean jadwalSudahHidup(Long loanContractId) {
    List<InstallmentSchedule> rows =
        scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loanContractId);
    if (rows == null || rows.isEmpty()) {
      return true;
    }
    for (InstallmentSchedule row : rows) {
      if (row == null) {
        return true;
      }
      if (InstallmentStatus.PARTIAL.equals(row.getStatus())
          || InstallmentStatus.PAID.equals(row.getStatus())) {
        return true;
      }
      if (nz(row.getDenda()).compareTo(BigDecimal.ZERO) != 0) {
        return true;
      }
      if (row.getHariTunggak() > 0 || row.getHariTunggakLibur() > 0) {
        return true;
      }
      if (nz(row.getSisaPokok()).compareTo(nz(row.getPokok())) != 0
          || nz(row.getSisaBunga()).compareTo(nz(row.getBunga())) != 0) {
        return true;
      }
    }
    return false;
  }

  private boolean amortSudahHidup(Long loanContractId) {
    List<LoanFeeAmortState> states =
        amortStateRepository.findByLoanContractIdOrderByIdAsc(loanContractId);
    if (states == null) {
      return false;
    }
    for (LoanFeeAmortState state : states) {
      if (state == null) {
        continue;
      }
      if (state.getJumlahStepSudah() > 0) {
        return true;
      }
      if (nz(state.getSisaBelumDiamor()).compareTo(nz(state.getNominalAwal())) != 0) {
        return true;
      }
    }
    return false;
  }

  private boolean adaConvertAgunan(Long loanContractId) {
    List<JournalEntry> journals =
        journalEntryRepository.findByLoanContractIdOrderByIdAsc(loanContractId);
    if (journals == null) {
      return false;
    }
    for (JournalEntry journal : journals) {
      if (journal == null) {
        continue;
      }
      if ((JournalEventTypes.PERSEDIAAN_CONVERT.equals(journal.getEventType())
              || JournalEventTypes.SRC_PERSEDIAAN_CONVERT.equals(journal.getSourceType()))
          && !convertJejakRepository.existsByJournalEntryIdAndReversedTrue(journal.getId())) {
        return true;
      }
    }
    return false;
  }

  private static BigDecimal nz(BigDecimal value) {
    return value == null ? BigDecimal.ZERO : value;
  }

  private static String firstNonBlank(String a, String b, String c) {
    if (a != null && !a.isBlank()) {
      return a;
    }
    if (b != null && !b.isBlank()) {
      return b;
    }
    return c;
  }

  public record DroppingSource(
      Long loanContractId,
      String identifier,
      Long pengajuId,
      String status,
      LocalDate tanggal,
      BigDecimal plafon,
      String nomorRekening,
      Instant createdAt) {}
}
