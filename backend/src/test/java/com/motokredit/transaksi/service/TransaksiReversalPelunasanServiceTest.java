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
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.otorisasi.domain.OtorisasiJalur;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.printvalidasi.PrintValidasiService;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.transaksi.domain.TransaksiDeposit;
import com.motokredit.transaksi.domain.TransaksiEarlyPayoff;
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
import com.motokredit.transaksi.web.dto.TransaksiReversalKandidatResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalLookupResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalMutationResponse;
import java.lang.reflect.Field;
import java.math.BigDecimal;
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
class TransaksiReversalPelunasanServiceTest {

  private static final long USER_ID = 4L;
  private static final long OTHER_USER = 8L;
  private static final long PAYOFF_ID = 41L;
  private static final long CONTRACT_ID = 21L;
  private static final LocalDate SYSTEM_DATE = LocalDate.of(2026, 12, 22);
  private static final String NOREK = "00100021";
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
    lenient().when(pelunasanKomplemenService.alasanTidakDapatDiundo(any())).thenReturn(null);
    lenient()
        .when(earlyPayoffRepository.save(any(TransaksiEarlyPayoff.class)))
        .thenAnswer(inv -> inv.getArgument(0));
  }

  @Test
  void lookupJenisNorek_menemukanPelunasanPosted() {
    stubPostedPayoff();
    stubPayoffJournals();

    TransaksiReversalLookupResponse res =
        service.lookupJenis(teller, TransaksiReversal.JENIS_PELUNASAN_DIPERCEPAT, NOREK);

    assertTrue(res.eligible());
    assertEquals(TransaksiReversal.SRC_EARLY_PAYOFF, res.sourceTable());
    assertEquals(PAYOFF_ID, res.sourceId());
    assertEquals(new BigDecimal("10000.00"), res.nominal());
    assertEquals("Pelunasan dipercepat", res.txnLabel());
    assertEquals(TransaksiReversal.JENIS_PELUNASAN_DIPERCEPAT, res.jenis());
    assertEquals(String.valueOf(PAYOFF_ID), res.identifier());
    assertEquals(3, res.journals().size());
  }

  @Test
  void listKandidatPelunasan_duaPostedHariIni_tidakMemilihYangPertama() {
    TransaksiEarlyPayoff a = postedPayoff(PAYOFF_ID, USER_ID);
    TransaksiEarlyPayoff b = postedPayoff(42L, USER_ID);
    when(earlyPayoffRepository.findByNomorRekeningKreditAndStatusOrderByIdDesc(
            NOREK, TransaksiEarlyPayoff.STATUS_POSTED))
        .thenReturn(List.of(b, a));

    List<TransaksiReversalKandidatResponse> list =
        service.listKandidatJenis(teller, TransaksiReversal.JENIS_PELUNASAN_DIPERCEPAT, NOREK);

    assertEquals(2, list.size());
    assertEquals("42", list.get(0).identifier());
    assertEquals(String.valueOf(PAYOFF_ID), list.get(1).identifier());
  }

  @Test
  void lookupJenisNorek_duaPosted_tetapMenolakTanpaMemilih() {
    TransaksiEarlyPayoff a = postedPayoff(PAYOFF_ID, USER_ID);
    TransaksiEarlyPayoff b = postedPayoff(42L, USER_ID);
    when(earlyPayoffRepository.findByNomorRekeningKreditAndStatusOrderByIdDesc(
            NOREK, TransaksiEarlyPayoff.STATUS_POSTED))
        .thenReturn(List.of(b, a));

    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.lookupJenis(teller, TransaksiReversal.JENIS_PELUNASAN_DIPERCEPAT, NOREK));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertTrue(ex.getMessage().contains("lebih dari satu pelunasan"));
  }

  @Test
  void reversePelunasan_undoKomplemenDanMirrorSemuaJurnal() {
    TransaksiEarlyPayoff payoff = stubPostedPayoff();
    stubPayoffJournals();

    TransaksiReversalMutationResponse res =
        service.create(
            teller,
            new CreateTransaksiReversalRequest(
                null,
                "salah lunas",
                null,
                null,
                null,
                TransaksiReversal.JENIS_PELUNASAN_DIPERCEPAT,
                String.valueOf(PAYOFF_ID)));

    assertEquals("POSTED", res.status());
    verify(pelunasanKomplemenService).undo(payoff);
    assertEquals(TransaksiEarlyPayoff.STATUS_REVERSED, payoff.getStatus());

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<JurnalService.MultiLineSpec>> linesCaptor = ArgumentCaptor.forClass(List.class);
    verify(cabangTrxJurnalService)
        .postReversalMirror(
            eq(SYSTEM_DATE),
            eq(JournalEventTypes.TRANSAKSI_REVERSAL),
            eq("Reversal — Pelunasan dipercepat (" + NOREK + ")"),
            eq("salah lunas"),
            linesCaptor.capture(),
            eq(JournalEventTypes.SRC_TRANSAKSI_REVERSAL),
            anyLong(),
            eq(CONTRACT_ID),
            eq(USER_ID),
            nullable(Long.class));
    assertEquals(6, linesCaptor.getValue().size());
  }

  @Test
  void reverseTanpaSnapshot_ditolak() {
    stubPostedPayoff();
    stubPayoffJournals();
    when(pelunasanKomplemenService.alasanTidakDapatDiundo(any()))
        .thenReturn(TransaksiPelunasanReversalKomplemenService.MSG_SNAPSHOT_HILANG);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(
                        NOREK, "coba", null, null, null)));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(TransaksiPelunasanReversalKomplemenService.MSG_SNAPSHOT_HILANG, ex.getMessage());
    verify(pelunasanKomplemenService, never()).undo(any());
  }

  @Test
  void reverseTitipanSetelahPelunasan_ditolak() {
    stubPostedPayoff();
    stubPayoffJournals();
    when(turunanService.alasanTurunan(TransaksiReversal.SRC_EARLY_PAYOFF, PAYOFF_ID))
        .thenReturn(
            "Tidak dapat di-reversal karena masih ada transaksi lanjutan: Setoran Tunai (0112000012222601). Reverse dulu transaksi lanjutan.");

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller, new CreateTransaksiReversalRequest(NOREK, "coba", null, null, null)));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertTrue(ex.getMessage().contains("transaksi lanjutan"));
    verify(pelunasanKomplemenService, never()).undo(any());
  }

  @Test
  void lookupTitipanSetelahPelunasan_tidakEligible() {
    stubPostedPayoff();
    stubPayoffJournals();
    when(turunanService.alasanTurunan(TransaksiReversal.SRC_EARLY_PAYOFF, PAYOFF_ID))
        .thenReturn(
            "Tidak dapat di-reversal karena masih ada transaksi lanjutan: Setoran Tunai (0112000012222601). Reverse dulu transaksi lanjutan.");

    TransaksiReversalLookupResponse res =
        service.lookupJenis(teller, TransaksiReversal.JENIS_PELUNASAN_DIPERCEPAT, NOREK);
    assertEquals(false, res.eligible());
    assertTrue(res.ineligibleReason().contains("transaksi lanjutan"));
  }

  @Test
  void reverseEodHariSama_ditolak() {
    stubPostedPayoff();
    stubPayoffJournals();
    when(pelunasanKomplemenService.alasanTidakDapatDiundo(any()))
        .thenReturn(TransaksiPelunasanReversalKomplemenService.MSG_EOD_HARI_SAMA);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(String.valueOf(PAYOFF_ID), "coba", null, null, null)));
    assertEquals(TransaksiPelunasanReversalKomplemenService.MSG_EOD_HARI_SAMA, ex.getMessage());
  }

  @Test
  void reversePengajuLain_ditolak() {
    TransaksiEarlyPayoff payoff = stubPostedPayoff();
    payoff.setUserPengajuId(OTHER_USER);
    stubPayoffJournals();

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(NOREK, "coba", null, null, null)));
    assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    assertEquals("Hanya transaksi milik Anda yang dapat di-reversal.", ex.getMessage());
  }

  @Test
  void reverseTanggalLain_ditolak() {
    TransaksiEarlyPayoff payoff = stubPostedPayoff();
    payoff.setTanggalSistem(SYSTEM_DATE.minusDays(1));
    stubPayoffJournals();

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(NOREK, "coba", null, null, null)));
    assertEquals("Reversal hanya untuk transaksi tanggal sistem hari ini.", ex.getMessage());
  }

  @Test
  void overlimitRemote_belumUndoKomplemen() {
    stubPostedPayoff();
    stubPayoffJournals();
    when(hakLimitService.resolveLimits(USER_ID))
        .thenReturn(
            new UserLimitsDto(
                null, null, null, null, null, null, null, new BigDecimal("1"), null, null, null));
    when(kandidatService.isKandidatDenganLimit(eq(99L), anyString(), any())).thenReturn(true);
    UserAccount assignee = user(99L);
    when(userAccountRepository.findById(99L)).thenReturn(Optional.of(assignee));
    when(requestRepository.save(any(OtorisasiRequest.class)))
        .thenAnswer(
            inv -> {
              OtorisasiRequest req = inv.getArgument(0);
              setId(req, 501L);
              return req;
            });

    TransaksiReversalMutationResponse res =
        service.create(
            teller,
            new CreateTransaksiReversalRequest(
                NOREK, "overlimit", 99L, OtorisasiJalur.REMOTE, null));

    assertEquals("MENUNGGU_OTOR", res.status());
    verify(pelunasanKomplemenService, never()).undo(any());
    verify(cabangTrxJurnalService, never())
        .postReversalMirror(any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
  }

  @Test
  void applyOtorSetuju_baruUndoDanMirror() {
    TransaksiEarlyPayoff payoff = stubPostedPayoff();
    stubPayoffJournals();
    TransaksiReversal pending = pendingPelunasan(88L, 901L);
    when(reversalRepository.findByOtorisasiRequestId(901L)).thenReturn(Optional.of(pending));
    when(reversalRepository.existsBySourceTableAndSourceIdAndStatusInAndIdNot(
            anyString(), anyLong(), any(), anyLong()))
        .thenReturn(false);

    OtorisasiRequest req = new OtorisasiRequest();
    setId(req, 901L);
    req.setJenis(com.motokredit.access.HakOtorisasiCodes.OTOR_REVERSAL);

    service.applyOtorSetuju(req);

    verify(pelunasanKomplemenService).undo(payoff);
    verify(cabangTrxJurnalService)
        .postReversalMirror(
            eq(SYSTEM_DATE),
            eq(JournalEventTypes.TRANSAKSI_REVERSAL),
            anyString(),
            eq("otor remote"),
            any(),
            eq(JournalEventTypes.SRC_TRANSAKSI_REVERSAL),
            eq(88L),
            eq(CONTRACT_ID),
            eq(USER_ID),
            nullable(Long.class));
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
    verify(earlyPayoffRepository, never()).findById(anyLong());
  }

  private TransaksiEarlyPayoff stubPostedPayoff() {
    TransaksiEarlyPayoff ep = postedPayoff(PAYOFF_ID, USER_ID);
    when(earlyPayoffRepository.findById(PAYOFF_ID)).thenReturn(Optional.of(ep));
    when(earlyPayoffRepository.findByNomorRekeningKreditAndStatusOrderByIdDesc(
            NOREK, TransaksiEarlyPayoff.STATUS_POSTED))
        .thenReturn(List.of(ep));
    return ep;
  }

  private static TransaksiEarlyPayoff postedPayoff(long id, long userId) {
    TransaksiEarlyPayoff ep = new TransaksiEarlyPayoff();
    setId(ep, id);
    ep.setLoanContractId(CONTRACT_ID);
    ep.setNomorRekeningKredit(NOREK);
    ep.setUserPengajuId(userId);
    ep.setTotal(new BigDecimal("10000.00"));
    ep.setTanggalSistem(SYSTEM_DATE);
    ep.setStatus(TransaksiEarlyPayoff.STATUS_POSTED);
    return ep;
  }

  private void stubPayoffJournals() {
    JournalEntry pokok = journal(201L, JournalEventTypes.SRC_EARLY_PAYOFF, PAYOFF_ID);
    JournalEntry bunga = journal(202L, JournalEventTypes.SRC_EARLY_PAYOFF, PAYOFF_ID);
    JournalEntry pair2 = journal(203L, JournalEventTypes.SRC_LOAN_FEE_AMORT_STEP, 55L);
    when(pelunasanKomplemenService.loadPayoffJournals(any())).thenReturn(List.of(pokok, bunga, pair2));
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(201L))
        .thenReturn(
            List.of(
                line(1, 10L, JournalLine.SIDE_DEBET, "8000.00"),
                line(2, 11L, JournalLine.SIDE_KREDIT, "8000.00")));
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(202L))
        .thenReturn(
            List.of(
                line(1, 12L, JournalLine.SIDE_DEBET, "1500.00"),
                line(2, 13L, JournalLine.SIDE_KREDIT, "1500.00")));
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(203L))
        .thenReturn(
            List.of(
                line(1, 14L, JournalLine.SIDE_DEBET, "250.00"),
                line(2, 15L, JournalLine.SIDE_KREDIT, "250.00")));
  }

  private static TransaksiReversal pendingPelunasan(long id, long otorId) {
    TransaksiReversal rev = new TransaksiReversal();
    setId(rev, id);
    rev.setTxnCode(TransaksiTxnCodes.REVERSAL);
    rev.setKodeTransaksi("1499999912222601");
    rev.setSourceTable(TransaksiReversal.SRC_EARLY_PAYOFF);
    rev.setSourceId(PAYOFF_ID);
    rev.setSourceKodeTransaksi(NOREK);
    rev.setUserPengajuId(USER_ID);
    rev.setLoanContractId(CONTRACT_ID);
    rev.setNominal(new BigDecimal("10000.00"));
    rev.setAlasan("otor remote");
    rev.setStatus(TransaksiReversal.STATUS_MENUNGGU_OTOR);
    rev.setOtorisasiRequestId(otorId);
    return rev;
  }

  private static JournalEntry journal(long id, String sourceType, long sourceId) {
    JournalEntry entry = new JournalEntry();
    setId(entry, id);
    entry.setSourceType(sourceType);
    entry.setSourceId(sourceId);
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
