package com.motokredit.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.motokredit.loan.domain.InstallmentStatus;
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
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransaksiPelunasanReversalKomplemenServiceTest {

  private static final long PAYOFF_ID = 41L;
  private static final long CONTRACT_ID = 21L;
  private static final LocalDate SYSTEM_DATE = LocalDate.of(2026, 12, 22);

  @Mock private TransaksiEarlyPayoffSnapshotRepository snapshotRepository;
  @Mock private LoanContractRepository loanContractRepository;
  @Mock private ContractBalanceRepository balanceRepository;
  @Mock private InstallmentScheduleRepository scheduleRepository;
  @Mock private LoanFeeAmortStateRepository amortStateRepository;
  @Mock private LoanFeeAmortStepRepository amortStepRepository;
  @Mock private AutoDebetAllocationRepository allocationRepository;
  @Mock private JournalEntryRepository journalEntryRepository;
  @Mock private EodRunRepository eodRunRepository;
  @Mock private ContractEodSnapshotRepository contractEodSnapshotRepository;
  @Mock private TunggakDendaKolService tunggakDendaKolService;

  private TransaksiPelunasanReversalKomplemenService service;
  private final ObjectMapper objectMapper = new ObjectMapper();

  @BeforeEach
  void setUp() {
    service =
        new TransaksiPelunasanReversalKomplemenService(
            snapshotRepository,
            loanContractRepository,
            balanceRepository,
            scheduleRepository,
            amortStateRepository,
            amortStepRepository,
            allocationRepository,
            journalEntryRepository,
            eodRunRepository,
            contractEodSnapshotRepository,
            tunggakDendaKolService,
            objectMapper);
    when(eodRunRepository.existsByBusinessDateAndStatus(SYSTEM_DATE, EodRun.STATUS_SUCCESS))
        .thenReturn(false);
    when(contractEodSnapshotRepository.findByLoanContractIdAndBusinessDate(CONTRACT_ID, SYSTEM_DATE))
        .thenReturn(Optional.empty());
    when(journalEntryRepository.findByLoanContractIdOrderByIdAsc(CONTRACT_ID)).thenReturn(List.of());
  }

  @Test
  void tanpaSnapshot_ditolak() {
    TransaksiEarlyPayoff payoff = postedPayoff();
    when(snapshotRepository.findById(PAYOFF_ID)).thenReturn(Optional.empty());

    assertEquals(
        TransaksiPelunasanReversalKomplemenService.MSG_SNAPSHOT_HILANG,
        service.alasanTidakDapatDiundo(payoff));
  }

  @Test
  void eodHariSama_ditolak() throws Exception {
    TransaksiEarlyPayoff payoff = postedPayoff();
    stubSiapUndo(payoff);
    when(eodRunRepository.existsByBusinessDateAndStatus(SYSTEM_DATE, EodRun.STATUS_SUCCESS))
        .thenReturn(true);

    assertEquals(
        TransaksiPelunasanReversalKomplemenService.MSG_EOD_HARI_SAMA,
        service.alasanTidakDapatDiundo(payoff));
  }

  @Test
  void undo_mengembalikanKontrakJadwalTitipanPpkaDanAmort() throws Exception {
    TransaksiEarlyPayoff payoff = postedPayoff();
    LoanContract loan = stubSiapUndo(payoff);

    ContractBalance after = new ContractBalance();
    after.setLoanContractId(CONTRACT_ID);
    after.setSaldoTitipan(new BigDecimal("1000.00"));
    after.setSaldoBerjalan(BigDecimal.ZERO);
    when(balanceRepository.findById(CONTRACT_ID)).thenReturn(Optional.of(after));
    when(balanceRepository.save(any(ContractBalance.class))).thenAnswer(inv -> inv.getArgument(0));

    InstallmentSchedule paid = new InstallmentSchedule();
    setId(paid, 7L);
    paid.setLoanContractId(CONTRACT_ID);
    paid.setNoAngsuran(1);
    paid.setStatus(InstallmentStatus.PAID);
    paid.setSisaPokok(BigDecimal.ZERO);
    paid.setSisaBunga(BigDecimal.ZERO);
    paid.setDenda(BigDecimal.ZERO);
    when(scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(CONTRACT_ID))
        .thenReturn(List.of(paid));
    when(scheduleRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

    LoanFeeAmortState state = new LoanFeeAmortState();
    setId(state, 3L);
    state.setLoanContractId(CONTRACT_ID);
    state.setSisaBelumDiamor(BigDecimal.ZERO);
    state.setJumlahStepSudah(4);
    state.setBarisJtoTerakhirAmor(2);
    when(amortStateRepository.findByLoanContractIdOrderByIdAsc(CONTRACT_ID)).thenReturn(List.of(state));
    when(amortStateRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

    AutoDebetAllocation alloc = new AutoDebetAllocation();
    when(allocationRepository.findByLoanContractIdAndSumberAndBusinessDate(
            CONTRACT_ID, AutoDebetAllocation.SUMBER_PELUNASAN_DIPERCEPAT, SYSTEM_DATE))
        .thenReturn(List.of(alloc));
    when(loanContractRepository.save(any(LoanContract.class))).thenAnswer(inv -> inv.getArgument(0));

    service.undo(payoff);

    assertEquals(new BigDecimal("11000.00"), after.getSaldoTitipan());
    assertEquals(new BigDecimal("8000.00"), after.getSaldoBerjalan());
    assertEquals(InstallmentStatus.OVERDUE, paid.getStatus());
    assertEquals(new BigDecimal("5000.00"), paid.getSisaPokok());
    assertEquals(new BigDecimal("300.00"), paid.getSisaBunga());
    assertEquals(new BigDecimal("50.00"), paid.getDenda());
    assertEquals(LoanContractStatus.ACTIVE, loan.getStatus());
    assertEquals(new BigDecimal("120.00"), loan.getSaldoPpkaTercatat());
    assertEquals(new BigDecimal("250.00"), state.getSisaBelumDiamor());
    assertEquals(3, state.getJumlahStepSudah());
    verify(allocationRepository).deleteAll(List.of(alloc));
    verify(tunggakDendaKolService).refreshKolCifAfterReenterActive(loan);
  }

  @Test
  void loadPayoffJournals_mengambilKomponenPpkaDanPair2Payoff() {
    TransaksiEarlyPayoff payoff = postedPayoff();
    JournalEntry pokok = journal(101L, JournalEventTypes.SRC_EARLY_PAYOFF, PAYOFF_ID);
    JournalEntry ppka = journal(102L, JournalEventTypes.SRC_EARLY_PAYOFF, PAYOFF_ID);
    LoanFeeAmortStep step = new LoanFeeAmortStep();
    setId(step, 55L);
    step.setJenis(LoanFeeAmortStep.JENIS_PENUTUP_PELUNASAN);
    step.setEarlyPayoffId(PAYOFF_ID);
    JournalEntry pair2 = journal(103L, JournalEventTypes.SRC_LOAN_FEE_AMORT_STEP, 55L);
    JournalEntry eodAmort = journal(90L, JournalEventTypes.SRC_LOAN_FEE_AMORT_STEP, 9L);

    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_EARLY_PAYOFF, PAYOFF_ID))
        .thenReturn(List.of(pokok, ppka));
    when(amortStepRepository.findByEarlyPayoffIdOrderByIdAsc(PAYOFF_ID)).thenReturn(List.of(step));
    when(journalEntryRepository.findBySourceTypeAndSourceIdInOrderByIdAsc(
            JournalEventTypes.SRC_LOAN_FEE_AMORT_STEP, List.of(55L)))
        .thenReturn(List.of(pair2));

    List<JournalEntry> loaded = service.loadPayoffJournals(payoff);
    assertEquals(List.of(101L, 102L, 103L), loaded.stream().map(JournalEntry::getId).toList());
    assertEquals(false, loaded.contains(eodAmort));
  }

  @Test
  void undoTanpaSnapshot_melemparPesanIndonesia() {
    TransaksiEarlyPayoff payoff = postedPayoff();
    when(snapshotRepository.findById(PAYOFF_ID)).thenReturn(Optional.empty());
    ApiException ex = assertThrows(ApiException.class, () -> service.undo(payoff));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(TransaksiPelunasanReversalKomplemenService.MSG_SNAPSHOT_HILANG, ex.getMessage());
    verify(balanceRepository, never()).save(any());
  }

  private LoanContract stubSiapUndo(TransaksiEarlyPayoff payoff) throws Exception {
    TransaksiEarlyPayoffSnapshot snap = new TransaksiEarlyPayoffSnapshot();
    snap.setEarlyPayoffId(PAYOFF_ID);
    snap.setLoanContractId(CONTRACT_ID);
    snap.setSaldoTitipan(new BigDecimal("11000.00"));
    snap.setSaldoBerjalan(new BigDecimal("8000.00"));
    snap.setSaldoPpkaTercatat(new BigDecimal("120.00"));
    snap.setStatusKontrak(LoanContractStatus.ACTIVE);
    snap.setJadwalJson(
        objectMapper.writeValueAsString(
            List.of(
                new TransaksiPelunasanReversalKomplemenService.JadwalSnap(
                    7L,
                    1,
                    InstallmentStatus.OVERDUE,
                    new BigDecimal("5000.00"),
                    new BigDecimal("300.00"),
                    new BigDecimal("50.00")))));
    snap.setAmortJson(
        objectMapper.writeValueAsString(
            List.of(
                new TransaksiPelunasanReversalKomplemenService.AmortSnap(
                    3L, new BigDecimal("250.00"), 3, 2))));
    when(snapshotRepository.findById(PAYOFF_ID)).thenReturn(Optional.of(snap));

    LoanContract loan = new LoanContract();
    setId(loan, CONTRACT_ID);
    loan.setStatus(LoanContractStatus.PAID_OFF);
    loan.setSaldoPpkaTercatat(BigDecimal.ZERO);
    loan.setDebtorId(9L);
    when(loanContractRepository.findById(CONTRACT_ID)).thenReturn(Optional.of(loan));

    LoanFeeAmortStep step = new LoanFeeAmortStep();
    setId(step, 55L);
    step.setJenis(LoanFeeAmortStep.JENIS_PENUTUP_PELUNASAN);
    step.setEarlyPayoffId(PAYOFF_ID);
    when(amortStepRepository.findByEarlyPayoffIdOrderByIdAsc(PAYOFF_ID)).thenReturn(List.of(step));
    return loan;
  }

  private static TransaksiEarlyPayoff postedPayoff() {
    TransaksiEarlyPayoff ep = new TransaksiEarlyPayoff();
    setId(ep, PAYOFF_ID);
    ep.setLoanContractId(CONTRACT_ID);
    ep.setNomorRekeningKredit("00100021");
    ep.setUserPengajuId(4L);
    ep.setTotal(new BigDecimal("10000.00"));
    ep.setTanggalSistem(SYSTEM_DATE);
    ep.setStatus(TransaksiEarlyPayoff.STATUS_POSTED);
    return ep;
  }

  private static JournalEntry journal(long id, String sourceType, long sourceId) {
    JournalEntry entry = new JournalEntry();
    setId(entry, id);
    entry.setSourceType(sourceType);
    entry.setSourceId(sourceId);
    return entry;
  }

  private static void setId(Object target, long id) {
    try {
      Field field = target.getClass().getDeclaredField("id");
      field.setAccessible(true);
      field.set(target, id);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }
}
