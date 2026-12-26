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
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiDepositRepository;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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
  private static final Long LOAN_ID = 21L;
  private static final Long DEBITUR_ID = 31L;
  private static final Long USER_ID = 41L;
  private static final Long OTOR_ID = 51L;
  private static final String KODE = "0114302226122607";

  @Mock private TransaksiDepositRepository depositRepository;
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
    assertNull(service.resolvePosted("PENARIKAN", DEPOSIT_ID));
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
    JournalEntry entry = new JournalEntry();
    setId(entry, 101L);
    entry.setBusinessDate(LocalDate.of(2026, 12, 26));
    entry.setCreatedByUserId(USER_ID);
    entry.setAuthorizedByUserId(authorizedByUserId);
    setCreatedAt(entry, Instant.parse("2026-12-26T07:30:22Z"));
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_DEPOSIT, DEPOSIT_ID))
        .thenReturn(List.of(entry));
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
