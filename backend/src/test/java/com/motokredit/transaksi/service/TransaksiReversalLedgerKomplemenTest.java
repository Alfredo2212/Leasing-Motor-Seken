package com.motokredit.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalPreviewHelper;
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
import com.motokredit.transaksi.domain.TransaksiKasKasanah;
import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import com.motokredit.transaksi.domain.TransaksiLedgerLokalLine;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiDepositRepository;
import com.motokredit.transaksi.repo.TransaksiExpenseRepository;
import com.motokredit.transaksi.repo.TransaksiIncomeRepository;
import com.motokredit.transaksi.repo.TransaksiKasKasanahRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalLineRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalRepository;
import com.motokredit.transaksi.repo.TransaksiReversalRepository;
import com.motokredit.transaksi.repo.TransaksiTransferRepository;
import com.motokredit.transaksi.repo.TransaksiWithdrawalRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiReversalRequest;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransaksiReversalLedgerKomplemenTest {

  private static final long USER_ID = 4L;
  private static final long LEDGER_ID = 31L;
  private static final long KAS_ID = 41L;
  private static final LocalDate SYSTEM_DATE = LocalDate.of(2026, 12, 22);
  private static final String LEDGER_KODE = "1512000012222601";
  private static final String KAS_KODE = "1212000012222601";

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
  @Mock private com.motokredit.transaksi.repo.TransaksiEarlyPayoffRepository earlyPayoffRepository;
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

  private final AtomicLong reversalIds = new AtomicLong(90);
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
    lenient().when(ledgerKomplemenService.undo(any(), any())).thenReturn(List.of());
    lenient().when(ledgerKomplemenService.alasanTidakDapatDiundo(any())).thenReturn(null);
    lenient().when(turunanService.alasanTurunan(anyString(), anyLong())).thenReturn(null);
  }

  @Test
  void reverseLedgerTanpaKomplemen_postedDanMirrorJurnal() {
    stubLedger();
    stubLedgerJournal();

    TransaksiReversalMutationResponse res =
        service.create(
            teller, new CreateTransaksiReversalRequest(LEDGER_KODE, "salah jurnal", null, null, null));

    assertEquals("POSTED", res.status());
    verify(ledgerKomplemenService).undo(any(TransaksiLedgerLokal.class), anyLong());
    verify(cabangTrxJurnalService)
        .postReversalMirror(any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
  }

  @Test
  void reverseLedgerKomplemenGagal_jurnalTidakDibalik() {
    stubLedger();
    stubLedgerJournal();
    when(ledgerKomplemenService.alasanTidakDapatDiundo(any()))
        .thenReturn(TransaksiLedgerLokalReversalKomplemenService.MSG_JEJAK_JUAL_TIDAK_CUKUP);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(LEDGER_KODE, "coba", null, null, null)));

    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(
        TransaksiLedgerLokalReversalKomplemenService.MSG_JEJAK_JUAL_TIDAK_CUKUP, ex.getMessage());
    verify(cabangTrxJurnalService, never())
        .postReversalMirror(any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    verify(ledgerLokalRepository, never()).save(any());
  }

  @Test
  void reverseKasKasanah_tetapMemanggilMirrorPecahan() {
    TransaksiKasKasanah kas = postedKas();
    when(kasKasanahRepository.findByKodeTransaksi(KAS_KODE)).thenReturn(Optional.of(kas));
    when(kasKasanahRepository.findById(KAS_ID)).thenReturn(Optional.of(kas));
    when(kasKasanahRepository.save(any(TransaksiKasKasanah.class))).thenAnswer(inv -> inv.getArgument(0));
    JournalEntry entry = new JournalEntry();
    setId(entry, 501L);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            TransaksiReversal.SRC_KAS_KASANAH, KAS_ID))
        .thenReturn(List.of(entry));
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(501L))
        .thenReturn(
            List.of(
                journalLine(1, 10L, JournalLine.SIDE_DEBET),
                journalLine(2, 11L, JournalLine.SIDE_KREDIT)));

    TransaksiReversalMutationResponse res =
        service.create(
            teller, new CreateTransaksiReversalRequest(KAS_KODE, "salah kas", null, null, null));

    assertEquals("POSTED", res.status());
    verify(kasKasanahService).applyReversalDenominasi(kas);
    assertEquals(TransaksiKasKasanah.STATUS_REVERSED, kas.getStatus());
  }

  private void stubLedger() {
    TransaksiLedgerLokal ledger = new TransaksiLedgerLokal();
    setId(ledger, LEDGER_ID);
    ledger.setUserTransaksiId(USER_ID);
    ledger.setTxnCode(TransaksiTxnCodes.LEDGER_LOKAL);
    ledger.setKodeTransaksi(LEDGER_KODE);
    ledger.setNominal(new BigDecimal("100000.00"));
    ledger.setTanggalTransaksi(SYSTEM_DATE);
    ledger.setStatus(TransaksiLedgerLokal.STATUS_POSTED);
    ledger.setKomplemenJejakTersimpan(true);
    when(ledgerLokalRepository.findByKodeTransaksi(LEDGER_KODE)).thenReturn(Optional.of(ledger));
    when(ledgerLokalRepository.findById(LEDGER_ID)).thenReturn(Optional.of(ledger));
    when(ledgerLokalRepository.save(any(TransaksiLedgerLokal.class)))
        .thenAnswer(inv -> inv.getArgument(0));

    TransaksiLedgerLokalLine d = ledgerLine(1, "D", 10L);
    TransaksiLedgerLokalLine c = ledgerLine(2, "C", 11L);
    when(ledgerLokalLineRepository.findByLedgerIdOrderByLineNoAsc(LEDGER_ID)).thenReturn(List.of(d, c));
  }

  private void stubLedgerJournal() {
    JournalEntry entry = new JournalEntry();
    setId(entry, 601L);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            TransaksiReversal.SRC_LEDGER_LOKAL, LEDGER_ID))
        .thenReturn(List.of(entry));
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(601L))
        .thenReturn(
            List.of(
                journalLine(1, 10L, JournalLine.SIDE_DEBET),
                journalLine(2, 11L, JournalLine.SIDE_KREDIT)));
  }

  private static TransaksiKasKasanah postedKas() {
    TransaksiKasKasanah kas = new TransaksiKasKasanah();
    setId(kas, KAS_ID);
    kas.setUserTransaksiId(USER_ID);
    kas.setJenis(TransaksiKasKasanah.JENIS_PENERIMAAN);
    kas.setTxnCode(TransaksiTxnCodes.KAS_KASANAH_PENERIMAAN);
    kas.setKodeTransaksi(KAS_KODE);
    kas.setNominal(new BigDecimal("100000.00"));
    kas.setKeterangan("kas");
    kas.setTanggalTransaksi(SYSTEM_DATE);
    kas.setStatus(TransaksiKasKasanah.STATUS_POSTED);
    kas.setCoaDebitId(10L);
    kas.setCoaCreditId(11L);
    return kas;
  }

  private static TransaksiLedgerLokalLine ledgerLine(int no, String side, long coaId) {
    TransaksiLedgerLokalLine line = new TransaksiLedgerLokalLine();
    line.setLineNo(no);
    line.setSide(side);
    line.setCoaId(coaId);
    line.setNominal(new BigDecimal("100000.00"));
    line.setKeterangan("baris");
    return line;
  }

  private static JournalLine journalLine(int no, long coaId, String side) {
    JournalLine line = new JournalLine();
    line.setLineNo((short) no);
    line.setCoaId(coaId);
    line.setSide(side);
    line.setNominal(new BigDecimal("100000.00"));
    return line;
  }

  private static UserAccount user(long id) {
    UserAccount u = new UserAccount();
    setId(u, id);
    u.setUsername("teller");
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
