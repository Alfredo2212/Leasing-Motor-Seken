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
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.printvalidasi.PrintValidasiService;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.transaksi.domain.TransaksiReversal;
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
import java.time.LocalDate;
import java.util.List;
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
class TransaksiReversalPersediaanServiceTest {

  private static final long USER_ID = 4L;
  private static final long UNIT_ID = 12L;
  private static final LocalDate SYSTEM_DATE = LocalDate.of(2026, 12, 22);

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
    lenient()
        .when(persediaanKomplemenService.alasanTidakDapatDiundo(anyString(), anyLong()))
        .thenReturn(null);
  }

  @Test
  void reversePengadaan_undoLaluJurnalLawan() {
    stubPengadaan();
    stubJournalLines();

    TransaksiReversalMutationResponse res =
        service.create(
            teller,
            new CreateTransaksiReversalRequest(
                null,
                "salah input",
                null,
                null,
                null,
                TransaksiReversal.JENIS_PERSEDIAAN_PENGADAAN,
                "12"));

    assertEquals("POSTED", res.status());
    verify(persediaanKomplemenService).undo(TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN, UNIT_ID);
    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<JurnalService.MultiLineSpec>> lines = ArgumentCaptor.forClass(List.class);
    verify(cabangTrxJurnalService)
        .postReversalMirror(
            eq(SYSTEM_DATE),
            eq(JournalEventTypes.TRANSAKSI_REVERSAL),
            eq("Reversal — Persediaan — pengadaan (#12)"),
            eq("salah input"),
            lines.capture(),
            eq(JournalEventTypes.SRC_TRANSAKSI_REVERSAL),
            anyLong(),
            nullable(Long.class),
            eq(USER_ID),
            nullable(Long.class));
    assertEquals(2, lines.getValue().size());
  }

  @Test
  void reversePengadaanSetelahJual_ditolak() {
    stubPengadaan();
    when(persediaanKomplemenService.alasanTidakDapatDiundo(
            TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN, UNIT_ID))
        .thenReturn(
            "Tidak dapat di-reversal karena masih ada transaksi lanjutan: Jual kendaraan via Ledger (#12). Reverse dulu transaksi lanjutan.");

    TransaksiReversalLookupResponse lookup =
        service.lookupJenis(teller, TransaksiReversal.JENIS_PERSEDIAAN_PENGADAAN, "#12");

    assertTrue(!lookup.eligible());
    assertTrue(lookup.ineligibleReason().contains("Jual kendaraan"));
    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(
                        null,
                        "salah",
                        null,
                        null,
                        null,
                        TransaksiReversal.JENIS_PERSEDIAAN_PENGADAAN,
                        "12")));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
  }

  @Test
  void reversePengadaanOrangLain_ditolak() {
    stubPengadaan();
    UserAccount other = user(9L);
    when(hakLimitService.resolveLimits(9L))
        .thenReturn(
            new UserLimitsDto(
                null, null, null, null, null, null, null, new BigDecimal("999999999"), null, null,
                null));

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    other,
                    new CreateTransaksiReversalRequest(
                        null,
                        "bukan milik saya",
                        null,
                        null,
                        null,
                        TransaksiReversal.JENIS_PERSEDIAAN_PENGADAAN,
                        "12")));
    assertEquals("Hanya transaksi milik Anda yang dapat di-reversal.", ex.getMessage());
  }

  private void stubPengadaan() {
    var src =
        new TransaksiPersediaanReversalKomplemenService.PersediaanSource(
            TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN,
            UNIT_ID,
            TransaksiReversal.JENIS_PERSEDIAAN_PENGADAAN,
            "#12",
            USER_ID,
            "POSTED",
            SYSTEM_DATE,
            new BigDecimal("10000.00"),
            "Persediaan — pengadaan",
            null,
            null,
            200L);
    when(persediaanKomplemenService.resolveJenis(
            TransaksiReversal.JENIS_PERSEDIAAN_PENGADAAN, "12"))
        .thenReturn(src);
    when(persediaanKomplemenService.resolveJenis(
            TransaksiReversal.JENIS_PERSEDIAAN_PENGADAAN, "#12"))
        .thenReturn(src);
    JournalEntry journal = new JournalEntry();
    setId(journal, 200L);
    when(persediaanKomplemenService.loadJournals(TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN, UNIT_ID))
        .thenReturn(List.of(journal));
  }

  private void stubJournalLines() {
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(200L))
        .thenReturn(
            List.of(
                line(1, 10L, JournalLine.SIDE_DEBET, "10000.00"),
                line(2, 11L, JournalLine.SIDE_KREDIT, "10000.00")));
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
