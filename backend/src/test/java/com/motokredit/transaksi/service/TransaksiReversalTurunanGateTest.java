package com.motokredit.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.domain.AutoDebetAllocation;
import com.motokredit.eod.repo.AutoDebetAllocationRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.repo.ActivationStubJournalRepository;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.transaksi.domain.MasterTransaksiGlobal;
import com.motokredit.master.transaksi.repo.MasterTransaksiGlobalRepository;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.printvalidasi.PrintValidasiService;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.pembukuan.persediaan.repo.PersediaanConvertJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.pembukuan.rincianaba.domain.RincianAba;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaJenis;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaStatus;
import com.motokredit.pembukuan.rincianaba.service.RincianAbaService;
import com.motokredit.transaksi.domain.TransaksiDeposit;
import com.motokredit.transaksi.domain.TransaksiEarlyPayoff;
import com.motokredit.transaksi.domain.TransaksiExpense;
import com.motokredit.transaksi.domain.TransaksiIncome;
import com.motokredit.transaksi.domain.TransaksiKasKasanah;
import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import com.motokredit.transaksi.domain.TransaksiLedgerLokalLine;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.domain.TransaksiTransfer;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.domain.TransaksiWithdrawal;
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
  private static final Instant T0 = Instant.parse("2026-12-22T02:00:00Z");
  private static final Instant T1 = Instant.parse("2026-12-22T03:00:00Z");
  private static final Instant T2 = Instant.parse("2026-12-22T04:00:00Z");
  private static final long TITIPAN_COA = 11L;
  private static final long PAYOFF_ID = 61L;
  private static final long ALLOC_ID = 62L;
  private static final long CONVERT_JOURNAL_ID = 63L;
  private static final long PERSEDIAAN_ID = 64L;
  private static final long CONVERT_ULANG_JOURNAL_ID = 65L;
  private static final String TRANSFER_KODE = "0512000012222601";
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
  @Mock private TransaksiPersediaanRepository persediaanRepository;
  @Mock private RincianAbaService rincianAbaService;
  @Mock private TransaksiEarlyPayoffRepository earlyPayoffRepository;
  @Mock private AutoDebetAllocationRepository autoDebetAllocationRepository;
  @Mock private ActivationStubJournalRepository activationStubJournalRepository;
  @Mock private MasterTransaksiGlobalRepository masterTransaksiGlobalRepository;
  @Mock private PersediaanConvertJejakRepository convertJejakRepository;

  private final AtomicLong reversalIds = new AtomicLong(50);
  private UserAccount teller;
  private TransaksiReversalTurunanService turunanService;
  private TransaksiReversalService service;
  private TransaksiDeposit deposit;
  private TransaksiWithdrawal withdrawal;

  @BeforeEach
  void setUp() {
    teller = user(USER_ID);
    turunanService =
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
            cabangTrxJurnalService,
            earlyPayoffRepository,
            autoDebetAllocationRepository,
            journalEntryRepository,
            journalLineRepository,
            activationStubJournalRepository,
            masterTransaksiGlobalRepository,
            convertJejakRepository);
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
    stubTitipanCoa();
  }

  @Test
  void lookupPelunasanSetelahSetoran_tidakEligibleKarenaTitipanLebihBaru() {
    TransaksiEarlyPayoff payoff = new TransaksiEarlyPayoff();
    setField(payoff, "id", PAYOFF_ID);
    setField(payoff, "createdAt", T0);
    setField(payoff, "updatedAt", T1);
    payoff.setLoanContractId(CONTRACT_SUMBER);
    payoff.setNomorRekeningKredit("123");
    payoff.setUserPengajuId(USER_ID);
    payoff.setStatus(TransaksiEarlyPayoff.STATUS_POSTED);
    payoff.setTotal(new BigDecimal("50000.00"));
    payoff.setTanggalSistem(SYSTEM_DATE);
    when(earlyPayoffRepository.findById(PAYOFF_ID)).thenReturn(Optional.of(payoff));
    when(earlyPayoffRepository.findByNomorRekeningKreditAndStatusOrderByIdDesc(
            "123", TransaksiEarlyPayoff.STATUS_POSTED))
        .thenReturn(List.of(payoff));
    when(pelunasanKomplemenService.alasanTidakDapatDiundo(payoff)).thenReturn(null);
    JournalEntry payoffJournal = new JournalEntry();
    setField(payoffJournal, "id", 201L);
    when(pelunasanKomplemenService.loadPayoffJournals(payoff)).thenReturn(List.of(payoffJournal));
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(201L))
        .thenReturn(
            List.of(
                journalLine(1, 10L, JournalLine.SIDE_DEBET),
                journalLine(2, 11L, JournalLine.SIDE_KREDIT)));

    TransaksiDeposit later = postedSetoran();
    setField(later, "createdAt", T2);
    later.setKodeTransaksi(SETORAN_KODE);
    when(depositRepository.findByLoanContractIdOrderByCreatedAtDesc(CONTRACT_SUMBER))
        .thenReturn(List.of(later));

    TransaksiReversalLookupResponse lookup =
        service.lookupJenis(teller, TransaksiReversal.JENIS_PELUNASAN_DIPERCEPAT, "123");

    assertFalse(lookup.eligible());
    assertTrue(lookup.ineligibleReason().startsWith(TransaksiReversalTurunanService.MSG_PREFIX));
    assertTrue(lookup.ineligibleReason().contains(SETORAN_KODE));
  }

  @Test
  void lookupDroppingSetelahSetoran_tidakEligibleKarenaTitipanLebihBaru() {
    TransaksiDroppingReversalKomplemenService.DroppingSource dropping =
        new TransaksiDroppingReversalKomplemenService.DroppingSource(
            CONTRACT_SUMBER,
            "123",
            USER_ID,
            com.motokredit.loan.domain.LoanContractStatus.ACTIVE,
            SYSTEM_DATE,
            new BigDecimal("10000000.00"),
            "123",
            T0);
    when(loanContractRepository.findByNomorRekeningKredit("123"))
        .thenReturn(Optional.of(new com.motokredit.loan.domain.LoanContract()));
    when(droppingKomplemenService.resolve(any(), eq("123"))).thenReturn(dropping);
    when(droppingKomplemenService.alasanTidakDapatDiundo(CONTRACT_SUMBER)).thenReturn(null);
    JournalEntry aktivasi = new JournalEntry();
    setField(aktivasi, "id", 301L);
    setField(aktivasi, "createdAt", T0);
    aktivasi.setSourceType(JournalEventTypes.SRC_LOAN_ACTIVATION);
    when(droppingKomplemenService.loadActivationJournals(CONTRACT_SUMBER)).thenReturn(List.of(aktivasi));
    when(journalEntryRepository.findByLoanContractIdOrderByIdAsc(CONTRACT_SUMBER))
        .thenReturn(List.of(aktivasi));
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(301L))
        .thenReturn(
            List.of(
                journalLine(1, 10L, JournalLine.SIDE_DEBET),
                journalLine(2, 11L, JournalLine.SIDE_KREDIT)));

    TransaksiDeposit later = postedSetoran();
    setField(later, "createdAt", T2);
    later.setKodeTransaksi(SETORAN_KODE);
    when(depositRepository.findByLoanContractIdOrderByCreatedAtDesc(CONTRACT_SUMBER))
        .thenReturn(List.of(later));

    TransaksiReversalLookupResponse lookup =
        service.lookupJenis(teller, TransaksiReversal.JENIS_DROPPING, "123");

    assertFalse(lookup.eligible());
    assertTrue(lookup.ineligibleReason().startsWith(TransaksiReversalTurunanService.MSG_PREFIX));
    assertTrue(lookup.ineligibleReason().contains(SETORAN_KODE));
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

  @Test
  void setoranLaluPelunasanPosted_reverseSetoranDitolak() {
    stubPostedSetoran();
    stubJournal(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID, 101L);
    stubPelunasan(TransaksiEarlyPayoff.STATUS_POSTED, T0, T2);

    TransaksiReversalLookupResponse lookup = service.lookup(teller, SETORAN_KODE);
    assertFalse(lookup.eligible());
    assertTrue(lookup.ineligibleReason().contains("Pelunasan dipercepat"));
    assertTrue(
        lookup.ineligibleReason().endsWith(TransaksiReversalTurunanService.MSG_SUFFIX_TITIPAN_BERLAKU));

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(SETORAN_KODE, "koreksi", null, null, null)));
    assertEquals(lookup.ineligibleReason(), ex.getMessage());
  }

  @Test
  void setoranLaluPelunasanMenungguOtor_reverseSetoranDitolak() {
    stubPostedSetoran();
    stubJournal(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID, 101L);
    stubPelunasan(TransaksiEarlyPayoff.STATUS_MENUNGGU_OTOR, T2, T2);

    TransaksiReversalLookupResponse lookup = service.lookup(teller, SETORAN_KODE);
    assertFalse(lookup.eligible());
    assertTrue(lookup.ineligibleReason().contains("Pelunasan dipercepat"));
    assertTrue(
        lookup.ineligibleReason().endsWith(TransaksiReversalTurunanService.MSG_SUFFIX_TITIPAN_BERLAKU));
  }

  @Test
  void setoranLaluAutoDebetPotongTitipan_reverseSetoranDitolakTanpaMenyuruhReverseAutoDebet() {
    stubPostedSetoran();
    stubJournal(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID, 101L);
    stubAlokasi(AutoDebetAllocation.SUMBER_AUTO_DEBET, T2, new BigDecimal("15000.00"));

    TransaksiReversalLookupResponse lookup = service.lookup(teller, SETORAN_KODE);
    assertFalse(lookup.eligible());
    assertTrue(lookup.ineligibleReason().contains("Auto debet"));
    assertFalse(lookup.ineligibleReason().contains("Reverse dulu transaksi lanjutan"));
    assertTrue(
        lookup.ineligibleReason().endsWith(TransaksiReversalTurunanService.MSG_SUFFIX_TITIPAN_BERLAKU));
  }

  @Test
  void setoranLaluConvertTitipan_reverseSetoranDitolak() {
    stubPostedSetoran();
    stubJournal(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID, 101L);
    stubConvertJournal(T2, TITIPAN_COA);

    TransaksiReversalLookupResponse lookup = service.lookup(teller, SETORAN_KODE);
    assertFalse(lookup.eligible());
    assertTrue(lookup.ineligibleReason().contains("Convert persediaan ke agunan (#" + PERSEDIAAN_ID + ")"));
    assertTrue(
        lookup.ineligibleReason().endsWith(TransaksiReversalTurunanService.MSG_SUFFIX));
  }

  @Test
  void setoranLaluConvertTitipanDireverse_setoranBolehDireverse() {
    stubPostedSetoran();
    stubSetoranSiapReverse();
    stubConvertJournal(T2, TITIPAN_COA);
    stubConvertDireverse(CONVERT_JOURNAL_ID);

    assertTrue(service.lookup(teller, SETORAN_KODE).eligible());

    TransaksiReversalMutationResponse res =
        service.create(
            teller, new CreateTransaksiReversalRequest(SETORAN_KODE, "koreksi", null, null, null));
    assertEquals("POSTED", res.status());
  }

  @Test
  void convertUlangSetelahReverse_reverseSetoranTetapDitolak() {
    stubPostedSetoran();
    stubJournal(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID, 101L);
    stubJurnalKontrak(
        convertJournal(CONVERT_JOURNAL_ID, T2, TITIPAN_COA),
        convertJournal(CONVERT_ULANG_JOURNAL_ID, T2.plusSeconds(60), TITIPAN_COA));
    stubConvertDireverse(CONVERT_JOURNAL_ID);

    TransaksiReversalLookupResponse lookup = service.lookup(teller, SETORAN_KODE);
    assertFalse(lookup.eligible());
    assertTrue(lookup.ineligibleReason().contains("Convert persediaan ke agunan (#" + PERSEDIAAN_ID + ")"));

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.create(
                    teller,
                    new CreateTransaksiReversalRequest(SETORAN_KODE, "koreksi", null, null, null)));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    verify(cabangTrxJurnalService, never())
        .postReversalMirror(any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
  }

  @Test
  void droppingLaluConvert_hanyaConvertHidupYangMemblokir() {
    JournalEntry aktivasi = journalNonTeller(301L, T0, JournalEventTypes.LOAN_DISBURSED);
    aktivasi.setSourceType(JournalEventTypes.SRC_LOAN_ACTIVATION);
    JournalEntry pertama = convertJournal(CONVERT_JOURNAL_ID, T1, 90L);
    stubJurnalKontrak(aktivasi, pertama);

    // Tanpa jejak reversed (termasuk jurnal lama tanpa jejak): tetap memblokir.
    assertDroppingDiblokirConvert();

    stubConvertDireverse(CONVERT_JOURNAL_ID);
    assertNull(turunanService.alasanTurunan(TransaksiReversal.SRC_LOAN_ACTIVATION, CONTRACT_SUMBER));

    stubJurnalKontrak(aktivasi, pertama, convertJournal(CONVERT_ULANG_JOURNAL_ID, T2, 90L));
    assertDroppingDiblokirConvert();
  }

  private void assertDroppingDiblokirConvert() {
    String alasan =
        turunanService.alasanTurunan(TransaksiReversal.SRC_LOAN_ACTIVATION, CONTRACT_SUMBER);
    assertEquals(
        TransaksiReversalTurunanService.MSG_PREFIX
            + "Convert persediaan ke agunan (#"
            + PERSEDIAAN_ID
            + ")"
            + TransaksiReversalTurunanService.MSG_SUFFIX,
        alasan);
  }

  @Test
  void pelunasanAutoDebetConvertLebihLama_reverseSetoranTetapBoleh() {
    stubPostedSetoran();
    stubSetoranSiapReverse();
    stubPelunasan(TransaksiEarlyPayoff.STATUS_POSTED, T0, T0);
    stubAlokasi(AutoDebetAllocation.SUMBER_AUTO_DEBET, T0, new BigDecimal("15000.00"));
    stubConvertJournal(T0, TITIPAN_COA);

    TransaksiReversalLookupResponse lookup = service.lookup(teller, SETORAN_KODE);
    assertTrue(lookup.eligible());

    TransaksiReversalMutationResponse res =
        service.create(
            teller, new CreateTransaksiReversalRequest(SETORAN_KODE, "koreksi", null, null, null));
    assertEquals("POSTED", res.status());
  }

  @Test
  void pemindahbukuan_mutasiNonTellerPadaSumberAtauTujuan_memblokir() {
    TransaksiTransfer transfer = postedTransfer();
    setField(transfer, "createdAt", T1);
    when(transferRepository.findByKodeTransaksi(TRANSFER_KODE)).thenReturn(Optional.of(transfer));
    when(transferRepository.findById(TRANSFER_ID)).thenReturn(Optional.of(transfer));
    stubJournal(TransaksiReversal.SRC_TRANSFER, TRANSFER_ID, 301L);

    stubPelunasanPada(CONTRACT_SUMBER, TransaksiEarlyPayoff.STATUS_POSTED, T0, T2);
    TransaksiReversalLookupResponse sumber = service.lookup(teller, TRANSFER_KODE);
    assertFalse(sumber.eligible());
    assertTrue(sumber.ineligibleReason().contains("Pelunasan dipercepat"));

    stubPelunasanPada(CONTRACT_SUMBER, TransaksiEarlyPayoff.STATUS_POSTED, T0, T0);
    stubPelunasanPada(CONTRACT_TUJUAN, TransaksiEarlyPayoff.STATUS_POSTED, T0, T2);
    TransaksiReversalLookupResponse tujuan = service.lookup(teller, TRANSFER_KODE);
    assertFalse(tujuan.eligible());
    assertTrue(tujuan.ineligibleReason().contains("Pelunasan dipercepat"));
  }

  @Test
  void applyOtorSetuju_menolakJikaPemblokirNonTellerMunculSaatMenunggu() {
    stubPostedSetoran();
    stubJournal(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID, 101L);
    stubPelunasan(TransaksiEarlyPayoff.STATUS_POSTED, T0, T2);
    TransaksiReversal pending = pendingReversal(88L, 901L);
    when(reversalRepository.findByOtorisasiRequestId(901L)).thenReturn(Optional.of(pending));

    OtorisasiRequest req = new OtorisasiRequest();
    setField(req, "id", 901L);
    req.setJenis(HakOtorisasiCodes.OTOR_REVERSAL);

    ApiException ex = assertThrows(ApiException.class, () -> service.applyOtorSetuju(req));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertTrue(ex.getMessage().contains("Pelunasan dipercepat"));
    assertTrue(ex.getMessage().endsWith(TransaksiReversalTurunanService.MSG_SUFFIX_TITIPAN_BERLAKU));
    verify(cabangTrxJurnalService, never())
        .postReversalMirror(any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
  }

  @Test
  void droppingPair1LebihLama_tidakMemblokirReverseSetoran() {
    stubPostedSetoran();
    stubSetoranSiapReverse();
    stubPair1Journal(T0, TITIPAN_COA);

    TransaksiReversalLookupResponse lookup = service.lookup(teller, SETORAN_KODE);
    assertTrue(lookup.eligible());
  }

  @Test
  void convertNonTitipan_tidakMemblokirReverseSetoran() {
    stubPostedSetoran();
    stubSetoranSiapReverse();
    stubConvertJournal(T2, 90L);

    TransaksiReversalLookupResponse lookup = service.lookup(teller, SETORAN_KODE);
    assertTrue(lookup.eligible());
  }

  @Test
  void penarikanPendapatanBiayaTitipan_ikutGatePelunasanLebihBaru() {
    stubPelunasan(TransaksiEarlyPayoff.STATUS_POSTED, T0, T2);

    withdrawal = postedPenarikan(TransaksiWithdrawal.STATUS_POSTED);
    setField(withdrawal, "createdAt", T1);
    when(withdrawalRepository.findByKodeTransaksi(PENARIKAN_KODE)).thenReturn(Optional.of(withdrawal));
    when(withdrawalRepository.findById(WITHDRAWAL_ID)).thenReturn(Optional.of(withdrawal));
    stubJournal(TransaksiReversal.SRC_WITHDRAWAL, WITHDRAWAL_ID, 201L);
    TransaksiReversalLookupResponse tarik = service.lookup(teller, PENARIKAN_KODE);
    assertFalse(tarik.eligible());
    assertTrue(tarik.ineligibleReason().contains("Pelunasan dipercepat"));

    String incomeKode = "0812000012222601";
    TransaksiIncome income = postedIncomeTitipan(incomeKode);
    when(incomeRepository.findByKodeTransaksi(incomeKode)).thenReturn(Optional.of(income));
    when(incomeRepository.findById(income.getId())).thenReturn(Optional.of(income));
    stubJournal(TransaksiReversal.SRC_INCOME, income.getId(), 202L);
    TransaksiReversalLookupResponse pendapatan = service.lookup(teller, incomeKode);
    assertFalse(pendapatan.eligible());
    assertTrue(pendapatan.ineligibleReason().contains("Pelunasan dipercepat"));

    String expenseKode = "1112000012222601";
    TransaksiExpense expense = postedExpenseTitipan(expenseKode);
    when(expenseRepository.findByKodeTransaksi(expenseKode)).thenReturn(Optional.of(expense));
    when(expenseRepository.findById(expense.getId())).thenReturn(Optional.of(expense));
    stubJournal(TransaksiReversal.SRC_EXPENSE, expense.getId(), 203L);
    TransaksiReversalLookupResponse biaya = service.lookup(teller, expenseKode);
    assertFalse(biaya.eligible());
    assertTrue(biaya.ineligibleReason().contains("Pelunasan dipercepat"));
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
    lenient()
        .when(earlyPayoffRepository.findByLoanContractIdAndStatusIn(anyLong(), any()))
        .thenReturn(List.of());
    lenient()
        .when(autoDebetAllocationRepository.findByLoanContractIdOrderByBusinessDateAscIdAsc(anyLong()))
        .thenReturn(List.of());
    lenient().when(journalEntryRepository.findByLoanContractIdOrderByIdAsc(anyLong())).thenReturn(List.of());
    lenient()
        .when(activationStubJournalRepository.findByLoanContractIdOrderByIdAsc(anyLong()))
        .thenReturn(List.of());
  }

  private void stubTitipanCoa() {
    MasterTransaksiGlobal global = new MasterTransaksiGlobal();
    global.setTitipanNasabahCoaId(TITIPAN_COA);
    lenient()
        .when(masterTransaksiGlobalRepository.findById(MasterTransaksiGlobal.SINGLETON_ID))
        .thenReturn(Optional.of(global));
  }

  private void stubPelunasan(String status, Instant createdAt, Instant updatedAt) {
    stubPelunasanPada(CONTRACT_SUMBER, status, createdAt, updatedAt);
  }

  private void stubPelunasanPada(long contractId, String status, Instant createdAt, Instant updatedAt) {
    TransaksiEarlyPayoff payoff = new TransaksiEarlyPayoff();
    setField(payoff, "id", PAYOFF_ID);
    setField(payoff, "createdAt", createdAt);
    setField(payoff, "updatedAt", updatedAt);
    payoff.setLoanContractId(contractId);
    payoff.setNomorRekeningKredit("123");
    payoff.setStatus(status);
    payoff.setTotal(new BigDecimal("50000.00"));
    when(earlyPayoffRepository.findByLoanContractIdAndStatusIn(eq(contractId), any()))
        .thenReturn(List.of(payoff));
  }

  private void stubAlokasi(String sumber, Instant createdAt, BigDecimal totalPotong) {
    AutoDebetAllocation alloc = new AutoDebetAllocation();
    setField(alloc, "id", ALLOC_ID);
    setField(alloc, "createdAt", createdAt);
    alloc.setLoanContractId(CONTRACT_SUMBER);
    alloc.setSumber(sumber);
    alloc.setTotalPotong(totalPotong);
    alloc.setSaldoTitipanSebelum(new BigDecimal("100000.00"));
    alloc.setSaldoTitipanSesudah(new BigDecimal("85000.00"));
    when(autoDebetAllocationRepository.findByLoanContractIdOrderByBusinessDateAscIdAsc(CONTRACT_SUMBER))
        .thenReturn(List.of(alloc));
  }

  private void stubConvertJournal(Instant createdAt, long debitCoaId) {
    stubJurnalKontrak(convertJournal(CONVERT_JOURNAL_ID, createdAt, debitCoaId));
  }

  private JournalEntry convertJournal(long journalId, Instant createdAt, long debitCoaId) {
    JournalEntry entry = journalNonTeller(journalId, createdAt, JournalEventTypes.PERSEDIAAN_CONVERT);
    entry.setSourceType(JournalEventTypes.SRC_PERSEDIAAN_CONVERT);
    entry.setSourceId(PERSEDIAAN_ID);
    entry.setLoanContractId(CONTRACT_SUMBER);
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(journalId))
        .thenReturn(
            List.of(
                journalLine(1, debitCoaId, JournalLine.SIDE_DEBET),
                journalLine(2, 90L, JournalLine.SIDE_KREDIT)));
    return entry;
  }

  private void stubJurnalKontrak(JournalEntry... journals) {
    when(journalEntryRepository.findByLoanContractIdOrderByIdAsc(CONTRACT_SUMBER))
        .thenReturn(List.of(journals));
  }

  private void stubConvertDireverse(long journalId) {
    when(convertJejakRepository.existsByJournalEntryIdAndReversedTrue(journalId)).thenReturn(true);
  }

  private void stubPair1Journal(Instant createdAt, long debitCoaId) {
    JournalEntry entry = journalNonTeller(71L, createdAt, JournalEventTypes.LOAN_FEE_PAIR1);
    entry.setSourceType(JournalEventTypes.SRC_LOAN_ACTIVATION);
    entry.setSourceId(8L);
    entry.setLoanContractId(CONTRACT_SUMBER);
    when(journalEntryRepository.findByLoanContractIdOrderByIdAsc(CONTRACT_SUMBER))
        .thenReturn(List.of(entry));
    when(journalLineRepository.findByJournalEntryIdOrderByLineNoAsc(71L))
        .thenReturn(
            List.of(
                journalLine(1, debitCoaId, JournalLine.SIDE_DEBET),
                journalLine(2, 91L, JournalLine.SIDE_KREDIT)));
  }

  private static JournalEntry journalNonTeller(long id, Instant createdAt, String eventType) {
    JournalEntry entry = new JournalEntry();
    setField(entry, "id", id);
    setField(entry, "createdAt", createdAt);
    entry.setEventType(eventType);
    return entry;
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

  private TransaksiIncome postedIncomeTitipan(String kode) {
    TransaksiIncome row = new TransaksiIncome();
    setField(row, "id", 14L);
    setField(row, "createdAt", T1);
    row.setLoanContractId(CONTRACT_SUMBER);
    row.setUserTransaksiId(USER_ID);
    row.setNomorRekeningKredit("123");
    row.setNominal(new BigDecimal("10000.00"));
    row.setChannel(TransaksiIncome.CHANNEL_TITIPAN);
    row.setKeterangan("pendapatan");
    row.setTanggalTransaksi(SYSTEM_DATE);
    row.setStatus(TransaksiIncome.STATUS_POSTED);
    row.setCoaDebitId(TITIPAN_COA);
    row.setCoaCreditId(12L);
    row.setTxnCode(TransaksiTxnCodes.PENDAPATAN_TITIPAN);
    row.setKodeTransaksi(kode);
    return row;
  }

  private TransaksiExpense postedExpenseTitipan(String kode) {
    TransaksiExpense row = new TransaksiExpense();
    setField(row, "id", 15L);
    setField(row, "createdAt", T1);
    row.setLoanContractId(CONTRACT_SUMBER);
    row.setUserTransaksiId(USER_ID);
    row.setNomorRekeningKredit("123");
    row.setNominal(new BigDecimal("10000.00"));
    row.setChannel(TransaksiExpense.CHANNEL_TITIPAN);
    row.setKeterangan("biaya");
    row.setTanggalTransaksi(SYSTEM_DATE);
    row.setStatus(TransaksiExpense.STATUS_POSTED);
    row.setCoaDebitId(12L);
    row.setCoaCreditId(TITIPAN_COA);
    row.setTxnCode(TransaksiTxnCodes.BIAYA_TITIPAN);
    row.setKodeTransaksi(kode);
    return row;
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
