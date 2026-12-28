package com.motokredit.printvalidasi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.loan.domain.ActivationStubJournal;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ActivationStubJournalRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.bdd.domain.TransaksiBdd;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddRepository;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisRepository;
import com.motokredit.pembukuan.persediaan.domain.PersediaanConvertJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanMutasiJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanPengkinianJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.PersediaanConvertJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.PersediaanMutasiJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.PersediaanPengkinianJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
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

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PrintValidasiServiceTest {

  private static final Long DEPOSIT_ID = 11L;
  private static final Long WITHDRAWAL_ID = 12L;
  private static final Long TRANSFER_ID = 13L;
  private static final Long INCOME_ID = 14L;
  private static final Long EXPENSE_ID = 15L;
  private static final Long KAS_ID = 16L;
  private static final Long LEDGER_ID = 17L;
  private static final Long REVERSAL_ID = 18L;
  private static final Long PAYOFF_ID = 19L;
  private static final Long LOAN_ID = 21L;
  private static final Long INVENTARIS_ID = 23L;
  private static final Long BDD_ID = 24L;
  private static final Long PERSEDIAAN_ID = 25L;
  private static final Long LOAN_TUJUAN_ID = 22L;
  private static final Long DEBITUR_ID = 31L;
  private static final Long USER_ID = 41L;
  private static final Long OTOR_ID = 51L;
  private static final String KODE = "0114302226122607";
  private static final String KODE_PENARIKAN = "0314302226122607";
  private static final String KODE_PEMINDAHBUKUAN = "0514302226122607";
  private static final String KODE_PENDAPATAN = "0614302226122607";
  private static final String KODE_BIAYA = "0914302226122607";
  private static final String KODE_KAS_PENERIMAAN = "1214302226122607";
  private static final String KODE_KAS_PENGEMBALIAN = "1314302226122607";
  private static final String KODE_LEDGER = "1514302226122607";
  private static final String KODE_REVERSAL = "1414302226122607";
  private static final String KODE_ASAL = "0114302226122607";

  @Mock private TransaksiDepositRepository depositRepository;
  @Mock private TransaksiWithdrawalRepository withdrawalRepository;
  @Mock private TransaksiTransferRepository transferRepository;
  @Mock private TransaksiIncomeRepository incomeRepository;
  @Mock private TransaksiExpenseRepository expenseRepository;
  @Mock private TransaksiKasKasanahRepository kasKasanahRepository;
  @Mock private TransaksiLedgerLokalRepository ledgerLokalRepository;
  @Mock private TransaksiLedgerLokalLineRepository ledgerLokalLineRepository;
  @Mock private TransaksiReversalRepository reversalRepository;
  @Mock private JournalEntryRepository journalEntryRepository;
  @Mock private UserAccountRepository userAccountRepository;
  @Mock private LoanContractRepository loanContractRepository;
  @Mock private DebiturRepository debiturRepository;
  @Mock private OtorisasiAuthorizedByResolver authorizedByResolver;
  @Mock private ActivationStubJournalRepository activationStubJournalRepository;
  @Mock private PersediaanPengkinianJejakRepository persediaanPengkinianJejakRepository;
  @Mock private PersediaanMutasiJejakRepository persediaanMutasiJejakRepository;
  @Mock private PersediaanConvertJejakRepository persediaanConvertJejakRepository;
  @Mock private TransaksiPersediaanRepository persediaanRepository;
  @Mock private TransaksiEarlyPayoffRepository earlyPayoffRepository;
  @Mock private TransaksiInventarisRepository inventarisRepository;
  @Mock private TransaksiBddRepository bddRepository;

  private PrintValidasiService service;

  @BeforeEach
  void setUp() {
    service =
        new PrintValidasiService(
            depositRepository,
            withdrawalRepository,
            transferRepository,
            incomeRepository,
            expenseRepository,
            kasKasanahRepository,
            ledgerLokalRepository,
            ledgerLokalLineRepository,
            reversalRepository,
            journalEntryRepository,
            userAccountRepository,
            loanContractRepository,
            debiturRepository,
            authorizedByResolver,
            activationStubJournalRepository,
            persediaanPengkinianJejakRepository,
            persediaanMutasiJejakRepository,
            persediaanConvertJejakRepository,
            persediaanRepository,
            earlyPayoffRepository,
            inventarisRepository,
            bddRepository);
  }

  @Test
  void setoranPostedTanpaOtorMenghasilkanHeader() {
    stubPostedDeposit(null);
    stubJournal(null);
    stubNasabah();
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolveSetoranPosted(DEPOSIT_ID);

    assertEquals(KODE, header.noTransaksi());
    assertEquals("Setoran Tunai", header.jenisLabel());
    assertEquals(LocalDate.of(2026, 12, 26), header.tanggalBisnis());
    assertEquals(new BigDecimal("150000.00"), header.nominal());
    assertEquals("KR001 Budi Santoso", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("-", header.otorUsername());
  }

  @Test
  void setoranNonTunaiDenganOtorMemakaiUsernameOtor() {
    TransaksiDeposit deposit = postedDeposit(88L);
    deposit.setMetode(TransaksiDeposit.METODE_NON_TUNAI);
    deposit.setTxnCode(TransaksiTxnCodes.SETORAN_NON_TUNAI);
    deposit.setKodeTransaksi("0214302226122607");
    when(depositRepository.findById(DEPOSIT_ID)).thenReturn(Optional.of(deposit));
    stubJournal(OTOR_ID);
    stubNasabah();
    stubUser(USER_ID, "teller1");
    stubUser(OTOR_ID, "otor1");

    PrintValidasiHeader header = service.resolvePosted(PrintValidasiJenis.SETORAN, DEPOSIT_ID);

    assertEquals("0214302226122607", header.noTransaksi());
    assertEquals("Setoran Non Tunai", header.jenisLabel());
    assertEquals("otor1", header.otorUsername());
  }

  @Test
  void tanpaJurnalTerpostingMengembalikanNull() {
    stubPostedDeposit(null);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_DEPOSIT, DEPOSIT_ID))
        .thenReturn(List.of());

    assertNull(service.resolveSetoranPosted(DEPOSIT_ID));
  }

  @Test
  void depositReversedMengembalikanNull() {
    TransaksiDeposit deposit = postedDeposit(null);
    deposit.setStatus(TransaksiDeposit.STATUS_REVERSED);
    when(depositRepository.findById(DEPOSIT_ID)).thenReturn(Optional.of(deposit));

    assertNull(service.resolveSetoranPosted(DEPOSIT_ID));
  }

  @Test
  void jenisBelumDidukungMengembalikanNull() {
    assertNull(service.resolvePosted("DROPPING", DEPOSIT_ID));
  }

  @Test
  void otorisasiPengkinianDataTidakMenghasilkanHeader() {
    assertNull(
        service.resolvePostedFromOtorisasi("PENGKINIAN_DATA", 77L, null, null, false, false));
  }

  @Test
  void otorisasiSetoranPostedMenghasilkanHeaderDariRequest() {
    Long requestId = 77L;
    TransaksiDeposit deposit = postedDeposit(requestId);
    when(depositRepository.findByOtorisasiRequestId(requestId)).thenReturn(Optional.of(deposit));
    stubPostedDeposit(requestId);
    stubJournal(OTOR_ID);
    stubNasabah();
    stubUser(USER_ID, "teller1");
    stubUser(OTOR_ID, "otor1");

    PrintValidasiHeader header =
        service.resolvePostedFromOtorisasi("OTOR_TRANSAKSI", requestId, LOAN_ID, null, false, false);

    assertEquals(KODE, header.noTransaksi());
    assertEquals("teller1", header.userUsername());
    assertEquals("otor1", header.otorUsername());
  }

  @Test
  void otorisasiPersediaanPengkinianTanpaJurnalMengembalikanNull() {
    when(persediaanPengkinianJejakRepository.findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(
            PERSEDIAAN_ID))
        .thenReturn(Optional.empty());

    assertNull(
        service.resolvePostedFromOtorisasi(
            "OTOR_PERSEDIAAN", 88L, null, PERSEDIAAN_ID, false, false));
  }

  @Test
  void penarikanTunaiPostedTanpaOtorMenghasilkanHeader() {
    stubPostedWithdrawal(null);
    stubWithdrawalJournal(null);
    stubNasabah();
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolvePenarikanPosted(WITHDRAWAL_ID);

    assertEquals(KODE_PENARIKAN, header.noTransaksi());
    assertEquals("Penarikan Tunai", header.jenisLabel());
    assertEquals(LocalDate.of(2026, 12, 26), header.tanggalBisnis());
    assertEquals(new BigDecimal("150000.00"), header.nominal());
    assertEquals("KR001 Budi Santoso", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("-", header.otorUsername());
  }

  @Test
  void penarikanNonTunaiDenganOtorMemakaiUsernameOtor() {
    TransaksiWithdrawal withdrawal = postedWithdrawal(88L);
    withdrawal.setMetode(TransaksiWithdrawal.METODE_NON_TUNAI);
    withdrawal.setTxnCode(TransaksiTxnCodes.PENARIKAN_NON_TUNAI);
    withdrawal.setKodeTransaksi("0414302226122607");
    when(withdrawalRepository.findById(WITHDRAWAL_ID)).thenReturn(Optional.of(withdrawal));
    stubWithdrawalJournal(OTOR_ID);
    stubNasabah();
    stubUser(USER_ID, "teller1");
    stubUser(OTOR_ID, "otor1");

    PrintValidasiHeader header = service.resolvePosted(PrintValidasiJenis.PENARIKAN, WITHDRAWAL_ID);

    assertEquals("0414302226122607", header.noTransaksi());
    assertEquals("Penarikan Non Tunai", header.jenisLabel());
    assertEquals("otor1", header.otorUsername());
  }

  @Test
  void penarikanTanpaJurnalMengembalikanNull() {
    stubPostedWithdrawal(null);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_WITHDRAWAL, WITHDRAWAL_ID))
        .thenReturn(List.of());

    assertNull(service.resolvePenarikanPosted(WITHDRAWAL_ID));
  }

  @Test
  void penarikanReversedMengembalikanNull() {
    TransaksiWithdrawal withdrawal = postedWithdrawal(null);
    withdrawal.setStatus(TransaksiWithdrawal.STATUS_REVERSED);
    when(withdrawalRepository.findById(WITHDRAWAL_ID)).thenReturn(Optional.of(withdrawal));

    assertNull(service.resolvePenarikanPosted(WITHDRAWAL_ID));
  }

  @Test
  void pemindahbukuanPostedBaris2BerisiDuaRekening() {
    stubPostedTransfer(null);
    stubTransferJournal(null, List.of());
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolvePemindahbukuanPosted(TRANSFER_ID);

    assertEquals(KODE_PEMINDAHBUKUAN, header.noTransaksi());
    assertEquals("Pemindahbukuan", header.jenisLabel());
    assertEquals("KR001 KR002", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("-", header.otorUsername());
  }

  @Test
  void pemindahbukuanDenganOtorMemakaiUsernameOtor() {
    stubPostedTransfer(88L);
    stubTransferJournal(OTOR_ID, List.of());
    stubUser(USER_ID, "teller1");
    stubUser(OTOR_ID, "otor1");

    PrintValidasiHeader header =
        service.resolvePosted(PrintValidasiJenis.PEMINDAHBUKUAN, TRANSFER_ID);

    assertEquals("otor1", header.otorUsername());
    assertEquals("KR001 KR002", header.baris2());
  }

  @Test
  void pemindahbukuanMultiJurnalTetapSatuHeader() {
    stubPostedTransfer(null);
    JournalEntry extra = new JournalEntry();
    setId(extra, 102L);
    stubTransferJournal(null, List.of(extra));
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolvePemindahbukuanPosted(TRANSFER_ID);

    assertEquals(KODE_PEMINDAHBUKUAN, header.noTransaksi());
    assertEquals("KR001 KR002", header.baris2());
  }

  @Test
  void pemindahbukuanTanpaJurnalMengembalikanNull() {
    stubPostedTransfer(null);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_TRANSFER, TRANSFER_ID))
        .thenReturn(List.of());

    assertNull(service.resolvePemindahbukuanPosted(TRANSFER_ID));
  }

  @Test
  void pemindahbukuanReversedMengembalikanNull() {
    TransaksiTransfer transfer = postedTransfer(null);
    transfer.setStatus(TransaksiTransfer.STATUS_REVERSED);
    when(transferRepository.findById(TRANSFER_ID)).thenReturn(Optional.of(transfer));

    assertNull(service.resolvePemindahbukuanPosted(TRANSFER_ID));
  }

  @Test
  void pendapatanTunaiPostedBaris2MemakaiKeterangan() {
    stubPostedIncome(null, TransaksiIncome.CHANNEL_TUNAI, TransaksiTxnCodes.PENDAPATAN_TUNAI, null);
    stubIncomeJournal(null);
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolvePendapatanPosted(INCOME_ID);

    assertEquals(KODE_PENDAPATAN, header.noTransaksi());
    assertEquals("Pendapatan Tunai", header.jenisLabel());
    assertEquals("Pendapatan tunai uji", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("-", header.otorUsername());
  }

  @Test
  void pendapatanNonTunaiDenganOtorMemakaiUsernameOtor() {
    TransaksiIncome income =
        postedIncome(
            88L,
            TransaksiIncome.CHANNEL_NON_TUNAI,
            TransaksiTxnCodes.PENDAPATAN_NON_TUNAI,
            null);
    income.setKodeTransaksi("0714302226122607");
    income.setKeterangan("Pendapatan non tunai uji");
    when(incomeRepository.findById(INCOME_ID)).thenReturn(Optional.of(income));
    stubIncomeJournal(OTOR_ID);
    stubUser(USER_ID, "teller1");
    stubUser(OTOR_ID, "otor1");

    PrintValidasiHeader header = service.resolvePosted(PrintValidasiJenis.PENDAPATAN, INCOME_ID);

    assertEquals("0714302226122607", header.noTransaksi());
    assertEquals("Pendapatan Non Tunai", header.jenisLabel());
    assertEquals("Pendapatan non tunai uji", header.baris2());
    assertEquals("otor1", header.otorUsername());
  }

  @Test
  void pendapatanTitipanBaris2MemakaiNorekNama() {
    TransaksiIncome income =
        postedIncome(
            null, TransaksiIncome.CHANNEL_TITIPAN, TransaksiTxnCodes.PENDAPATAN_TITIPAN, "KR001");
    income.setKodeTransaksi("0814302226122607");
    when(incomeRepository.findById(INCOME_ID)).thenReturn(Optional.of(income));
    stubIncomeJournal(null);
    stubNasabah();
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolvePendapatanPosted(INCOME_ID);

    assertEquals("0814302226122607", header.noTransaksi());
    assertEquals("Pendapatan via Titipan", header.jenisLabel());
    assertEquals("KR001 Budi Santoso", header.baris2());
  }

  @Test
  void pendapatanTanpaJurnalMengembalikanNull() {
    stubPostedIncome(null, TransaksiIncome.CHANNEL_TUNAI, TransaksiTxnCodes.PENDAPATAN_TUNAI, null);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_INCOME, INCOME_ID))
        .thenReturn(List.of());

    assertNull(service.resolvePendapatanPosted(INCOME_ID));
  }

  @Test
  void pendapatanReversedMengembalikanNull() {
    TransaksiIncome income =
        postedIncome(null, TransaksiIncome.CHANNEL_TUNAI, TransaksiTxnCodes.PENDAPATAN_TUNAI, null);
    income.setStatus(TransaksiIncome.STATUS_REVERSED);
    when(incomeRepository.findById(INCOME_ID)).thenReturn(Optional.of(income));

    assertNull(service.resolvePendapatanPosted(INCOME_ID));
  }

  @Test
  void biayaTunaiPostedBaris2MemakaiKeterangan() {
    stubPostedExpense(null, TransaksiExpense.CHANNEL_TUNAI, TransaksiTxnCodes.BIAYA_TUNAI, null);
    stubExpenseJournal(null);
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolveBiayaPosted(EXPENSE_ID);

    assertEquals(KODE_BIAYA, header.noTransaksi());
    assertEquals("Biaya Tunai", header.jenisLabel());
    assertEquals("Biaya tunai uji", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("-", header.otorUsername());
  }

  @Test
  void biayaNonTunaiDenganOtorMemakaiUsernameOtor() {
    TransaksiExpense expense =
        postedExpense(
            88L, TransaksiExpense.CHANNEL_NON_TUNAI, TransaksiTxnCodes.BIAYA_NON_TUNAI, null);
    expense.setKodeTransaksi("1014302226122607");
    expense.setKeterangan("Biaya non tunai uji");
    when(expenseRepository.findById(EXPENSE_ID)).thenReturn(Optional.of(expense));
    stubExpenseJournal(OTOR_ID);
    stubUser(USER_ID, "teller1");
    stubUser(OTOR_ID, "otor1");

    PrintValidasiHeader header = service.resolvePosted(PrintValidasiJenis.BIAYA, EXPENSE_ID);

    assertEquals("1014302226122607", header.noTransaksi());
    assertEquals("Biaya Non Tunai", header.jenisLabel());
    assertEquals("Biaya non tunai uji", header.baris2());
    assertEquals("otor1", header.otorUsername());
  }

  @Test
  void biayaTitipanBaris2MemakaiNorekNama() {
    TransaksiExpense expense =
        postedExpense(null, TransaksiExpense.CHANNEL_TITIPAN, TransaksiTxnCodes.BIAYA_TITIPAN, "KR001");
    expense.setKodeTransaksi("1114302226122607");
    when(expenseRepository.findById(EXPENSE_ID)).thenReturn(Optional.of(expense));
    stubExpenseJournal(null);
    stubNasabah();
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolveBiayaPosted(EXPENSE_ID);

    assertEquals("1114302226122607", header.noTransaksi());
    assertEquals("Biaya via Titipan", header.jenisLabel());
    assertEquals("KR001 Budi Santoso", header.baris2());
  }

  @Test
  void biayaTanpaJurnalMengembalikanNull() {
    stubPostedExpense(null, TransaksiExpense.CHANNEL_TUNAI, TransaksiTxnCodes.BIAYA_TUNAI, null);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_EXPENSE, EXPENSE_ID))
        .thenReturn(List.of());

    assertNull(service.resolveBiayaPosted(EXPENSE_ID));
  }

  @Test
  void biayaReversedMengembalikanNull() {
    TransaksiExpense expense =
        postedExpense(null, TransaksiExpense.CHANNEL_TUNAI, TransaksiTxnCodes.BIAYA_TUNAI, null);
    expense.setStatus(TransaksiExpense.STATUS_REVERSED);
    when(expenseRepository.findById(EXPENSE_ID)).thenReturn(Optional.of(expense));

    assertNull(service.resolveBiayaPosted(EXPENSE_ID));
  }

  @Test
  void kasKasanahPenerimaanPostedBaris2MemakaiKeterangan() {
    stubPostedKas(null, TransaksiKasKasanah.JENIS_PENERIMAAN, TransaksiTxnCodes.KAS_KASANAH_PENERIMAAN, KODE_KAS_PENERIMAAN);
    stubJournalFor(JournalEventTypes.SRC_TRANSAKSI_KAS_KASANAH, KAS_ID, null, List.of());
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolveKasKasanahPosted(KAS_ID);

    assertEquals(KODE_KAS_PENERIMAAN, header.noTransaksi());
    assertEquals("Penerimaan Kas Kasanah", header.jenisLabel());
    assertEquals("Kas kasanah uji", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("-", header.otorUsername());
  }

  @Test
  void kasKasanahPengembalianDenganOtorMemakaiUsernameOtor() {
    TransaksiKasKasanah row =
        postedKas(88L, TransaksiKasKasanah.JENIS_PENGEMBALIAN, TransaksiTxnCodes.KAS_KASANAH_PENGEMBALIAN, KODE_KAS_PENGEMBALIAN);
    when(kasKasanahRepository.findById(KAS_ID)).thenReturn(Optional.of(row));
    stubJournalFor(JournalEventTypes.SRC_TRANSAKSI_KAS_KASANAH, KAS_ID, OTOR_ID, List.of());
    stubUser(USER_ID, "teller1");
    stubUser(OTOR_ID, "otor1");

    PrintValidasiHeader header = service.resolvePosted(PrintValidasiJenis.KAS_KASANAH, KAS_ID);

    assertEquals(KODE_KAS_PENGEMBALIAN, header.noTransaksi());
    assertEquals("Pengembalian Kas Kasanah", header.jenisLabel());
    assertEquals("otor1", header.otorUsername());
  }

  @Test
  void kasKasanahTanpaJurnalMengembalikanNull() {
    stubPostedKas(null, TransaksiKasKasanah.JENIS_PENERIMAAN, TransaksiTxnCodes.KAS_KASANAH_PENERIMAAN, KODE_KAS_PENERIMAAN);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_KAS_KASANAH, KAS_ID))
        .thenReturn(List.of());

    assertNull(service.resolveKasKasanahPosted(KAS_ID));
  }

  @Test
  void ledgerLokalPostedNominalTotalDanKeteranganBaris() {
    stubPostedLedger(null);
    stubJournalFor(JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL, LEDGER_ID, null, List.of());
    stubLedgerLines("Kas ke bank", "Kas ke bank");
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolveLedgerLokalPosted(LEDGER_ID);

    assertEquals(KODE_LEDGER, header.noTransaksi());
    assertEquals("Ledger Lokal", header.jenisLabel());
    assertEquals(new BigDecimal("250000.00"), header.nominal());
    assertEquals("Kas ke bank", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("-", header.otorUsername());
  }

  @Test
  void ledgerLokalMultiJurnalTetapSatuHeader() {
    stubPostedLedger(null);
    JournalEntry extra = new JournalEntry();
    setId(extra, 202L);
    stubJournalFor(JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL, LEDGER_ID, null, List.of(extra));
    stubLedgerLines("Baris debet", "Baris kredit");
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolvePosted(PrintValidasiJenis.LEDGER_LOKAL, LEDGER_ID);

    assertEquals(KODE_LEDGER, header.noTransaksi());
    assertEquals("Baris debet Baris kredit", header.baris2());
  }

  @Test
  void ledgerLokalTanpaJurnalMengembalikanNull() {
    stubPostedLedger(null);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL, LEDGER_ID))
        .thenReturn(List.of());

    assertNull(service.resolveLedgerLokalPosted(LEDGER_ID));
  }

  @Test
  void reversalPostedBaris2MemakaiKodeAsal() {
    stubPostedReversal(null);
    stubJournalFor(JournalEventTypes.SRC_TRANSAKSI_REVERSAL, REVERSAL_ID, null, List.of());
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolveReversalPosted(REVERSAL_ID);

    assertEquals(KODE_REVERSAL, header.noTransaksi());
    assertEquals("Reversal", header.jenisLabel());
    assertEquals(KODE_ASAL, header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("-", header.otorUsername());
  }

  @Test
  void reversalMenungguOtorMengembalikanNull() {
    TransaksiReversal rev = postedReversal(88L);
    rev.setStatus(TransaksiReversal.STATUS_MENUNGGU_OTOR);
    when(reversalRepository.findById(REVERSAL_ID)).thenReturn(Optional.of(rev));

    assertNull(service.resolveReversalPosted(REVERSAL_ID));
  }

  @Test
  void reversalDroppingBaris2MemakaiNoTransaksiLaporanJurnal() {
    TransaksiReversal rev = postedReversal(null);
    rev.setSourceTxnCode(null);
    rev.setSourceTable(TransaksiReversal.SRC_LOAN_ACTIVATION);
    rev.setSourceId(LOAN_ID);
    rev.setSourceKodeTransaksi("KR001");
    when(reversalRepository.findById(REVERSAL_ID)).thenReturn(Optional.of(rev));
    stubJournalFor(JournalEventTypes.SRC_TRANSAKSI_REVERSAL, REVERSAL_ID, null, List.of());
    JournalEntry dropping = new JournalEntry();
    setId(dropping, 301L);
    dropping.setEventType(JournalEventTypes.LOAN_DISBURSED);
    dropping.setBusinessDate(LocalDate.of(2026, 12, 26));
    setCreatedAt(dropping, Instant.parse("2026-12-26T07:30:22Z"));
    ActivationStubJournal stub = new ActivationStubJournal();
    setId(stub, 41L);
    stub.setLoanContractId(LOAN_ID);
    when(activationStubJournalRepository.findByLoanContractIdOrderByIdAsc(LOAN_ID))
        .thenReturn(List.of(stub));
    when(journalEntryRepository.findBySourceTypeAndSourceIdInOrderByIdAsc(
            JournalEventTypes.SRC_LOAN_ACTIVATION, List.of(41L)))
        .thenReturn(List.of(dropping));
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolvePosted(PrintValidasiJenis.REVERSAL, REVERSAL_ID);

    assertEquals(KODE_REVERSAL, header.noTransaksi());
    assertEquals("DROPKREDIT3014261226", header.baris2());
  }

  @Test
  void pelunasanPostedSatuHeaderMeskiJurnalLebihDariSatu() {
    stubPostedPayoff(OTOR_ID);
    JournalEntry ppka = journal(201L, JournalEventTypes.PPKA_ADJUST, null);
    JournalEntry pokok = journal(202L, JournalEventTypes.EARLY_PAYOFF_POKOK, OTOR_ID);
    JournalEntry bunga = journal(203L, JournalEventTypes.EARLY_PAYOFF_BUNGA, OTOR_ID);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_EARLY_PAYOFF, PAYOFF_ID))
        .thenReturn(List.of(ppka, pokok, bunga));
    stubNasabah();
    stubUser(USER_ID, "teller1");
    stubUser(OTOR_ID, "otor1");

    PrintValidasiHeader header = service.resolvePosted(PrintValidasiJenis.PELUNASAN, PAYOFF_ID);

    assertEquals("PELUNASAN3014261226", header.noTransaksi());
    assertEquals("Pelunasan Dipercepat", header.jenisLabel());
    assertEquals(new BigDecimal("1750000.00"), header.nominal());
    assertEquals("KR001 Budi Santoso", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("otor1", header.otorUsername());
  }

  @Test
  void pelunasanMenungguOtorMengembalikanNull() {
    TransaksiEarlyPayoff payoff = postedPayoff(88L);
    payoff.setStatus(TransaksiEarlyPayoff.STATUS_MENUNGGU_OTOR);
    when(earlyPayoffRepository.findById(PAYOFF_ID)).thenReturn(Optional.of(payoff));

    assertNull(service.resolvePelunasanPosted(PAYOFF_ID));
  }

  @Test
  void droppingActiveSatuHeaderNominalPlafon() {
    stubNasabah();
    stubActiveDroppingLoan();
    ActivationStubJournal ppkaStub = stubAktivasi(41L, ActivationStubJournal.JENIS_PPKA_AWAL, 77L);
    ActivationStubJournal cairStub =
        stubAktivasi(42L, ActivationStubJournal.JENIS_LOAN_DISBURSED, 77L);
    when(activationStubJournalRepository.findByLoanContractIdOrderByIdAsc(LOAN_ID))
        .thenReturn(List.of(ppkaStub, cairStub));
    JournalEntry ppka = journal(301L, JournalEventTypes.PPKA_FORM, OTOR_ID);
    JournalEntry cair = journal(302L, JournalEventTypes.LOAN_DISBURSED, OTOR_ID);
    when(journalEntryRepository.findBySourceTypeAndSourceIdInOrderByIdAsc(
            eq(JournalEventTypes.SRC_LOAN_ACTIVATION), any()))
        .thenReturn(List.of(ppka, cair));
    stubUser(USER_ID, "teller1");
    stubUser(OTOR_ID, "otor1");

    PrintValidasiHeader header = service.resolvePosted(PrintValidasiJenis.DROPPING, LOAN_ID);

    assertEquals("DROPKREDIT3014261226", header.noTransaksi());
    assertEquals("Dropping", header.jenisLabel());
    assertEquals(new BigDecimal("15000000.00"), header.nominal());
    assertEquals("KR001 Budi Santoso 0001/KRD/001/2026", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("otor1", header.otorUsername());
  }

  @Test
  void inventarisAktifMemakaiNoBuktiPair1DanBaris2NomorKeterangan() {
    stubAktifInventaris(OTOR_ID);
    JournalEntry pair1 = journal(401L, JournalEventTypes.TRANSAKSI_INVENTARIS, OTOR_ID);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_INVENTARIS, INVENTARIS_ID))
        .thenReturn(List.of(pair1));
    stubUser(USER_ID, "teller1");
    stubUser(OTOR_ID, "otor1");

    PrintValidasiHeader header = service.resolvePosted(PrintValidasiJenis.INVENTARIS, INVENTARIS_ID);

    assertEquals("TRANSAKSIINVENTARIS3014261226", header.noTransaksi());
    assertEquals("Inventaris", header.jenisLabel());
    assertEquals(new BigDecimal("2500000.00"), header.nominal());
    assertEquals("INV00001 Laptop kantor", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("otor1", header.otorUsername());
  }

  @Test
  void inventarisMenungguAtauSelesaiTidakMenghasilkanHeaderCreate() {
    TransaksiInventaris row = aktifInventaris(null);
    row.setStatus(TransaksiAmorStatuses.SELESAI);
    when(inventarisRepository.findById(INVENTARIS_ID)).thenReturn(Optional.of(row));

    assertNull(service.resolveInventarisPosted(INVENTARIS_ID));
  }

  @Test
  void penyelesaianInventarisSatuHeaderMeskiAdaPair2CatchUp() {
    TransaksiInventaris row = aktifInventaris(null);
    row.setStatus(TransaksiAmorStatuses.SELESAI);
    row.setKeteranganPenyelesaian("Dijual ke pihak ketiga");
    row.setTanggalPenyelesaian(LocalDate.of(2026, 12, 26));
    row.setSettleSpecialJournalEntryId(502L);
    row.setUserPenyelesaianId(USER_ID);
    when(inventarisRepository.findById(INVENTARIS_ID)).thenReturn(Optional.of(row));
    JournalEntry special = journal(502L, JournalEventTypes.INVENTARIS_SETTLE, null);
    when(journalEntryRepository.findById(502L)).thenReturn(Optional.of(special));
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header =
        service.resolvePosted(PrintValidasiJenis.INVENTARIS_PENYELESAIAN, INVENTARIS_ID);

    assertEquals("INVENTARISSETTLE3014261226", header.noTransaksi());
    assertEquals("Penyelesaian Inventaris", header.jenisLabel());
    assertEquals(new BigDecimal("2500000.00"), header.nominal());
    assertEquals("INV00001 Dijual ke pihak ketiga", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("-", header.otorUsername());
  }

  @Test
  void bddAktifMemakaiNoBuktiPair1DanKeterangan() {
    stubAktifBdd(null);
    JournalEntry pair1 = journal(601L, JournalEventTypes.TRANSAKSI_BDD, null);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_BDD, BDD_ID))
        .thenReturn(List.of(pair1));
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header = service.resolvePosted(PrintValidasiJenis.BDD, BDD_ID);

    assertEquals("TRANSAKSIBDD3014261226", header.noTransaksi());
    assertEquals("BDD", header.jenisLabel());
    assertEquals(new BigDecimal("900000.00"), header.nominal());
    assertEquals("Asuransi 12 bulan", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("-", header.otorUsername());
  }

  @Test
  void bddBelumAktifMengembalikanNull() {
    TransaksiBdd row = aktifBdd(null);
    row.setStatus(TransaksiAmorStatuses.MENUNGGU_OTOR);
    when(bddRepository.findById(BDD_ID)).thenReturn(Optional.of(row));

    assertNull(service.resolveBddPosted(BDD_ID));
  }

  @Test
  void persediaanCreateAktifMemakaiNoBuktiJurnalDanNopol() {
    TransaksiPersediaan row = aktifPersediaanKendaraan();
    when(persediaanRepository.findById(PERSEDIAAN_ID)).thenReturn(Optional.of(row));
    JournalEntry entry = journal(701L, JournalEventTypes.TRANSAKSI_PERSEDIAAN, null);
    when(journalEntryRepository.findById(701L)).thenReturn(Optional.of(entry));
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header =
        service.resolvePosted(PrintValidasiJenis.PERSEDIAAN, PERSEDIAAN_ID);

    assertEquals("TRANSAKSIPERSEDIAAN3014261226", header.noTransaksi());
    assertEquals("Persediaan", header.jenisLabel());
    assertEquals(new BigDecimal("15000000.00"), header.nominal());
    assertEquals("B 1234 XY unit bekas", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("-", header.otorUsername());
  }

  @Test
  void persediaanCreateReversedTidakMenghasilkanHeader() {
    TransaksiPersediaan row = aktifPersediaanKendaraan();
    row.setStatus(PersediaanStatus.REVERSED);
    when(persediaanRepository.findById(PERSEDIAAN_ID)).thenReturn(Optional.of(row));

    assertNull(service.resolvePersediaanCreatePosted(PERSEDIAAN_ID));
  }

  @Test
  void pengkinianHargaMejaMemakaiDeltaDanUsernameOtor() {
    TransaksiPersediaan row = aktifPersediaanKendaraan();
    when(persediaanRepository.findById(PERSEDIAAN_ID)).thenReturn(Optional.of(row));
    PersediaanPengkinianJejak jejak = new PersediaanPengkinianJejak();
    jejak.setPersediaanId(PERSEDIAAN_ID);
    jejak.setHargaLama(new BigDecimal("15000000.00"));
    jejak.setHargaBaru(new BigDecimal("16000000.00"));
    jejak.setJournalEntryId(702L);
    jejak.setUserId(USER_ID);
    when(persediaanPengkinianJejakRepository.findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(
            PERSEDIAAN_ID))
        .thenReturn(Optional.of(jejak));
    JournalEntry entry = journal(702L, JournalEventTypes.PERSEDIAAN_ADJUST, OTOR_ID);
    when(journalEntryRepository.findById(702L)).thenReturn(Optional.of(entry));
    stubUser(USER_ID, "teller1");
    stubUser(OTOR_ID, "otor1");

    PrintValidasiHeader header =
        service.resolvePosted(PrintValidasiJenis.PERSEDIAAN_PENGKINIAN, PERSEDIAAN_ID);

    assertEquals("PERSEDIAANADJUST3014261226", header.noTransaksi());
    assertEquals("Pengkinian Persediaan", header.jenisLabel());
    assertEquals(new BigDecimal("1000000.00"), header.nominal());
    assertEquals("otor1", header.otorUsername());
  }

  @Test
  void pengkinianTanpaJurnalTidakMenghasilkanHeader() {
    TransaksiPersediaan row = aktifPersediaanKendaraan();
    when(persediaanRepository.findById(PERSEDIAAN_ID)).thenReturn(Optional.of(row));
    PersediaanPengkinianJejak jejak = new PersediaanPengkinianJejak();
    jejak.setPersediaanId(PERSEDIAAN_ID);
    jejak.setHargaLama(new BigDecimal("15000000.00"));
    jejak.setHargaBaru(new BigDecimal("15000000.00"));
    jejak.setJournalEntryId(null);
    jejak.setUserId(USER_ID);
    when(persediaanPengkinianJejakRepository.findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(
            PERSEDIAAN_ID))
        .thenReturn(Optional.of(jejak));

    assertNull(service.resolvePersediaanPengkinianPosted(PERSEDIAAN_ID));
    assertFalse(service.pengkinianHasPostedJournal(PERSEDIAAN_ID));
  }

  @Test
  void convertPersediaanMemakaiHargaBuku() {
    TransaksiPersediaan row = aktifPersediaanKendaraan();
    row.setStatus(PersediaanStatus.DIPINDAHKAN_AGUNAN);
    when(persediaanRepository.findById(PERSEDIAAN_ID)).thenReturn(Optional.of(row));
    PersediaanConvertJejak jejak = new PersediaanConvertJejak();
    jejak.setPersediaanId(PERSEDIAAN_ID);
    jejak.setHarga(new BigDecimal("15000000.00"));
    jejak.setJournalEntryId(703L);
    jejak.setUserId(USER_ID);
    when(persediaanConvertJejakRepository.findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(
            PERSEDIAAN_ID))
        .thenReturn(Optional.of(jejak));
    JournalEntry entry = journal(703L, JournalEventTypes.PERSEDIAAN_CONVERT, OTOR_ID);
    when(journalEntryRepository.findById(703L)).thenReturn(Optional.of(entry));
    stubUser(USER_ID, "teller1");
    stubUser(OTOR_ID, "otor1");

    PrintValidasiHeader header =
        service.resolvePosted(PrintValidasiJenis.PERSEDIAAN_CONVERT, PERSEDIAAN_ID);

    assertEquals("PERSEDIAANCONVERT3014261226", header.noTransaksi());
    assertEquals("Convert Persediaan", header.jenisLabel());
    assertEquals(new BigDecimal("15000000.00"), header.nominal());
    assertEquals("B 1234 XY unit bekas", header.baris2());
    assertEquals("otor1", header.otorUsername());
  }

  @Test
  void mutasiLainnyaMemakaiNamaDanHargaMutasi() {
    TransaksiPersediaan row = aktifPersediaanLainnya();
    when(persediaanRepository.findById(PERSEDIAAN_ID)).thenReturn(Optional.of(row));
    PersediaanMutasiJejak jejak = new PersediaanMutasiJejak();
    jejak.setPersediaanId(PERSEDIAAN_ID);
    jejak.setArah("TAMBAH");
    jejak.setHargaTotal(new BigDecimal("500000.00"));
    jejak.setJournalEntryId(704L);
    jejak.setUserId(USER_ID);
    when(persediaanMutasiJejakRepository.findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(
            PERSEDIAAN_ID))
        .thenReturn(Optional.of(jejak));
    JournalEntry entry = journal(704L, JournalEventTypes.PERSEDIAAN_MUTASI, null);
    when(journalEntryRepository.findById(704L)).thenReturn(Optional.of(entry));
    stubUser(USER_ID, "teller1");

    PrintValidasiHeader header =
        service.resolvePosted(PrintValidasiJenis.PERSEDIAAN_MUTASI, PERSEDIAAN_ID);

    assertEquals("PERSEDIAANMUTASI3014261226", header.noTransaksi());
    assertEquals("Tambah Persediaan", header.jenisLabel());
    assertEquals(new BigDecimal("500000.00"), header.nominal());
    assertEquals("Oli mesin stok cabang", header.baris2());
    assertEquals("teller1", header.userUsername());
    assertEquals("-", header.otorUsername());
  }

  @Test
  void convertMasihAktifTidakMenghasilkanHeader() {
    TransaksiPersediaan row = aktifPersediaanKendaraan();
    when(persediaanRepository.findById(PERSEDIAAN_ID)).thenReturn(Optional.of(row));

    assertNull(service.resolvePersediaanConvertPosted(PERSEDIAAN_ID));
  }

  @Test
  void droppingBelumAktifMengembalikanNull() {
    LoanContract loan = new LoanContract();
    setId(loan, LOAN_ID);
    loan.setStatus(LoanContractStatus.MENUNGGU_OTORISASI_DROPPING);
    when(loanContractRepository.findById(LOAN_ID)).thenReturn(Optional.of(loan));

    assertNull(service.resolveDroppingPosted(LOAN_ID));
  }

  private void stubAktifInventaris(Long otorisasiRequestId) {
    when(inventarisRepository.findById(INVENTARIS_ID))
        .thenReturn(Optional.of(aktifInventaris(otorisasiRequestId)));
  }

  private TransaksiInventaris aktifInventaris(Long otorisasiRequestId) {
    TransaksiInventaris row = new TransaksiInventaris();
    setId(row, INVENTARIS_ID);
    row.setNomorInventaris("INV00001");
    row.setJenis("BERWUJUD");
    row.setUserTransaksiId(USER_ID);
    row.setKeterangan("Laptop kantor");
    row.setNominal(new BigDecimal("2500000.00"));
    row.setTanggalSet(LocalDate.of(2026, 12, 26));
    row.setStatus(TransaksiAmorStatuses.AKTIF);
    row.setOtorisasiRequestId(otorisasiRequestId);
    return row;
  }

  private TransaksiPersediaan aktifPersediaanKendaraan() {
    TransaksiPersediaan row = new TransaksiPersediaan();
    setId(row, PERSEDIAAN_ID);
    row.setJenis("KENDARAAN");
    row.setStatus(PersediaanStatus.AKTIF);
    row.setUserTransaksiId(USER_ID);
    row.setHarga(new BigDecimal("15000000.00"));
    row.setNomorPolisi("B 1234 XY");
    row.setKeterangan("unit bekas");
    row.setTanggalSet(LocalDate.of(2026, 12, 26));
    row.setJournalEntryId(701L);
    return row;
  }

  private TransaksiPersediaan aktifPersediaanLainnya() {
    TransaksiPersediaan row = new TransaksiPersediaan();
    setId(row, PERSEDIAAN_ID);
    row.setJenis("LAINNYA");
    row.setStatus(PersediaanStatus.AKTIF);
    row.setUserTransaksiId(USER_ID);
    row.setHarga(new BigDecimal("2500000.00"));
    row.setNama("Oli mesin");
    row.setKeterangan("stok cabang");
    row.setTanggalSet(LocalDate.of(2026, 12, 26));
    return row;
  }

  private void stubAktifBdd(Long otorisasiRequestId) {
    when(bddRepository.findById(BDD_ID)).thenReturn(Optional.of(aktifBdd(otorisasiRequestId)));
  }

  private TransaksiBdd aktifBdd(Long otorisasiRequestId) {
    TransaksiBdd row = new TransaksiBdd();
    setId(row, BDD_ID);
    row.setUserTransaksiId(USER_ID);
    row.setKeterangan("Asuransi 12 bulan");
    row.setNominal(new BigDecimal("900000.00"));
    row.setTanggalSet(LocalDate.of(2026, 12, 26));
    row.setStatus(TransaksiAmorStatuses.AKTIF);
    row.setOtorisasiRequestId(otorisasiRequestId);
    return row;
  }

  private void stubPostedPayoff(Long otorisasiRequestId) {
    when(earlyPayoffRepository.findById(PAYOFF_ID))
        .thenReturn(Optional.of(postedPayoff(otorisasiRequestId)));
  }

  private TransaksiEarlyPayoff postedPayoff(Long otorisasiRequestId) {
    TransaksiEarlyPayoff p = new TransaksiEarlyPayoff();
    setId(p, PAYOFF_ID);
    p.setLoanContractId(LOAN_ID);
    p.setNomorRekeningKredit("KR001");
    p.setUserPengajuId(USER_ID);
    p.setTotal(new BigDecimal("1750000.00"));
    p.setTanggalSistem(LocalDate.of(2026, 12, 26));
    p.setStatus(TransaksiEarlyPayoff.STATUS_POSTED);
    p.setOtorisasiRequestId(otorisasiRequestId);
    return p;
  }

  private void stubActiveDroppingLoan() {
    LoanContract loan = new LoanContract();
    setId(loan, LOAN_ID);
    loan.setDebtorId(DEBITUR_ID);
    loan.setStatus(LoanContractStatus.ACTIVE);
    loan.setPlafon(new BigDecimal("15000000.00"));
    loan.setNomorRekeningKredit("KR001");
    loan.setNomorKontrak("0001/KRD/001/2026");
    loan.setCreatedByUserId(USER_ID);
    when(loanContractRepository.findById(LOAN_ID)).thenReturn(Optional.of(loan));
  }

  private ActivationStubJournal stubAktivasi(long id, String jenis, Long otorisasiRequestId) {
    ActivationStubJournal stub = new ActivationStubJournal();
    setId(stub, id);
    stub.setLoanContractId(LOAN_ID);
    stub.setJenis(jenis);
    stub.setOtorisasiRequestId(otorisasiRequestId);
    return stub;
  }

  private JournalEntry journal(long id, String eventType, Long authorizedByUserId) {
    JournalEntry entry = new JournalEntry();
    setId(entry, id);
    entry.setEventType(eventType);
    entry.setBusinessDate(LocalDate.of(2026, 12, 26));
    entry.setCreatedByUserId(USER_ID);
    entry.setAuthorizedByUserId(authorizedByUserId);
    setCreatedAt(entry, Instant.parse("2026-12-26T07:30:22Z"));
    return entry;
  }

  private void stubPostedDeposit(Long otorisasiRequestId) {
    when(depositRepository.findById(DEPOSIT_ID)).thenReturn(Optional.of(postedDeposit(otorisasiRequestId)));
  }

  private TransaksiDeposit postedDeposit(Long otorisasiRequestId) {
    TransaksiDeposit d = new TransaksiDeposit();
    setId(d, DEPOSIT_ID);
    d.setLoanContractId(LOAN_ID);
    d.setUserTransaksiId(USER_ID);
    d.setNomorRekeningKredit("KR001");
    d.setNominal(new BigDecimal("150000.00"));
    d.setMetode(TransaksiDeposit.METODE_TUNAI);
    d.setKeterangan("Setor");
    d.setTanggalSetor(LocalDate.of(2026, 12, 26));
    d.setStatus(TransaksiDeposit.STATUS_POSTED);
    d.setOtorisasiRequestId(otorisasiRequestId);
    d.setTxnCode(TransaksiTxnCodes.SETORAN_TUNAI);
    d.setKodeTransaksi(KODE);
    return d;
  }

  private void stubJournal(Long authorizedByUserId) {
    stubJournalFor(JournalEventTypes.SRC_TRANSAKSI_DEPOSIT, DEPOSIT_ID, authorizedByUserId, List.of());
  }

  private void stubPostedWithdrawal(Long otorisasiRequestId) {
    when(withdrawalRepository.findById(WITHDRAWAL_ID))
        .thenReturn(Optional.of(postedWithdrawal(otorisasiRequestId)));
  }

  private TransaksiWithdrawal postedWithdrawal(Long otorisasiRequestId) {
    TransaksiWithdrawal w = new TransaksiWithdrawal();
    setId(w, WITHDRAWAL_ID);
    w.setLoanContractId(LOAN_ID);
    w.setUserTransaksiId(USER_ID);
    w.setNomorRekeningKredit("KR001");
    w.setNominal(new BigDecimal("150000.00"));
    w.setMetode(TransaksiWithdrawal.METODE_TUNAI);
    w.setKeterangan("Tarik");
    w.setTanggalTarik(LocalDate.of(2026, 12, 26));
    w.setStatus(TransaksiWithdrawal.STATUS_POSTED);
    w.setOtorisasiRequestId(otorisasiRequestId);
    w.setTxnCode(TransaksiTxnCodes.PENARIKAN_TUNAI);
    w.setKodeTransaksi(KODE_PENARIKAN);
    return w;
  }

  private void stubWithdrawalJournal(Long authorizedByUserId) {
    stubJournalFor(
        JournalEventTypes.SRC_TRANSAKSI_WITHDRAWAL, WITHDRAWAL_ID, authorizedByUserId, List.of());
  }

  private void stubPostedTransfer(Long otorisasiRequestId) {
    when(transferRepository.findById(TRANSFER_ID))
        .thenReturn(Optional.of(postedTransfer(otorisasiRequestId)));
  }

  private TransaksiTransfer postedTransfer(Long otorisasiRequestId) {
    TransaksiTransfer t = new TransaksiTransfer();
    setId(t, TRANSFER_ID);
    t.setLoanContractIdSumber(LOAN_ID);
    t.setLoanContractIdTujuan(LOAN_TUJUAN_ID);
    t.setUserTransaksiId(USER_ID);
    t.setNomorRekeningSumber("KR001");
    t.setNomorRekeningTujuan("KR002");
    t.setNominal(new BigDecimal("150000.00"));
    t.setKeterangan("Pindah");
    t.setTanggalTransfer(LocalDate.of(2026, 12, 26));
    t.setStatus(TransaksiTransfer.STATUS_POSTED);
    t.setOtorisasiRequestId(otorisasiRequestId);
    t.setTxnCode(TransaksiTxnCodes.PEMINDAHBUKUAN);
    t.setKodeTransaksi(KODE_PEMINDAHBUKUAN);
    return t;
  }

  private void stubTransferJournal(Long authorizedByUserId, List<JournalEntry> extra) {
    stubJournalFor(
        JournalEventTypes.SRC_TRANSAKSI_TRANSFER, TRANSFER_ID, authorizedByUserId, extra);
  }

  private void stubPostedIncome(Long otorisasiRequestId, String channel, String txnCode, String norek) {
    when(incomeRepository.findById(INCOME_ID))
        .thenReturn(Optional.of(postedIncome(otorisasiRequestId, channel, txnCode, norek)));
  }

  private TransaksiIncome postedIncome(
      Long otorisasiRequestId, String channel, String txnCode, String norek) {
    TransaksiIncome i = new TransaksiIncome();
    setId(i, INCOME_ID);
    i.setLoanContractId(norek == null ? null : LOAN_ID);
    i.setUserTransaksiId(USER_ID);
    i.setNomorRekeningKredit(norek);
    i.setNominal(new BigDecimal("150000.00"));
    i.setChannel(channel);
    i.setKeterangan(
        TransaksiIncome.CHANNEL_NON_TUNAI.equals(channel)
            ? "Pendapatan non tunai uji"
            : TransaksiIncome.CHANNEL_TITIPAN.equals(channel)
                ? "Pendapatan titipan uji"
                : "Pendapatan tunai uji");
    i.setTanggalTransaksi(LocalDate.of(2026, 12, 26));
    i.setStatus(TransaksiIncome.STATUS_POSTED);
    i.setOtorisasiRequestId(otorisasiRequestId);
    i.setTxnCode(txnCode);
    i.setKodeTransaksi(KODE_PENDAPATAN);
    return i;
  }

  private void stubIncomeJournal(Long authorizedByUserId) {
    stubJournalFor(JournalEventTypes.SRC_TRANSAKSI_INCOME, INCOME_ID, authorizedByUserId, List.of());
  }

  private void stubPostedExpense(
      Long otorisasiRequestId, String channel, String txnCode, String norek) {
    when(expenseRepository.findById(EXPENSE_ID))
        .thenReturn(Optional.of(postedExpense(otorisasiRequestId, channel, txnCode, norek)));
  }

  private TransaksiExpense postedExpense(
      Long otorisasiRequestId, String channel, String txnCode, String norek) {
    TransaksiExpense e = new TransaksiExpense();
    setId(e, EXPENSE_ID);
    e.setLoanContractId(norek == null ? null : LOAN_ID);
    e.setUserTransaksiId(USER_ID);
    e.setNomorRekeningKredit(norek);
    e.setNominal(new BigDecimal("150000.00"));
    e.setChannel(channel);
    e.setKeterangan(
        TransaksiExpense.CHANNEL_NON_TUNAI.equals(channel)
            ? "Biaya non tunai uji"
            : TransaksiExpense.CHANNEL_TITIPAN.equals(channel) ? "Biaya titipan uji" : "Biaya tunai uji");
    e.setTanggalTransaksi(LocalDate.of(2026, 12, 26));
    e.setStatus(TransaksiExpense.STATUS_POSTED);
    e.setOtorisasiRequestId(otorisasiRequestId);
    e.setTxnCode(txnCode);
    e.setKodeTransaksi(KODE_BIAYA);
    return e;
  }

  private void stubExpenseJournal(Long authorizedByUserId) {
    stubJournalFor(
        JournalEventTypes.SRC_TRANSAKSI_EXPENSE, EXPENSE_ID, authorizedByUserId, List.of());
  }

  private void stubPostedKas(Long otorisasiRequestId, String jenis, String txnCode, String kode) {
    when(kasKasanahRepository.findById(KAS_ID))
        .thenReturn(Optional.of(postedKas(otorisasiRequestId, jenis, txnCode, kode)));
  }

  private TransaksiKasKasanah postedKas(
      Long otorisasiRequestId, String jenis, String txnCode, String kode) {
    TransaksiKasKasanah k = new TransaksiKasKasanah();
    setId(k, KAS_ID);
    k.setUserTransaksiId(USER_ID);
    k.setJenis(jenis);
    k.setTxnCode(txnCode);
    k.setKodeTransaksi(kode);
    k.setNominal(new BigDecimal("150000.00"));
    k.setKeterangan("Kas kasanah uji");
    k.setTanggalTransaksi(LocalDate.of(2026, 12, 26));
    k.setStatus(TransaksiKasKasanah.STATUS_POSTED);
    k.setOtorisasiRequestId(otorisasiRequestId);
    return k;
  }

  private void stubPostedLedger(Long otorisasiRequestId) {
    when(ledgerLokalRepository.findById(LEDGER_ID))
        .thenReturn(Optional.of(postedLedger(otorisasiRequestId)));
  }

  private TransaksiLedgerLokal postedLedger(Long otorisasiRequestId) {
    TransaksiLedgerLokal l = new TransaksiLedgerLokal();
    setId(l, LEDGER_ID);
    l.setUserTransaksiId(USER_ID);
    l.setTxnCode(TransaksiTxnCodes.LEDGER_LOKAL);
    l.setKodeTransaksi(KODE_LEDGER);
    l.setNominal(new BigDecimal("250000.00"));
    l.setTanggalTransaksi(LocalDate.of(2026, 12, 26));
    l.setStatus(TransaksiLedgerLokal.STATUS_POSTED);
    l.setOtorisasiRequestId(otorisasiRequestId);
    return l;
  }

  private void stubLedgerLines(String ketDebet, String ketKredit) {
    TransaksiLedgerLokalLine d = new TransaksiLedgerLokalLine();
    d.setLineNo(1);
    d.setSide(TransaksiLedgerLokalLine.SIDE_DEBET);
    d.setKeterangan(ketDebet);
    TransaksiLedgerLokalLine c = new TransaksiLedgerLokalLine();
    c.setLineNo(2);
    c.setSide(TransaksiLedgerLokalLine.SIDE_KREDIT);
    c.setKeterangan(ketKredit);
    when(ledgerLokalLineRepository.findByLedgerIdOrderByLineNoAsc(LEDGER_ID))
        .thenReturn(List.of(d, c));
  }

  private void stubPostedReversal(Long otorisasiRequestId) {
    when(reversalRepository.findById(REVERSAL_ID))
        .thenReturn(Optional.of(postedReversal(otorisasiRequestId)));
  }

  private TransaksiReversal postedReversal(Long otorisasiRequestId) {
    TransaksiReversal r = new TransaksiReversal();
    setId(r, REVERSAL_ID);
    r.setTxnCode(TransaksiTxnCodes.REVERSAL);
    r.setKodeTransaksi(KODE_REVERSAL);
    r.setSourceTxnCode(TransaksiTxnCodes.SETORAN_TUNAI);
    r.setSourceTable(TransaksiReversal.SRC_DEPOSIT);
    r.setSourceId(DEPOSIT_ID);
    r.setSourceKodeTransaksi(KODE_ASAL);
    r.setUserPengajuId(USER_ID);
    r.setNominal(new BigDecimal("150000.00"));
    r.setAlasan("Salah input");
    r.setStatus(TransaksiReversal.STATUS_POSTED);
    r.setOtorisasiRequestId(otorisasiRequestId);
    return r;
  }

  private void stubJournalFor(
      String sourceType, Long sourceId, Long authorizedByUserId, List<JournalEntry> extra) {
    JournalEntry entry = new JournalEntry();
    setId(entry, 101L);
    entry.setBusinessDate(LocalDate.of(2026, 12, 26));
    entry.setCreatedByUserId(USER_ID);
    entry.setAuthorizedByUserId(authorizedByUserId);
    setCreatedAt(entry, Instant.parse("2026-12-26T07:30:22Z"));
    List<JournalEntry> journals = new ArrayList<>();
    journals.add(entry);
    journals.addAll(extra);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(sourceType, sourceId))
        .thenReturn(journals);
  }

  private void stubNasabah() {
    LoanContract loan = new LoanContract();
    setId(loan, LOAN_ID);
    loan.setDebtorId(DEBITUR_ID);
    when(loanContractRepository.findById(LOAN_ID)).thenReturn(Optional.of(loan));
    Debitur debitur = new Debitur();
    setId(debitur, DEBITUR_ID);
    debitur.setNamaLengkap("Budi Santoso");
    when(debiturRepository.findById(DEBITUR_ID)).thenReturn(Optional.of(debitur));
  }

  private void stubUser(Long id, String username) {
    UserAccount user = new UserAccount();
    setId(user, id);
    user.setUsername(username);
    when(userAccountRepository.findById(id)).thenReturn(Optional.of(user));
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

  private static void setCreatedAt(JournalEntry entry, Instant createdAt) {
    try {
      Field field = JournalEntry.class.getDeclaredField("createdAt");
      field.setAccessible(true);
      field.set(entry, createdAt);
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }
}
