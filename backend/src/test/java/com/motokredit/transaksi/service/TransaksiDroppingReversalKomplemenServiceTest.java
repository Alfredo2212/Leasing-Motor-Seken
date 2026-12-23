package com.motokredit.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.ContractEodSnapshot;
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
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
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
class TransaksiDroppingReversalKomplemenServiceTest {

  private static final long CONTRACT_ID = 21L;
  private static final long PENGAJU_ID = 4L;
  private static final long OTOR_ID = 9L;
  private static final LocalDate SYSTEM_DATE = LocalDate.of(2026, 12, 22);
  private static final String NOMOR_KONTRAK = "0001/BAS/KRD/2026";
  private static final String NOREK = "00100021";

  @Mock private LoanContractRepository loanContractRepository;
  @Mock private ActivationStubJournalRepository stubJournalRepository;
  @Mock private OtorisasiRequestRepository otorisasiRequestRepository;
  @Mock private JournalEntryRepository journalEntryRepository;
  @Mock private ContractBalanceRepository balanceRepository;
  @Mock private InstallmentScheduleRepository scheduleRepository;
  @Mock private LoanFeeAmortStateRepository amortStateRepository;
  @Mock private LoanFeeAmortStepRepository amortStepRepository;
  @Mock private AutoDebetAllocationRepository allocationRepository;
  @Mock private ContractEodSnapshotRepository contractEodSnapshotRepository;
  @Mock private TunggakDendaKolService tunggakDendaKolService;
  @Mock private PersediaanConvertJejakRepository convertJejakRepository;
  @Mock private TransaksiEarlyPayoffRepository earlyPayoffRepository;

  private TransaksiDroppingReversalKomplemenService service;
  private LoanContract loan;
  private ActivationStubJournal stubCair;
  private ActivationStubJournal stubPpka;
  private ActivationStubJournal stubPair1;
  private JournalEntry jurnalCair;
  private JournalEntry jurnalPpka;
  private JournalEntry jurnalPair1;
  private ContractBalance balance;
  private InstallmentSchedule jadwal;
  private LoanFeeAmortState amort;

  @BeforeEach
  void setUp() {
    service =
        new TransaksiDroppingReversalKomplemenService(
            loanContractRepository,
            stubJournalRepository,
            otorisasiRequestRepository,
            journalEntryRepository,
            balanceRepository,
            scheduleRepository,
            amortStateRepository,
            amortStepRepository,
            allocationRepository,
            contractEodSnapshotRepository,
            tunggakDendaKolService,
            convertJejakRepository,
            earlyPayoffRepository);
    stubAktivasiTanpaLanjutan();
  }

  @Test
  void undoDroppingTanpaLanjutan_kontrakReversedNomorTetapStubDitandai() {
    service.undo(CONTRACT_ID);

    assertEquals(LoanContractStatus.REVERSED, loan.getStatus());
    assertEquals(NOMOR_KONTRAK, loan.getNomorKontrak());
    assertEquals(NOREK, loan.getNomorRekeningKredit());
    assertNull(loan.getSaldoPpkaTercatat());
    assertTrue(stubCair.isReversed());
    assertTrue(stubPpka.isReversed());
    assertTrue(stubPair1.isReversed());
    verify(scheduleRepository).deleteAll(List.of(jadwal));
    verify(amortStateRepository).deleteAll(List.of(amort));
    verify(balanceRepository).delete(balance);
    verify(tunggakDendaKolService).refreshKolCifAfterLeftActive(loan);
  }

  @Test
  void eodSudahMenyentuhKontrak_ditolak() {
    when(contractEodSnapshotRepository.findByLoanContractIdAndBusinessDate(CONTRACT_ID, SYSTEM_DATE))
        .thenReturn(Optional.of(new ContractEodSnapshot()));

    ApiException ex = assertThrows(ApiException.class, () -> service.undo(CONTRACT_ID));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(TransaksiDroppingReversalKomplemenService.MSG_EOD_MENYENTUH, ex.getMessage());
    verify(balanceRepository, never()).delete(any());
    assertEquals(LoanContractStatus.ACTIVE, loan.getStatus());
  }

  @Test
  void resolvePengajuDariOtorisasiDropping() {
    TransaksiDroppingReversalKomplemenService.DroppingSource src = service.resolve(loan, NOREK);
    assertEquals(PENGAJU_ID, src.pengajuId());
    assertEquals(SYSTEM_DATE, src.tanggal());
    assertEquals(new BigDecimal("10000000.00"), src.plafon());
  }

  @Test
  void convertSudahDireverse_droppingBolehDiundo() {
    stubConvert(201L);
    when(convertJejakRepository.existsByJournalEntryIdAndReversedTrue(201L)).thenReturn(true);

    assertNull(service.alasanTidakDapatDiundo(CONTRACT_ID));
    service.undo(CONTRACT_ID);
    assertEquals(LoanContractStatus.REVERSED, loan.getStatus());
  }

  @Test
  void convertUlangSetelahReverse_droppingTetapDitolak() {
    stubConvert(201L, 202L);
    when(convertJejakRepository.existsByJournalEntryIdAndReversedTrue(201L)).thenReturn(true);

    assertConvertMemblokir();
  }

  /** Mock tanpa stub = tidak ada jejak reversed, sama dengan jurnal lama tanpa jejak. */
  @Test
  void convertTanpaJejak_droppingTetapDitolak() {
    stubConvert(201L);

    assertConvertMemblokir();
  }

  @Test
  void pelunasanSudahDireverse_droppingBolehDanStateBerjejakDisimpan() {
    LoanFeeAmortState tanpaStep = new LoanFeeAmortState();
    setId(tanpaStep, 42L);
    tanpaStep.setNominalAwal(new BigDecimal("20000.00"));
    tanpaStep.setSisaBelumDiamor(new BigDecimal("20000.00"));
    when(amortStateRepository.findByLoanContractIdOrderByIdAsc(CONTRACT_ID))
        .thenReturn(List.of(amort, tanpaStep));
    stubSteps(stepPelunasan());
    stubPayoff(TransaksiEarlyPayoff.STATUS_REVERSED);

    assertTrue(
        service.previewKomplemen(CONTRACT_ID).stream()
            .anyMatch(k -> k.toString().contains("jejak amortisasi pelunasan tetap disimpan")));
    service.undo(CONTRACT_ID);

    assertEquals(LoanContractStatus.REVERSED, loan.getStatus());
    assertEquals(0, amort.getSisaBelumDiamor().signum());
    verify(amortStateRepository).save(amort);
    verify(amortStateRepository).deleteAll(List.of(tanpaStep));
    verify(amortStepRepository, never()).delete(any());
    verify(amortStepRepository, never()).deleteAll(any());
  }

  @Test
  void pelunasanBelumReversedAtauHilang_droppingDitolak() {
    stubSteps(stepPelunasan());
    assertStepMemblokir();

    stubPayoff(TransaksiEarlyPayoff.STATUS_POSTED);
    assertStepMemblokir();
  }

  @Test
  void stepEod_droppingDitolakWalauPelunasanReversed() {
    stubPayoff(TransaksiEarlyPayoff.STATUS_REVERSED);

    LoanFeeAmortStep jto = new LoanFeeAmortStep();
    jto.setLoanFeeAmortStateId(41L);
    jto.setEodRunId(5L);
    jto.setJenis(LoanFeeAmortStep.JENIS_JTO_STEP);
    stubSteps(stepPelunasan(), jto);
    assertStepMemblokir();

    LoanFeeAmortStep berEodRun = stepPelunasan();
    berEodRun.setEodRunId(5L);
    stubSteps(berEodRun);
    assertStepMemblokir();

    LoanFeeAmortStep jenisLain = stepPelunasan();
    jenisLain.setJenis(LoanFeeAmortStep.JENIS_PENUTUP_STOP_AMOR);
    stubSteps(jenisLain);
    assertStepMemblokir();

    LoanFeeAmortStep tanpaPayoff = stepPelunasan();
    tanpaPayoff.setEarlyPayoffId(null);
    stubSteps(tanpaPayoff);
    assertStepMemblokir();
  }

  private void assertStepMemblokir() {
    ApiException ex = assertThrows(ApiException.class, () -> service.undo(CONTRACT_ID));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(TransaksiDroppingReversalKomplemenService.MSG_EOD_MENYENTUH, ex.getMessage());
    verify(balanceRepository, never()).delete(any());
    assertEquals(LoanContractStatus.ACTIVE, loan.getStatus());
  }

  private void stubSteps(LoanFeeAmortStep... steps) {
    when(amortStepRepository.findByLoanContractIdOrderByIdAsc(CONTRACT_ID))
        .thenReturn(List.of(steps));
  }

  private void stubPayoff(String status) {
    TransaksiEarlyPayoff payoff = new TransaksiEarlyPayoff();
    payoff.setStatus(status);
    when(earlyPayoffRepository.findById(71L)).thenReturn(Optional.of(payoff));
  }

  private static LoanFeeAmortStep stepPelunasan() {
    LoanFeeAmortStep step = new LoanFeeAmortStep();
    step.setLoanFeeAmortStateId(41L);
    step.setEarlyPayoffId(71L);
    step.setJenis(LoanFeeAmortStep.JENIS_PENUTUP_PELUNASAN);
    return step;
  }

  private void assertConvertMemblokir() {
    ApiException ex = assertThrows(ApiException.class, () -> service.undo(CONTRACT_ID));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(TransaksiDroppingReversalKomplemenService.MSG_KEHIDUPAN, ex.getMessage());
    verify(balanceRepository, never()).delete(any());
    assertEquals(LoanContractStatus.ACTIVE, loan.getStatus());
  }

  private void stubConvert(long... journalIds) {
    List<JournalEntry> journals = new ArrayList<>(List.of(jurnalCair, jurnalPpka, jurnalPair1));
    for (long id : journalIds) {
      JournalEntry convert = journal(id, 64L, JournalEventTypes.PERSEDIAAN_CONVERT);
      convert.setSourceType(JournalEventTypes.SRC_PERSEDIAAN_CONVERT);
      journals.add(convert);
    }
    when(journalEntryRepository.findByLoanContractIdOrderByIdAsc(CONTRACT_ID)).thenReturn(journals);
  }

  private void stubAktivasiTanpaLanjutan() {
    loan = new LoanContract();
    setId(loan, CONTRACT_ID);
    loan.setDebtorId(3L);
    loan.setStatus(LoanContractStatus.ACTIVE);
    loan.setPlafon(new BigDecimal("10000000.00"));
    loan.setNomorKontrak(NOMOR_KONTRAK);
    loan.setNomorRekeningKredit(NOREK);
    loan.setSaldoPpkaTercatat(new BigDecimal("100000.00"));
    loan.setKolSaatIni((short) 1);
    when(loanContractRepository.findById(CONTRACT_ID)).thenReturn(Optional.of(loan));
    when(loanContractRepository.findByIdForUpdate(CONTRACT_ID)).thenReturn(Optional.of(loan));

    stubCair = stub(11L, ActivationStubJournal.JENIS_LOAN_DISBURSED);
    stubPpka = stub(12L, ActivationStubJournal.JENIS_PPKA_AWAL);
    stubPair1 = stub(13L, ActivationStubJournal.JENIS_PAIR1_BIAYA);
    when(stubJournalRepository.findByLoanContractIdOrderByIdAsc(CONTRACT_ID))
        .thenReturn(List.of(stubCair, stubPpka, stubPair1));

    OtorisasiRequest req = new OtorisasiRequest();
    setId(req, OTOR_ID);
    req.setUserPengajuId(PENGAJU_ID);
    when(otorisasiRequestRepository.findById(OTOR_ID)).thenReturn(Optional.of(req));

    jurnalCair = journal(101L, 11L, JournalEventTypes.LOAN_DISBURSED);
    jurnalPpka = journal(102L, 12L, JournalEventTypes.PPKA_FORM);
    jurnalPair1 = journal(103L, 13L, JournalEventTypes.LOAN_FEE_PAIR1);
    when(journalEntryRepository.findBySourceTypeAndSourceIdInOrderByIdAsc(
            JournalEventTypes.SRC_LOAN_ACTIVATION, List.of(11L, 12L, 13L)))
        .thenReturn(List.of(jurnalCair, jurnalPpka, jurnalPair1));
    when(journalEntryRepository.findByLoanContractIdOrderByIdAsc(CONTRACT_ID))
        .thenReturn(List.of(jurnalCair, jurnalPpka, jurnalPair1));

    balance = new ContractBalance();
    balance.setLoanContractId(CONTRACT_ID);
    balance.setSaldoTitipan(new BigDecimal("10000000.00"));
    balance.setSaldoBerjalan(new BigDecimal("10000000.00"));
    when(balanceRepository.findById(CONTRACT_ID)).thenReturn(Optional.of(balance));

    jadwal = new InstallmentSchedule();
    setId(jadwal, 31L);
    jadwal.setLoanContractId(CONTRACT_ID);
    jadwal.setPokok(new BigDecimal("800000.00"));
    jadwal.setBunga(new BigDecimal("100000.00"));
    jadwal.setSisaPokok(new BigDecimal("800000.00"));
    jadwal.setSisaBunga(new BigDecimal("100000.00"));
    jadwal.setDenda(BigDecimal.ZERO);
    jadwal.setStatus(InstallmentStatus.BEFOREDUE);
    when(scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(CONTRACT_ID))
        .thenReturn(List.of(jadwal));

    amort = new LoanFeeAmortState();
    setId(amort, 41L);
    amort.setNominalAwal(new BigDecimal("50000.00"));
    amort.setSisaBelumDiamor(new BigDecimal("50000.00"));
    amort.setJumlahStepSudah(0);
    when(amortStateRepository.findByLoanContractIdOrderByIdAsc(CONTRACT_ID)).thenReturn(List.of(amort));
    when(amortStepRepository.findByLoanContractIdOrderByIdAsc(CONTRACT_ID)).thenReturn(List.of());
    when(allocationRepository.findByLoanContractIdOrderByBusinessDateAscIdAsc(CONTRACT_ID))
        .thenReturn(List.of());
    when(contractEodSnapshotRepository.findByLoanContractIdAndBusinessDate(CONTRACT_ID, SYSTEM_DATE))
        .thenReturn(Optional.empty());
  }

  private static ActivationStubJournal stub(long id, String jenis) {
    ActivationStubJournal stub = new ActivationStubJournal();
    setId(stub, id);
    stub.setLoanContractId(CONTRACT_ID);
    stub.setOtorisasiRequestId(OTOR_ID);
    stub.setJenis(jenis);
    stub.setNominal(BigDecimal.ONE);
    return stub;
  }

  private static JournalEntry journal(long id, long stubId, String event) {
    JournalEntry entry = new JournalEntry();
    setId(entry, id);
    entry.setSourceType(JournalEventTypes.SRC_LOAN_ACTIVATION);
    entry.setSourceId(stubId);
    entry.setEventType(event);
    entry.setBusinessDate(SYSTEM_DATE);
    entry.setLoanContractId(CONTRACT_ID);
    setCreatedAt(entry, Instant.parse("2026-12-22T02:00:00Z"));
    return entry;
  }

  private static void setId(Object target, long id) {
    setField(target, "id", id);
  }

  private static void setCreatedAt(Object target, Instant createdAt) {
    setField(target, "createdAt", createdAt);
  }

  private static void setField(Object target, String name, Object value) {
    try {
      Field field = target.getClass().getDeclaredField(name);
      field.setAccessible(true);
      field.set(target, value);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }
}
