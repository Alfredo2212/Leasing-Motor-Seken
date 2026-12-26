package com.motokredit.printvalidasi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.transaksi.domain.TransaksiDeposit;
import com.motokredit.transaksi.domain.TransaksiExpense;
import com.motokredit.transaksi.domain.TransaksiIncome;
import com.motokredit.transaksi.domain.TransaksiTransfer;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.domain.TransaksiWithdrawal;
import com.motokredit.transaksi.repo.TransaksiDepositRepository;
import com.motokredit.transaksi.repo.TransaksiExpenseRepository;
import com.motokredit.transaksi.repo.TransaksiIncomeRepository;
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
  private static final Long LOAN_ID = 21L;
  private static final Long LOAN_TUJUAN_ID = 22L;
  private static final Long DEBITUR_ID = 31L;
  private static final Long USER_ID = 41L;
  private static final Long OTOR_ID = 51L;
  private static final String KODE = "0114302226122607";
  private static final String KODE_PENARIKAN = "0314302226122607";
  private static final String KODE_PEMINDAHBUKUAN = "0514302226122607";
  private static final String KODE_PENDAPATAN = "0614302226122607";
  private static final String KODE_BIAYA = "0914302226122607";

  @Mock private TransaksiDepositRepository depositRepository;
  @Mock private TransaksiWithdrawalRepository withdrawalRepository;
  @Mock private TransaksiTransferRepository transferRepository;
  @Mock private TransaksiIncomeRepository incomeRepository;
  @Mock private TransaksiExpenseRepository expenseRepository;
  @Mock private JournalEntryRepository journalEntryRepository;
  @Mock private UserAccountRepository userAccountRepository;
  @Mock private LoanContractRepository loanContractRepository;
  @Mock private DebiturRepository debiturRepository;
  @Mock private OtorisasiAuthorizedByResolver authorizedByResolver;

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
            journalEntryRepository,
            userAccountRepository,
            loanContractRepository,
            debiturRepository,
            authorizedByResolver);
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
    assertNull(service.resolvePosted("KAS_KASANAH", DEPOSIT_ID));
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
