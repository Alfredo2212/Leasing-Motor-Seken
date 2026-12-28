package com.motokredit.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.printvalidasi.PrintValidasiService;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.transaksi.domain.TransaksiDeposit;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiDepositRepository;
import com.motokredit.transaksi.repo.TransaksiEarlyPayoffRepository;
import com.motokredit.transaksi.repo.TransaksiExpenseRepository;
import com.motokredit.transaksi.repo.TransaksiIncomeRepository;
import com.motokredit.transaksi.repo.TransaksiKasKasanahRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalLineRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalRepository;
import com.motokredit.transaksi.repo.TransaksiReversalRepository;
import com.motokredit.transaksi.repo.TransaksiTransferRepository;
import com.motokredit.transaksi.repo.TransaksiWithdrawalRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiReversalRequest;
import com.motokredit.transaksi.web.dto.TransaksiReversalLookupResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalMutationResponse;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransaksiReversalDroppingServiceTest {

  private static final long USER_ID = 4L;
  private static final long OTHER_USER = 8L;
  private static final long CONTRACT_ID = 21L;
  private static final LocalDate SYSTEM_DATE = LocalDate.of(2026, 12, 22);
  private static final String NOREK = "00100021";
  private static final String NOMOR_KONTRAK = "0001/BAS/KRD/2026";
  private static final String SETORAN_KODE = "0112000012222601";

  @Mock private TransaksiDepositRepository depositRepository;
  @Mock private TransaksiWithdrawalRepository withdrawalRepository;
  @Mock private TransaksiTransferRepository transferRepository;
  @Mock private TransaksiIncomeRepository incomeRepository;
  @Mock private TransaksiExpenseRepository expenseRepository;
  @Mock private TransaksiKasKasanahRepository kasKasanahRepository;
  @Mock private TransaksiKasKasanahService kasKasanahService;
  @Mock private TransaksiLedgerLokalRepository ledgerLokalRepository;
  @Mock private TransaksiLedgerLokalLineRepository ledgerLokalLineRepository;
  @Mock private TransaksiLedgerLokalReversalKomplemenService ledgerKomplemenService;
  @Mock private TransaksiReversalTurunanService turunanService;
  @Mock private TransaksiEarlyPayoffRepository earlyPayoffRepository;
  @Mock private TransaksiPelunasanReversalKomplemenService pelunasanKomplemenService;
  @Mock private TransaksiDroppingReversalKomplemenService droppingKomplemenService;
  @Mock private TransaksiPersediaanReversalKomplemenService persediaanKomplemenService;
  @Mock private TransaksiInventarisBddReversalKomplemenService inventarisBddKomplemenService;
  @Mock private TransaksiReversalRepository reversalRepository;
  @Mock private LoanContractRepository loanContractRepository;
  @Mock private ContractBalanceRepository balanceRepository;
  @Mock private DebiturRepository debiturRepository;
  @Mock private HakLimitService hakLimitService;
  @Mock private OtorisasiKandidatService kandidatService;
  @Mock private OtorisasiRequestRepository requestRepository;
  @Mock private OtorisasiSnapshotRepository snapshotRepository;
  @Mock private UserAccountRepository userAccountRepository;
  @Mock private PasswordAuthGuard passwordAuthGuard;
  @Mock private SystemDateService systemDateService;
  @Mock private CabangTrxJurnalService cabangTrxJurnalService;
  @Mock private JournalEntryRepository journalEntryRepository;
  @Mock private JournalLineRepository journalLineRepository;
  @Mock private JurnalPreviewHelper jurnalPreviewHelper;
  @Mock private OtorisasiAuthorizedByResolver authorizedByResolver;
  @Mock private PrintValidasiService printValidasiService;

  private final AtomicLong reversalIds = new AtomicLong(70);
  private UserAccount teller;
  private TransaksiReversalService service;
  private LoanContract loan;

  @BeforeEach
  void setUp() {
    teller = user(USER_ID);
    service =
        new TransaksiReversalService(
            depositRepository,
            withdrawalRepository,
            transferRepository,
            incomeRepository,
            expenseRepository,
            kasKasanahRepository,
            kasKasanahService,
            ledgerLokalRepository,
            ledgerLokalLineRepository,
            ledgerKomplemenService,
            turunanService,
            earlyPayoffRepository,
            pelunasanKomplemenService,
            droppingKomplemenService,
            persediaanKomplemenService,
            inventarisBddKomplemenService,
            reversalRepository,
            loanContractRepository,
            balanceRepository,
            debiturRepository,
            hakLimitService,
            kandidatService,
            requestRepository,
            snapshotRepository,
            userAccountRepository,
            passwordAuthGuard,
            new ObjectMapper(),
            systemDateService,
            cabangTrxJurnalService,
            journalEntryRepository,
            journalLineRepository,
            jurnalPreviewHelper,
            authorizedByResolver,
            printValidasiService);

    lenient().when(systemDateService.current()).thenReturn(SYSTEM_DATE);
    lenient()
        .when(hakLimitService.resolveLimits(USER_ID))
        .thenReturn(
            new UserLimitsDto(
                null, null, null, null, null, null, null, new BigDecimal("999999999"), null, null,
                null));
    lenient()
        .when(reversalRepository.existsBySourceTableAndSourceIdAndStatusIn(anyString(), anyLong(), any()))
        .thenReturn(false);
    lenient().when(reversalRepository.existsByKodeTransaksi(anyString())).thenReturn(false);
    lenient()
        .when(reversalRepository.save(any(TransaksiReversal.class)))
        .thenAnswer(
            inv -> {
              TransaksiReversal row = inv.getArgument(0);
              if (row.getId() == null) {
                setId(row, reversalIds.getAndIncrement());
              }
              return row;
            });
    lenient()
        .when(
            cabangTrxJurnalService.postReversalMirror(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
        .thenReturn(new JournalEntry());
    lenient().when(authorizedByResolver.resolveAuthorizedByUserId(nullable(Long.class))).thenReturn(null);
    lenient().when(turunanService.alasanTurunan(anyString(), anyLong())).thenReturn(null);
    lenient().when(droppingKomplemenService.alasanTidakDapatDiundo(anyLong())).thenReturn(null);
  }

  @Test
  void lookupJenisNorek_menemukanDroppingActive() {
    stubDropping(USER_ID, SYSTEM_DATE, LoanContractStatus.ACTIVE);

    TransaksiReversalLookupResponse res =
        service.lookupJenis(teller, TransaksiReversal.JENIS_DROPPING, NOREK);

    assertTrue(res.eligible());
    assertEquals(TransaksiReversal.SRC_LOAN_ACTIVATION, res.sourceTable());
    assertEquals(CONTRACT_ID, res.sourceId());
    assertEquals(new BigDecimal("10000000.00"), res.nominal());
    assertEquals("Dropping / aktivasi kredit", res.txnLabel());
  }

  @Test
  void reverseDroppingTanpaLanjutan_undoKomplemenDanMirrorSemuaJurnal() {
    stubDropping(USER_ID, SYSTEM_DATE, LoanContractStatus.ACTIVE);

    TransaksiReversalMutationResponse res =
        service.create(
            teller,
            new CreateTransaksiReversalRequest(
                null,
                "salah drop",
                null,
                null,
                null,
                TransaksiReversal.JENIS_DROPPING,
                NOMOR_KONTRAK));

    assertEquals("POSTED", res.status());
    verify(droppingKomplemenService).undo(CONTRACT_ID);

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<JurnalService.MultiLineSpec>> linesCaptor = ArgumentCaptor.forClass(List.class);
    verify(cabangTrxJurnalService)
        .postReversalMirror(
            eq(SYSTEM_DATE),
            eq(JournalEventTypes.TRANSAKSI_REVERSAL),
            eq("Reversal — Dropping / aktivasi kredit (" + NOMOR_KONTRAK + ")"),
            eq("salah drop"),
            linesCaptor.capture(),
            eq(JournalEventTypes.SRC_TRANSAKSI_REVERSAL),
            anyLong(),
            eq(CONTRACT_ID),
            eq(USER_ID),
            nullable(Long.class));
    assertEquals(6, linesCaptor.getValue().size());
  }

  @Test
  void reverseDroppingSetelahSetoran_ditolak() {
    stubDropping(USER_ID, SYSTEM_DATE, LoanContractStatus.ACTIVE);
    when(turunanService.alasanTurunan(TransaksiReversal.SRC_LOAN_ACTIVATION, CONTRACT_ID))
        .thenReturn(
            "Tidak dapat di-reversal karena masih ada transaksi lanjutan: Setoran Tunai ("
                + SETORAN_KODE
                + "). Reverse dulu transaksi lanjutan.");

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(
                        null,
                        "coba",
                        null,
                        null,
                        null,
                        TransaksiReversal.JENIS_DROPPING,
                        NOREK)));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertTrue(ex.getMessage().contains("transaksi lanjutan"));
    verify(droppingKomplemenService, never()).undo(anyLong());
  }

  @Test
  void reverseDroppingPengajuLain_ditolak() {
    stubDropping(OTHER_USER, SYSTEM_DATE, LoanContractStatus.ACTIVE);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(
                        null,
                        "coba",
                        null,
                        null,
                        null,
                        TransaksiReversal.JENIS_DROPPING,
                        NOREK)));
    assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    assertEquals("Hanya transaksi milik Anda yang dapat di-reversal.", ex.getMessage());
    verify(droppingKomplemenService, never()).undo(anyLong());
  }

  @Test
  void reverseDroppingTanggalLain_ditolak() {
    stubDropping(USER_ID, SYSTEM_DATE.minusDays(1), LoanContractStatus.ACTIVE);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(
                        null,
                        "coba",
                        null,
                        null,
                        null,
                        TransaksiReversal.JENIS_DROPPING,
                        NOREK)));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals("Reversal hanya untuk transaksi tanggal sistem hari ini.", ex.getMessage());
  }

  @Test
  void reverseDroppingEodSudahMenyentuh_ditolak() {
    stubDropping(USER_ID, SYSTEM_DATE, LoanContractStatus.ACTIVE);
    when(droppingKomplemenService.alasanTidakDapatDiundo(CONTRACT_ID))
        .thenReturn(TransaksiDroppingReversalKomplemenService.MSG_EOD_MENYENTUH);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(
                        null,
                        "coba",
                        null,
                        null,
                        null,
                        TransaksiReversal.JENIS_DROPPING,
                        NOREK)));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(TransaksiDroppingReversalKomplemenService.MSG_EOD_MENYENTUH, ex.getMessage());
    verify(droppingKomplemenService, never()).undo(anyLong());
  }

  @Test
  void tellerSetoran_tidakRegresiLookupKode16Digit() {
    TransaksiDeposit deposit = new TransaksiDeposit();
    setId(deposit, 11L);
    deposit.setLoanContractId(CONTRACT_ID);
    deposit.setUserTransaksiId(USER_ID);
    deposit.setNomorRekeningKredit(NOREK);
    deposit.setNominal(new BigDecimal("100000.00"));
    deposit.setMetode(TransaksiDeposit.METODE_TUNAI);
    deposit.setKeterangan("setor");
    deposit.setTanggalSetor(SYSTEM_DATE);
    deposit.setStatus(TransaksiDeposit.STATUS_POSTED);
    deposit.setCoaDebitId(10L);
    deposit.setCoaCreditId(11L);
    deposit.setTxnCode(TransaksiTxnCodes.SETORAN_TUNAI);
    deposit.setKodeTransaksi(SETORAN_KODE);
    when(depositRepository.findByKodeTransaksi(SETORAN_KODE)).thenReturn(Optional.of(deposit));
    JournalEntry entry = new JournalEntry();
    setId(entry, 101L);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            TransaksiReversal.SRC_DEPOSIT, 11L))
        .thenReturn(List.of(entry));
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(101L))
        .thenReturn(
            List.of(
                line(1, 10L, JournalLine.SIDE_DEBET, "100000.00"),
                line(2, 11L, JournalLine.SIDE_KREDIT, "100000.00")));

    TransaksiReversalLookupResponse res = service.lookup(teller, SETORAN_KODE);
    assertTrue(res.eligible());
    assertEquals(SETORAN_KODE, res.kodeTransaksi());
    verify(droppingKomplemenService, never()).resolve(any(), any());
  }

  private void stubDropping(long pengajuId, LocalDate tanggal, String status) {
    loan = new LoanContract();
    setId(loan, CONTRACT_ID);
    loan.setStatus(status);
    loan.setNomorKontrak(NOMOR_KONTRAK);
    loan.setNomorRekeningKredit(NOREK);
    loan.setPlafon(new BigDecimal("10000000.00"));
    when(loanContractRepository.findByNomorRekeningKredit(NOREK)).thenReturn(Optional.of(loan));
    when(loanContractRepository.findByNomorKontrak(NOMOR_KONTRAK)).thenReturn(Optional.of(loan));
    when(loanContractRepository.findById(CONTRACT_ID)).thenReturn(Optional.of(loan));
    when(droppingKomplemenService.resolve(any(), anyString()))
        .thenAnswer(
            inv ->
                new TransaksiDroppingReversalKomplemenService.DroppingSource(
                    CONTRACT_ID,
                    inv.getArgument(1),
                    pengajuId,
                    status,
                    tanggal,
                    new BigDecimal("10000000.00"),
                    NOREK,
                    Instant.parse("2026-12-22T02:00:00Z")));
    stubAktivasiJournals();
  }

  private void stubAktivasiJournals() {
    JournalEntry cair = journal(201L, JournalEventTypes.LOAN_DISBURSED, 11L);
    JournalEntry ppka = journal(202L, JournalEventTypes.PPKA_FORM, 12L);
    JournalEntry pair1 = journal(203L, JournalEventTypes.LOAN_FEE_PAIR1, 13L);
    when(droppingKomplemenService.loadActivationJournals(CONTRACT_ID))
        .thenReturn(List.of(cair, ppka, pair1));
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(201L))
        .thenReturn(
            List.of(
                line(1, 10L, JournalLine.SIDE_DEBET, "10000000.00"),
                line(2, 11L, JournalLine.SIDE_KREDIT, "10000000.00")));
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(202L))
        .thenReturn(
            List.of(
                line(1, 12L, JournalLine.SIDE_DEBET, "100000.00"),
                line(2, 13L, JournalLine.SIDE_KREDIT, "100000.00")));
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(203L))
        .thenReturn(
            List.of(
                line(1, 14L, JournalLine.SIDE_DEBET, "50000.00"),
                line(2, 15L, JournalLine.SIDE_KREDIT, "50000.00")));
  }

  private static JournalEntry journal(long id, String event, long stubId) {
    JournalEntry entry = new JournalEntry();
    setId(entry, id);
    entry.setEventType(event);
    entry.setSourceType(JournalEventTypes.SRC_LOAN_ACTIVATION);
    entry.setSourceId(stubId);
    return entry;
  }

  private static JournalLine line(int lineNo, long coaId, String side, String nominal) {
    JournalLine line = new JournalLine();
    line.setLineNo((short) lineNo);
    line.setCoaId(coaId);
    line.setSide(side);
    line.setNominal(new BigDecimal(nominal));
    return line;
  }

  private static UserAccount user(long id) {
    UserAccount u = new UserAccount();
    setId(u, id);
    u.setUsername("u" + id);
    return u;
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
