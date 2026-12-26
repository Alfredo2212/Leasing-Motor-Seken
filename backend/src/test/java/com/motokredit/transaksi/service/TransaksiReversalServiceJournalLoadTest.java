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
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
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
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.printvalidasi.PrintValidasiService;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.transaksi.domain.TransaksiDeposit;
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
class TransaksiReversalServiceJournalLoadTest {

  private static final long USER_ID = 4L;
  private static final long DEPOSIT_ID = 11L;
  private static final long CONTRACT_ID = 21L;
  private static final LocalDate SYSTEM_DATE = LocalDate.of(2026, 12, 22);
  private static final String SETORAN_KODE = "0112000012222601";
  private static final String REVERSAL_KODE = "1412000012222601";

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

  private final AtomicLong reversalIds = new AtomicLong(50);
  private UserAccount teller;
  private TransaksiReversalService service;

  @BeforeEach
  void setUp() {
    teller = user(USER_ID, "teller");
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
    lenient()
        .when(
            reversalRepository.existsBySourceTableAndSourceIdAndStatusInAndIdNot(
                anyString(), anyLong(), any(), anyLong()))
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
        .when(cabangTrxJurnalService.postReversalMirror(
            any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
        .thenReturn(new JournalEntry());
    lenient().when(authorizedByResolver.resolveAuthorizedByUserId(nullable(Long.class))).thenReturn(null);
    lenient().when(turunanService.alasanTurunan(anyString(), anyLong())).thenReturn(null);
  }

  @Test
  void reverseSetoranSatuJurnal_membalikSemuaBarisTermasukRak() {
    stubPostedSetoran();
    JournalEntry entry = journal(101L);
    stubJournals(List.of(entry));
    stubLines(
        101L,
        List.of(
            line(1, 10L, JournalLine.SIDE_DEBET, "100000.00", "001"),
            line(2, 90L, JournalLine.SIDE_KREDIT, "100000.00", "001"),
            line(3, 91L, JournalLine.SIDE_DEBET, "100000.00", "002"),
            line(4, 11L, JournalLine.SIDE_KREDIT, "100000.00", "002")));

    TransaksiReversalMutationResponse res =
        service.create(teller, new CreateTransaksiReversalRequest(SETORAN_KODE, "salah input", null, null, null));

    assertEquals("POSTED", res.status());
    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<com.motokredit.accounting.service.JurnalService.MultiLineSpec>> linesCaptor =
        ArgumentCaptor.forClass(List.class);
    verify(cabangTrxJurnalService)
        .postReversalMirror(
            eq(SYSTEM_DATE),
            eq(JournalEventTypes.TRANSAKSI_REVERSAL),
            eq("Reversal — Setoran Tunai (" + SETORAN_KODE + ")"),
            eq("salah input"),
            linesCaptor.capture(),
            eq(JournalEventTypes.SRC_TRANSAKSI_REVERSAL),
            anyLong(),
            eq(CONTRACT_ID),
            eq(USER_ID),
            nullable(Long.class));
    List<com.motokredit.accounting.service.JurnalService.MultiLineSpec> original = linesCaptor.getValue();
    assertEquals(4, original.size());
    assertEquals(10L, original.get(0).coaId());
    assertEquals("001", original.get(0).kodeCabang());
    assertEquals(91L, original.get(2).coaId());
    assertEquals("002", original.get(2).kodeCabang());
    verify(journalEntryRepository, never())
        .findFirstBySourceTypeAndSourceIdOrderByIdAsc(anyString(), anyLong());
  }

  @Test
  void reverseSumberLebihDariSatuJurnal_memuatSemuaBaris() {
    stubPostedSetoran();
    stubJournals(List.of(journal(201L), journal(202L)));
    stubLines(
        201L,
        List.of(
            line(1, 10L, JournalLine.SIDE_DEBET, "50000.00", "001"),
            line(2, 11L, JournalLine.SIDE_KREDIT, "50000.00", "001")));
    stubLines(
        202L,
        List.of(
            line(1, 20L, JournalLine.SIDE_DEBET, "25000.00", "002"),
            line(2, 21L, JournalLine.SIDE_KREDIT, "25000.00", "002")));

    service.create(teller, new CreateTransaksiReversalRequest(SETORAN_KODE, "koreksi", null, null, null));

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<com.motokredit.accounting.service.JurnalService.MultiLineSpec>> linesCaptor =
        ArgumentCaptor.forClass(List.class);
    verify(cabangTrxJurnalService)
        .postReversalMirror(
            eq(SYSTEM_DATE),
            eq(JournalEventTypes.TRANSAKSI_REVERSAL),
            anyString(),
            eq("koreksi"),
            linesCaptor.capture(),
            eq(JournalEventTypes.SRC_TRANSAKSI_REVERSAL),
            anyLong(),
            eq(CONTRACT_ID),
            eq(USER_ID),
            nullable(Long.class));
    List<com.motokredit.accounting.service.JurnalService.MultiLineSpec> original = linesCaptor.getValue();
    assertEquals(4, original.size());
    assertEquals(10L, original.get(0).coaId());
    assertEquals(11L, original.get(1).coaId());
    assertEquals(20L, original.get(2).coaId());
    assertEquals(21L, original.get(3).coaId());
    assertEquals("002", original.get(2).kodeCabang());
  }

  @Test
  void reverseKode14_ditolak() {
    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(REVERSAL_KODE, "coba reverse", null, null, null)));

    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals("Transaksi Reversal (kode 14) tidak dapat di-reversal lagi.", ex.getMessage());
    verify(cabangTrxJurnalService, never())
        .postReversalMirror(any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
  }

  @Test
  void lookupSetoran_menampilkanSemuaJurnalDanKomplemen() {
    stubPostedSetoran();
    stubJournals(List.of(journal(201L), journal(202L)));
    stubLines(
        201L,
        List.of(
            line(1, 10L, JournalLine.SIDE_DEBET, "50000.00", "001"),
            line(2, 11L, JournalLine.SIDE_KREDIT, "50000.00", "001")));
    stubLines(
        202L,
        List.of(
            line(1, 20L, JournalLine.SIDE_DEBET, "25000.00", "002"),
            line(2, 21L, JournalLine.SIDE_KREDIT, "25000.00", "002")));
    when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.of(teller));

    TransaksiReversalLookupResponse res = service.lookup(teller, SETORAN_KODE);

    assertTrue(res.eligible());
    assertEquals("TELLER", res.jenis());
    assertEquals(SETORAN_KODE, res.identifier());
    assertEquals(2, res.journals().size());
    assertEquals(2, res.journals().get(0).lines().size());
    assertEquals(2, res.journals().get(1).lines().size());
    assertTrue(
        res.komplemen().stream()
            .anyMatch(k -> k.aspek().contains("Saldo titipan") && "0.00".equals(k.sesudah())));
  }

  @Test
  void lookupSetoranTurunan_daftarPemblokirTampil() {
    stubPostedSetoran();
    stubJournals(List.of(journal(101L)));
    stubLines(
        101L,
        List.of(
            line(1, 10L, JournalLine.SIDE_DEBET, "100000.00", "001"),
            line(2, 11L, JournalLine.SIDE_KREDIT, "100000.00", "001")));
    when(turunanService.alasanTurunan(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID))
        .thenReturn(
            "Tidak dapat di-reversal karena masih ada transaksi lanjutan: Penarikan Tunai (0312000012222601). Reverse dulu transaksi lanjutan.");
    when(turunanService.daftarTurunan(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID))
        .thenReturn(List.of("Penarikan Tunai (0312000012222601)"));

    TransaksiReversalLookupResponse res = service.lookup(teller, SETORAN_KODE);

    assertTrue(!res.eligible());
    assertTrue(res.ineligibleReason().contains("Penarikan Tunai"));
    assertEquals(List.of("Penarikan Tunai (0312000012222601)"), res.turunan());
  }

  @Test
  void lookupKode14_ditolak() {
    ApiException ex = assertThrows(ApiException.class, () -> service.lookup(teller, REVERSAL_KODE));
    assertEquals("Transaksi Reversal (kode 14) tidak dapat di-reversal lagi.", ex.getMessage());
  }

  @Test
  void previewOtorReversal_menampilkanSemuaBarisSumber() {
    stubPostedSetoran();
    stubJournals(List.of(journal(301L), journal(302L)));
    stubLines(
        301L,
        List.of(
            line(1, 10L, JournalLine.SIDE_DEBET, "50000.00", "001"),
            line(2, 11L, JournalLine.SIDE_KREDIT, "50000.00", "001")));
    stubLines(
        302L,
        List.of(
            line(1, 20L, JournalLine.SIDE_DEBET, "25000.00", null),
            line(2, 21L, JournalLine.SIDE_KREDIT, "25000.00", null)));

    TransaksiReversal pending = pendingReversal(77L, 900L);
    when(reversalRepository.findByOtorisasiRequestId(900L)).thenReturn(Optional.of(pending));
    when(cabangTrxJurnalService.buildReversalMirrorLines(any(), anyString(), anyString()))
        .thenAnswer(inv -> inv.getArgument(0));
    when(jurnalPreviewHelper.fromMulti(any(), eq(JournalEventTypes.TRANSAKSI_REVERSAL), eq("REVERSAL")))
        .thenReturn(List.of());

    OtorisasiRequest req = new OtorisasiRequest();
    setId(req, 900L);
    req.setJenis(HakOtorisasiCodes.OTOR_REVERSAL);

    service.previewJurnalFromOtor(req);

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<com.motokredit.accounting.service.JurnalService.MultiLineSpec>> linesCaptor =
        ArgumentCaptor.forClass(List.class);
    verify(cabangTrxJurnalService)
        .buildReversalMirrorLines(
            linesCaptor.capture(),
            eq("Reversal — Setoran Tunai (" + SETORAN_KODE + ")"),
            eq("otor remote"));
    assertEquals(4, linesCaptor.getValue().size());
    assertEquals(20L, linesCaptor.getValue().get(2).coaId());
    verify(cabangTrxJurnalService, never())
        .postReversalMirror(any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
  }

  @Test
  void applyOtorSetujuRemote_mirrorSemuaJurnalSumber() {
    stubPostedSetoran();
    stubJournals(List.of(journal(401L), journal(402L)));
    stubLines(
        401L,
        List.of(
            line(1, 10L, JournalLine.SIDE_DEBET, "50000.00", "001"),
            line(2, 11L, JournalLine.SIDE_KREDIT, "50000.00", "001")));
    stubLines(
        402L,
        List.of(
            line(1, 20L, JournalLine.SIDE_DEBET, "25000.00", "002"),
            line(2, 21L, JournalLine.SIDE_KREDIT, "25000.00", "002")));

    TransaksiReversal pending = pendingReversal(88L, 901L);
    when(reversalRepository.findByOtorisasiRequestId(901L)).thenReturn(Optional.of(pending));

    OtorisasiRequest req = new OtorisasiRequest();
    setId(req, 901L);
    req.setJenis(HakOtorisasiCodes.OTOR_REVERSAL);

    service.applyOtorSetuju(req);

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<com.motokredit.accounting.service.JurnalService.MultiLineSpec>> linesCaptor =
        ArgumentCaptor.forClass(List.class);
    verify(cabangTrxJurnalService)
        .postReversalMirror(
            eq(SYSTEM_DATE),
            eq(JournalEventTypes.TRANSAKSI_REVERSAL),
            anyString(),
            eq("otor remote"),
            linesCaptor.capture(),
            eq(JournalEventTypes.SRC_TRANSAKSI_REVERSAL),
            eq(88L),
            eq(CONTRACT_ID),
            eq(USER_ID),
            nullable(Long.class));
    assertEquals(4, linesCaptor.getValue().size());
    assertTrue(TransaksiReversal.STATUS_POSTED.equals(pending.getStatus()));
  }

  private void stubPostedSetoran() {
    TransaksiDeposit deposit = postedSetoran();
    when(depositRepository.findByKodeTransaksi(SETORAN_KODE)).thenReturn(Optional.of(deposit));
    when(depositRepository.findById(DEPOSIT_ID)).thenReturn(Optional.of(deposit));
    when(depositRepository.save(any(TransaksiDeposit.class))).thenAnswer(inv -> inv.getArgument(0));

    ContractBalance bal = new ContractBalance();
    bal.setLoanContractId(CONTRACT_ID);
    bal.setSaldoTitipan(new BigDecimal("100000.00"));
    when(balanceRepository.findById(CONTRACT_ID)).thenReturn(Optional.of(bal));
    when(balanceRepository.save(any(ContractBalance.class))).thenAnswer(inv -> inv.getArgument(0));
  }

  private void stubJournals(List<JournalEntry> entries) {
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID))
        .thenReturn(entries);
  }

  private void stubLines(long journalId, List<JournalLine> lines) {
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(journalId)).thenReturn(lines);
  }

  private static TransaksiDeposit postedSetoran() {
    TransaksiDeposit d = new TransaksiDeposit();
    setId(d, DEPOSIT_ID);
    d.setLoanContractId(CONTRACT_ID);
    d.setUserTransaksiId(USER_ID);
    d.setNomorRekeningKredit("123");
    d.setNominal(new BigDecimal("100000.00"));
    d.setMetode(TransaksiDeposit.METODE_TUNAI);
    d.setKeterangan("setor");
    d.setTanggalSetor(SYSTEM_DATE);
    d.setStatus(TransaksiDeposit.STATUS_POSTED);
    d.setCoaDebitId(10L);
    d.setCoaCreditId(11L);
    d.setTxnCode(TransaksiTxnCodes.SETORAN_TUNAI);
    d.setKodeTransaksi(SETORAN_KODE);
    return d;
  }

  private static TransaksiReversal pendingReversal(long id, long otorId) {
    TransaksiReversal rev = new TransaksiReversal();
    setId(rev, id);
    rev.setTxnCode(TransaksiTxnCodes.REVERSAL);
    rev.setKodeTransaksi("1499999912222601");
    rev.setSourceTxnCode(TransaksiTxnCodes.SETORAN_TUNAI);
    rev.setSourceTable(TransaksiReversal.SRC_DEPOSIT);
    rev.setSourceId(DEPOSIT_ID);
    rev.setSourceKodeTransaksi(SETORAN_KODE);
    rev.setUserPengajuId(USER_ID);
    rev.setLoanContractId(CONTRACT_ID);
    rev.setNominal(new BigDecimal("100000.00"));
    rev.setAlasan("otor remote");
    rev.setStatus(TransaksiReversal.STATUS_MENUNGGU_OTOR);
    rev.setOtorisasiRequestId(otorId);
    return rev;
  }

  private static JournalEntry journal(long id) {
    JournalEntry entry = new JournalEntry();
    setId(entry, id);
    entry.setSourceType(TransaksiReversal.SRC_DEPOSIT);
    entry.setSourceId(DEPOSIT_ID);
    return entry;
  }

  private static JournalLine line(int lineNo, long coaId, String side, String nominal, String cabang) {
    JournalLine line = new JournalLine();
    line.setLineNo((short) lineNo);
    line.setCoaId(coaId);
    line.setSide(side);
    line.setNominal(new BigDecimal(nominal));
    line.setKodeCabang(cabang);
    return line;
  }

  private static UserAccount user(long id, String username) {
    UserAccount u = new UserAccount();
    setId(u, id);
    u.setUsername(username);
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
