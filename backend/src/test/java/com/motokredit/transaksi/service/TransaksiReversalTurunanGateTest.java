package com.motokredit.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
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
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.pembukuan.rincianaba.domain.RincianAba;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaJenis;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaStatus;
import com.motokredit.pembukuan.rincianaba.service.RincianAbaService;
import com.motokredit.transaksi.domain.TransaksiDeposit;
import com.motokredit.transaksi.domain.TransaksiKasKasanah;
import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import com.motokredit.transaksi.domain.TransaksiLedgerLokalLine;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.domain.TransaksiTransfer;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.domain.TransaksiWithdrawal;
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
import java.time.Instant;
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
class TransaksiReversalTurunanGateTest {

  private static final long USER_ID = 4L;
  private static final long DEPOSIT_ID = 11L;
  private static final long WITHDRAWAL_ID = 12L;
  private static final long TRANSFER_ID = 13L;
  private static final long CONTRACT_SUMBER = 21L;
  private static final long CONTRACT_TUJUAN = 22L;
  private static final long LEDGER_BUKA_ID = 31L;
  private static final long LEDGER_MUTASI_ID = 32L;
  private static final long COA_TABUNGAN = 70L;
  private static final LocalDate SYSTEM_DATE = LocalDate.of(2026, 12, 22);
  private static final Instant T1 = Instant.parse("2026-12-22T03:00:00Z");
  private static final Instant T2 = Instant.parse("2026-12-22T04:00:00Z");
  private static final String SETORAN_KODE = "0112000012222601";
  private static final String PENARIKAN_KODE = "0312000012222601";
  private static final String LEDGER_BUKA_KODE = "1512000012222601";
  private static final String LEDGER_MUTASI_KODE = "1513000012222601";
  private static final String KAS_KODE = "1312000012222601";
  private static final String KAS_LANJUT_KODE = "1213000012222601";
  private static final long KAS_ID = 41L;
  private static final long KAS_LANJUT_ID = 42L;
  private static final long DEPOSITO_ABA_ID = 80L;
  private static final long COA_DEPOSITO = 71L;
  private static final long LEDGER_DEPOSITO_ID = 33L;
  private static final String LEDGER_DEPOSITO_KODE = "1514000012222601";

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
  @Mock private TransaksiPersediaanRepository persediaanRepository;
  @Mock private RincianAbaService rincianAbaService;

  private final AtomicLong reversalIds = new AtomicLong(50);
  private UserAccount teller;
  private TransaksiReversalService service;
  private TransaksiDeposit deposit;
  private TransaksiWithdrawal withdrawal;

  @BeforeEach
  void setUp() {
    teller = user(USER_ID);
    TransaksiReversalTurunanService turunanService =
        new TransaksiReversalTurunanService(
            depositRepository,
            withdrawalRepository,
            transferRepository,
            incomeRepository,
            expenseRepository,
            kasKasanahRepository,
            kasKasanahService,
            ledgerLokalRepository,
            ledgerLokalLineRepository,
            persediaanRepository,
            rincianAbaService,
            userAccountRepository,
            cabangTrxJurnalService);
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
            authorizedByResolver);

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
                setField(row, "id", reversalIds.getAndIncrement());
              }
              return row;
            });
    lenient()
        .when(
            cabangTrxJurnalService.postReversalMirror(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
        .thenReturn(new JournalEntry());
    lenient().when(authorizedByResolver.resolveAuthorizedByUserId(nullable(Long.class))).thenReturn(null);
    lenient().when(ledgerKomplemenService.alasanTidakDapatDiundo(any())).thenReturn(null);
    stubEmptyTitipanLists();
  }

  @Test
  void lookupSetoranSetelahPenarikan_tidakEligibleDenganPesanTurunan() {
    stubSetoranDanPenarikan(TransaksiWithdrawal.STATUS_POSTED);
    stubJournal(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID, 101L);

    TransaksiReversalLookupResponse lookup = service.lookup(teller, SETORAN_KODE);

    assertFalse(lookup.eligible());
    assertTrue(lookup.ineligibleReason().startsWith(TransaksiReversalTurunanService.MSG_PREFIX));
    assertTrue(lookup.ineligibleReason().contains(PENARIKAN_KODE));
    assertTrue(lookup.ineligibleReason().endsWith(TransaksiReversalTurunanService.MSG_SUFFIX));
  }

  @Test
  void createSetoranSetelahPenarikan_ditolak() {
    stubSetoranDanPenarikan(TransaksiWithdrawal.STATUS_POSTED);
    stubJournal(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID, 101L);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(SETORAN_KODE, "koreksi", null, null, null)));

    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertTrue(ex.getMessage().contains("transaksi lanjutan"));
    verify(cabangTrxJurnalService, never())
        .postReversalMirror(any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
  }

  @Test
  void setelahPenarikanDireverse_setoranBolehDireverse() {
    stubSetoranDanPenarikan(TransaksiWithdrawal.STATUS_REVERSED);
    stubSetoranSiapReverse();

    TransaksiReversalLookupResponse lookup = service.lookup(teller, SETORAN_KODE);
    assertTrue(lookup.eligible());

    TransaksiReversalMutationResponse res =
        service.create(
            teller, new CreateTransaksiReversalRequest(SETORAN_KODE, "koreksi", null, null, null));
    assertEquals("POSTED", res.status());
  }

  @Test
  void reverseTanpaTurunan_tetapSukses() {
    stubPostedSetoran();
    stubSetoranSiapReverse();

    TransaksiReversalMutationResponse res =
        service.create(
            teller, new CreateTransaksiReversalRequest(SETORAN_KODE, "salah input", null, null, null));

    assertEquals("POSTED", res.status());
  }

  @Test
  void pemindahbukuanLebihBaru_memblokirReverseSetoranSumber() {
    stubPostedSetoran();
    stubJournal(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID, 101L);
    TransaksiTransfer transfer = postedTransfer();
    when(transferRepository.findByLoanInvolvedOrderByCreatedAtDesc(CONTRACT_SUMBER))
        .thenReturn(List.of(transfer));

    TransaksiReversalLookupResponse lookup = service.lookup(teller, SETORAN_KODE);

    assertFalse(lookup.eligible());
    assertTrue(lookup.ineligibleReason().contains(transfer.getKodeTransaksi()));
  }

  @Test
  void pemindahbukuanLebihBaru_memblokirReverseSetoranTujuan() {
    stubPostedSetoran();
    deposit.setLoanContractId(CONTRACT_TUJUAN);
    stubJournal(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID, 101L);
    TransaksiTransfer transfer = postedTransfer();
    when(transferRepository.findByLoanInvolvedOrderByCreatedAtDesc(CONTRACT_TUJUAN))
        .thenReturn(List.of(transfer));

    TransaksiReversalLookupResponse lookup = service.lookup(teller, SETORAN_KODE);

    assertFalse(lookup.eligible());
    assertTrue(lookup.ineligibleReason().contains("Pemindahbukuan"));
  }

  @Test
  void ledgerBukaRekeningLaluMutasi_reversePembukaanDitolak() {
    stubLedgerBuka();
    TransaksiLedgerLokal mutasi = postedLedger(LEDGER_MUTASI_ID, LEDGER_MUTASI_KODE, T2);
    TransaksiLedgerLokalLine laterLine = ledgerLine(LEDGER_MUTASI_ID, 1, "D", COA_TABUNGAN);
    when(ledgerLokalLineRepository.findPostedLaterLinesOnCoa(COA_TABUNGAN, LEDGER_BUKA_ID, T1))
        .thenReturn(List.of(laterLine));
    when(ledgerLokalRepository.findById(LEDGER_MUTASI_ID)).thenReturn(Optional.of(mutasi));

    TransaksiReversalLookupResponse lookup = service.lookup(teller, LEDGER_BUKA_KODE);

    assertFalse(lookup.eligible());
    assertTrue(lookup.ineligibleReason().contains(LEDGER_MUTASI_KODE));
    assertTrue(lookup.ineligibleReason().startsWith(TransaksiReversalTurunanService.MSG_PREFIX));
  }

  @Test
  void lookupKasKasanah_pecahanTidakBisaMirror_tidakEligible() {
    TransaksiKasKasanah kas = postedKas(KAS_ID, KAS_KODE, TransaksiKasKasanah.JENIS_PENGEMBALIAN, T1);
    TransaksiKasKasanah lanjut =
        postedKas(KAS_LANJUT_ID, KAS_LANJUT_KODE, TransaksiKasKasanah.JENIS_PENERIMAAN, T2);
    when(kasKasanahRepository.findByKodeTransaksi(KAS_KODE)).thenReturn(Optional.of(kas));
    when(kasKasanahRepository.findById(KAS_ID)).thenReturn(Optional.of(kas));
    when(kasKasanahRepository.findByStatusOrderByCreatedAtAsc(TransaksiKasKasanah.STATUS_POSTED))
        .thenReturn(List.of(kas, lanjut));
    when(kasKasanahService.alasanReversalDenominasiTidakAman(kas))
        .thenReturn(KasKasanahDenominasiStokService.MSG_DENOMINASI_TIDAK_VALID);
    UserAccount kasUser = user(USER_ID);
    when(userAccountRepository.findById(USER_ID)).thenReturn(Optional.of(kasUser));
    when(cabangTrxJurnalService.resolveHomePoster(kasUser)).thenReturn("001");
    stubJournal(TransaksiReversal.SRC_KAS_KASANAH, KAS_ID, 501L);

    TransaksiReversalLookupResponse lookup = service.lookup(teller, KAS_KODE);

    assertFalse(lookup.eligible());
    assertTrue(lookup.ineligibleReason().contains(KAS_LANJUT_KODE));
    assertTrue(lookup.ineligibleReason().startsWith(TransaksiReversalTurunanService.MSG_PREFIX));
  }

  @Test
  void lookupDepositoSudahDicairkan_reversePenempatanDitolak() {
    TransaksiLedgerLokal ledger = postedLedger(LEDGER_DEPOSITO_ID, LEDGER_DEPOSITO_KODE, T1);
    when(ledgerLokalRepository.findByKodeTransaksi(LEDGER_DEPOSITO_KODE)).thenReturn(Optional.of(ledger));
    when(ledgerLokalRepository.findById(LEDGER_DEPOSITO_ID)).thenReturn(Optional.of(ledger));
    TransaksiLedgerLokalLine debit = ledgerLine(LEDGER_DEPOSITO_ID, 1, "D", COA_DEPOSITO);
    debit.setPenempatanDeposito(true);
    debit.setRincianAbaId(DEPOSITO_ABA_ID);
    TransaksiLedgerLokalLine kredit = ledgerLine(LEDGER_DEPOSITO_ID, 2, "C", 11L);
    when(ledgerLokalLineRepository.findByLedgerIdOrderByLineNoAsc(LEDGER_DEPOSITO_ID))
        .thenReturn(List.of(debit, kredit));
    RincianAba deposito = new RincianAba();
    setField(deposito, "id", DEPOSITO_ABA_ID);
    deposito.setJenis(RincianAbaJenis.DEPOSITO);
    deposito.setStatus(RincianAbaStatus.NONAKTIF);
    deposito.setNomorRekening("DEP-1");
    when(rincianAbaService.requireById(DEPOSITO_ABA_ID)).thenReturn(deposito);
    stubJournal(TransaksiReversal.SRC_LEDGER_LOKAL, LEDGER_DEPOSITO_ID, 701L);

    TransaksiReversalLookupResponse lookup = service.lookup(teller, LEDGER_DEPOSITO_KODE);

    assertFalse(lookup.eligible());
    assertTrue(lookup.ineligibleReason().contains("Pencairan Deposito"));
  }

  @Test
  void applyOtorSetuju_cekUlangTurunanJikaMunculSaatMenunggu() {
    stubSetoranDanPenarikan(TransaksiWithdrawal.STATUS_POSTED);
    stubJournal(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID, 101L);
    TransaksiReversal pending = pendingReversal(88L, 901L);
    when(reversalRepository.findByOtorisasiRequestId(901L)).thenReturn(Optional.of(pending));

    OtorisasiRequest req = new OtorisasiRequest();
    setField(req, "id", 901L);
    req.setJenis(HakOtorisasiCodes.OTOR_REVERSAL);

    ApiException ex = assertThrows(ApiException.class, () -> service.applyOtorSetuju(req));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertTrue(ex.getMessage().contains(PENARIKAN_KODE));
    verify(cabangTrxJurnalService, never())
        .postReversalMirror(any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
  }

  private void stubEmptyTitipanLists() {
    lenient().when(depositRepository.findByLoanContractIdOrderByCreatedAtDesc(anyLong())).thenReturn(List.of());
    lenient()
        .when(withdrawalRepository.findByLoanContractIdOrderByCreatedAtDesc(anyLong()))
        .thenReturn(List.of());
    lenient().when(transferRepository.findByLoanInvolvedOrderByCreatedAtDesc(anyLong())).thenReturn(List.of());
    lenient().when(incomeRepository.findByLoanContractIdOrderByCreatedAtDesc(anyLong())).thenReturn(List.of());
    lenient().when(expenseRepository.findByLoanContractIdOrderByCreatedAtDesc(anyLong())).thenReturn(List.of());
    lenient()
        .when(ledgerLokalLineRepository.findPostedLaterLinesOnCoa(anyLong(), anyLong(), any()))
        .thenReturn(List.of());
  }

  private void stubSetoranDanPenarikan(String withdrawalStatus) {
    stubPostedSetoran();
    withdrawal = postedPenarikan(withdrawalStatus);
    when(withdrawalRepository.findById(WITHDRAWAL_ID)).thenReturn(Optional.of(withdrawal));
    when(withdrawalRepository.findByLoanContractIdOrderByCreatedAtDesc(CONTRACT_SUMBER))
        .thenReturn(List.of(withdrawal));
  }

  private void stubPostedSetoran() {
    deposit = postedSetoran();
    when(depositRepository.findByKodeTransaksi(SETORAN_KODE)).thenReturn(Optional.of(deposit));
    when(depositRepository.findById(DEPOSIT_ID)).thenReturn(Optional.of(deposit));
    when(depositRepository.save(any(TransaksiDeposit.class))).thenAnswer(inv -> inv.getArgument(0));
    when(depositRepository.findByLoanContractIdOrderByCreatedAtDesc(deposit.getLoanContractId()))
        .thenReturn(List.of(deposit));
  }

  private void stubSetoranSiapReverse() {
    stubJournal(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID, 101L);
    ContractBalance bal = new ContractBalance();
    bal.setLoanContractId(deposit.getLoanContractId());
    bal.setSaldoTitipan(new BigDecimal("100000.00"));
    when(balanceRepository.findById(deposit.getLoanContractId())).thenReturn(Optional.of(bal));
    when(balanceRepository.save(any(ContractBalance.class))).thenAnswer(inv -> inv.getArgument(0));
  }

  private void stubLedgerBuka() {
    TransaksiLedgerLokal ledger = postedLedger(LEDGER_BUKA_ID, LEDGER_BUKA_KODE, T1);
    when(ledgerLokalRepository.findByKodeTransaksi(LEDGER_BUKA_KODE)).thenReturn(Optional.of(ledger));
    when(ledgerLokalRepository.findById(LEDGER_BUKA_ID)).thenReturn(Optional.of(ledger));
    TransaksiLedgerLokalLine debit = ledgerLine(LEDGER_BUKA_ID, 1, "D", COA_TABUNGAN);
    debit.setPembukaanRekening(true);
    TransaksiLedgerLokalLine kredit = ledgerLine(LEDGER_BUKA_ID, 2, "C", 11L);
    when(ledgerLokalLineRepository.findByLedgerIdOrderByLineNoAsc(LEDGER_BUKA_ID))
        .thenReturn(List.of(debit, kredit));
    stubJournal(TransaksiReversal.SRC_LEDGER_LOKAL, LEDGER_BUKA_ID, 601L);
  }

  private void stubJournal(String sourceType, long sourceId, long journalId) {
    JournalEntry entry = new JournalEntry();
    setField(entry, "id", journalId);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(sourceType, sourceId))
        .thenReturn(List.of(entry));
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(journalId))
        .thenReturn(
            List.of(
                journalLine(1, 10L, JournalLine.SIDE_DEBET),
                journalLine(2, 11L, JournalLine.SIDE_KREDIT)));
  }

  private TransaksiDeposit postedSetoran() {
    TransaksiDeposit d = new TransaksiDeposit();
    setField(d, "id", DEPOSIT_ID);
    setField(d, "createdAt", T1);
    d.setLoanContractId(CONTRACT_SUMBER);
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

  private TransaksiWithdrawal postedPenarikan(String status) {
    TransaksiWithdrawal w = new TransaksiWithdrawal();
    setField(w, "id", WITHDRAWAL_ID);
    setField(w, "createdAt", T2);
    w.setLoanContractId(CONTRACT_SUMBER);
    w.setUserTransaksiId(USER_ID);
    w.setNomorRekeningKredit("123");
    w.setNominal(new BigDecimal("25000.00"));
    w.setMetode(TransaksiWithdrawal.METODE_TUNAI);
    w.setKeterangan("tarik");
    w.setTanggalTarik(SYSTEM_DATE);
    w.setStatus(status);
    w.setCoaDebitId(11L);
    w.setCoaCreditId(10L);
    w.setTxnCode(TransaksiTxnCodes.PENARIKAN_TUNAI);
    w.setKodeTransaksi(PENARIKAN_KODE);
    return w;
  }

  private TransaksiTransfer postedTransfer() {
    TransaksiTransfer t = new TransaksiTransfer();
    setField(t, "id", TRANSFER_ID);
    setField(t, "createdAt", T2);
    t.setLoanContractIdSumber(CONTRACT_SUMBER);
    t.setLoanContractIdTujuan(CONTRACT_TUJUAN);
    t.setUserTransaksiId(USER_ID);
    t.setNomorRekeningSumber("123");
    t.setNomorRekeningTujuan("456");
    t.setNominal(new BigDecimal("10000.00"));
    t.setKeterangan("pindah");
    t.setTanggalTransfer(SYSTEM_DATE);
    t.setStatus(TransaksiTransfer.STATUS_POSTED);
    t.setCoaTitipanId(11L);
    t.setTxnCode(TransaksiTxnCodes.PEMINDAHBUKUAN);
    t.setKodeTransaksi("0512000012222601");
    return t;
  }

  private TransaksiKasKasanah postedKas(long id, String kode, String jenis, Instant createdAt) {
    TransaksiKasKasanah kas = new TransaksiKasKasanah();
    setField(kas, "id", id);
    setField(kas, "createdAt", createdAt);
    kas.setUserTransaksiId(USER_ID);
    kas.setJenis(jenis);
    kas.setTxnCode(
        TransaksiKasKasanah.JENIS_PENERIMAAN.equals(jenis)
            ? TransaksiTxnCodes.KAS_KASANAH_PENERIMAAN
            : TransaksiTxnCodes.KAS_KASANAH_PENGEMBALIAN);
    kas.setKodeTransaksi(kode);
    kas.setNominal(new BigDecimal("100000.00"));
    kas.setKeterangan("kas");
    kas.setTanggalTransaksi(SYSTEM_DATE);
    kas.setStatus(TransaksiKasKasanah.STATUS_POSTED);
    kas.setCoaDebitId(10L);
    kas.setCoaCreditId(11L);
    return kas;
  }

  private TransaksiLedgerLokal postedLedger(long id, String kode, Instant createdAt) {
    TransaksiLedgerLokal ledger = new TransaksiLedgerLokal();
    setField(ledger, "id", id);
    setField(ledger, "createdAt", createdAt);
    ledger.setUserTransaksiId(USER_ID);
    ledger.setTxnCode(TransaksiTxnCodes.LEDGER_LOKAL);
    ledger.setKodeTransaksi(kode);
    ledger.setNominal(new BigDecimal("100000.00"));
    ledger.setTanggalTransaksi(SYSTEM_DATE);
    ledger.setStatus(TransaksiLedgerLokal.STATUS_POSTED);
    ledger.setKomplemenJejakTersimpan(true);
    return ledger;
  }

  private static TransaksiLedgerLokalLine ledgerLine(long ledgerId, int no, String side, long coaId) {
    TransaksiLedgerLokalLine line = new TransaksiLedgerLokalLine();
    line.setLedgerId(ledgerId);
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

  private TransaksiReversal pendingReversal(long id, long otorId) {
    TransaksiReversal rev = new TransaksiReversal();
    setField(rev, "id", id);
    rev.setTxnCode(TransaksiTxnCodes.REVERSAL);
    rev.setKodeTransaksi("1499999912222601");
    rev.setSourceTxnCode(TransaksiTxnCodes.SETORAN_TUNAI);
    rev.setSourceTable(TransaksiReversal.SRC_DEPOSIT);
    rev.setSourceId(DEPOSIT_ID);
    rev.setSourceKodeTransaksi(SETORAN_KODE);
    rev.setUserPengajuId(USER_ID);
    rev.setLoanContractId(CONTRACT_SUMBER);
    rev.setNominal(new BigDecimal("100000.00"));
    rev.setAlasan("otor remote");
    rev.setStatus(TransaksiReversal.STATUS_MENUNGGU_OTOR);
    rev.setOtorisasiRequestId(otorId);
    return rev;
  }

  private static UserAccount user(long id) {
    UserAccount u = new UserAccount();
    setField(u, "id", id);
    u.setUsername("teller");
    return u;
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
