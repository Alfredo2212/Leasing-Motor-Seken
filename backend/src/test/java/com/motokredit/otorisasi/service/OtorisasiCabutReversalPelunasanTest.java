package com.motokredit.otorisasi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.parameter.domain.PelunasanDipercepatSettings;
import com.motokredit.master.parameter.repo.PelunasanDipercepatSettingsRepository;
import com.motokredit.otorisasi.domain.OtorisasiJalur;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.web.dto.OtorisasiKandidatItemResponse;
import com.motokredit.transaksi.domain.TransaksiDeposit;
import com.motokredit.transaksi.domain.TransaksiEarlyPayoff;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiDepositRepository;
import com.motokredit.transaksi.repo.TransaksiEarlyPayoffRepository;
import com.motokredit.transaksi.repo.TransaksiReversalRepository;
import com.motokredit.transaksi.service.EarlyPayoffCalculator;
import com.motokredit.transaksi.service.TransaksiPelunasanService;
import com.motokredit.transaksi.service.TransaksiReversalService;
import com.motokredit.transaksi.web.dto.CreateTransaksiPelunasanRequest;
import com.motokredit.transaksi.web.dto.CreateTransaksiReversalRequest;
import com.motokredit.transaksi.web.dto.TransaksiPelunasanMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalMutationResponse;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;

/**
 * Cabut lewat inbox memakai service reversal + pelunasan asli; repository di-mock dengan
 * penyimpanan di memori agar gate blocking membaca status bukti yang sebenarnya.
 */
class OtorisasiCabutReversalPelunasanTest {

  private static final long PENGAJU_ID = 4L;
  private static final long ASSIGNEE_ID = 99L;
  private static final long CONTRACT_ID = 21L;
  private static final long DEPOSIT_ID = 11L;
  private static final String NOREK = "00100021";
  private static final String SETORAN_KODE = "0112000012222601";
  private static final LocalDate SYSTEM_DATE = LocalDate.of(2026, 12, 22);

  private final Map<Class<?>, Object> deps = new HashMap<>();
  private final List<OtorisasiRequest> requests = new ArrayList<>();
  private final List<TransaksiReversal> reversals = new ArrayList<>();
  private final List<TransaksiEarlyPayoff> payoffs = new ArrayList<>();

  private UserAccount pengaju;
  private TransaksiDeposit deposit;
  private ContractBalance balance;
  private LoanContract loan;
  private TransaksiReversalService reversalService;
  private TransaksiPelunasanService pelunasanService;
  private OtorisasiInboxService inboxService;

  @BeforeEach
  void setUp() {
    deps.put(ObjectMapper.class, new ObjectMapper());
    pengaju = user(PENGAJU_ID);
    stubPenyimpanan();
    stubData();

    reversalService = build(TransaksiReversalService.class);
    pelunasanService = build(TransaksiPelunasanService.class);
    deps.put(TransaksiReversalService.class, reversalService);
    deps.put(TransaksiPelunasanService.class, pelunasanService);
    inboxService = build(OtorisasiInboxService.class);
  }

  @Test
  void cabutReversal_buktiDibatalkanDanPengajuanBaruDiterima() {
    Long requestId = ajukanReversal().otorisasiRequest().id();

    inboxService.cabut(requestId, pengaju);

    assertEquals(OtorisasiRequestStatus.DIBATALKAN, requests.get(0).getStatus());
    assertEquals(TransaksiReversal.STATUS_DIBATALKAN, reversals.get(0).getStatus());
    assertTanpaEfek();

    assertEquals("MENUNGGU_OTOR", ajukanReversal().status());
    assertEquals(2, reversals.size());
    assertEquals(TransaksiReversal.STATUS_DIBATALKAN, reversals.get(0).getStatus());
    assertEquals(TransaksiReversal.STATUS_MENUNGGU_OTOR, reversals.get(1).getStatus());
  }

  @Test
  void cabutPelunasan_buktiDibatalkanDanPengajuanBaruDiterima() {
    Long requestId = ajukanPelunasan().otorisasiRequest().id();

    inboxService.cabut(requestId, pengaju);

    assertEquals(OtorisasiRequestStatus.DIBATALKAN, requests.get(0).getStatus());
    assertEquals(TransaksiEarlyPayoff.STATUS_DIBATALKAN, payoffs.get(0).getStatus());
    assertTanpaEfek();

    assertEquals("MENUNGGU_OTOR", ajukanPelunasan().status());
    assertEquals(2, payoffs.size());
    assertEquals(TransaksiEarlyPayoff.STATUS_DIBATALKAN, payoffs.get(0).getStatus());
    assertEquals(TransaksiEarlyPayoff.STATUS_MENUNGGU_OTOR, payoffs.get(1).getStatus());
  }

  @Test
  void reversalMasihMenunggu_pengajuanKeduaDitolak() {
    ajukanReversal();

    ApiException ex = assertThrows(ApiException.class, this::ajukanReversal);

    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertTrue(ex.getMessage().contains("menunggu otorisasi"), ex.getMessage());
    assertEquals(1, reversals.size());
    assertEquals(TransaksiReversal.STATUS_MENUNGGU_OTOR, reversals.get(0).getStatus());
  }

  @Test
  void pelunasanMasihMenunggu_pengajuanKeduaDitolak() {
    ajukanPelunasan();

    ApiException ex = assertThrows(ApiException.class, this::ajukanPelunasan);

    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertTrue(ex.getMessage().contains("menunggu otorisasi"), ex.getMessage());
    assertEquals(1, payoffs.size());
    assertEquals(TransaksiEarlyPayoff.STATUS_MENUNGGU_OTOR, payoffs.get(0).getStatus());
  }

  @Test
  void cabut_tidakMengubahBuktiPosted() {
    Long reversalRequestId = ajukanReversal().otorisasiRequest().id();
    Long pelunasanRequestId = ajukanPelunasan().otorisasiRequest().id();
    reversals.get(0).setStatus(TransaksiReversal.STATUS_POSTED);
    payoffs.get(0).setStatus(TransaksiEarlyPayoff.STATUS_POSTED);

    inboxService.cabut(reversalRequestId, pengaju);
    inboxService.cabut(pelunasanRequestId, pengaju);

    assertEquals(TransaksiReversal.STATUS_POSTED, reversals.get(0).getStatus());
    assertEquals(TransaksiEarlyPayoff.STATUS_POSTED, payoffs.get(0).getStatus());
    assertTanpaEfek();
  }

  @Test
  void cabutRequestSudahDisetujui_ditolakDanBuktiTetap() {
    Long requestId = ajukanReversal().otorisasiRequest().id();
    requests.get(0).setStatus(OtorisasiRequestStatus.DISETUJUI);
    reversals.get(0).setStatus(TransaksiReversal.STATUS_POSTED);

    ApiException ex =
        assertThrows(ApiException.class, () -> inboxService.cabut(requestId, pengaju));

    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(TransaksiReversal.STATUS_POSTED, reversals.get(0).getStatus());
  }

  @Test
  void cabutJenisLain_tidakMenyentuhBuktiReversalDanPelunasan() {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_TRANSAKSI);
    req.setStatus(OtorisasiRequestStatus.MENUNGGU);
    req.setUserPengajuId(PENGAJU_ID);
    req.setAssigneeUserId(ASSIGNEE_ID);
    dep(OtorisasiRequestRepository.class).save(req);

    inboxService.cabut(req.getId(), pengaju);

    assertEquals(OtorisasiRequestStatus.DIBATALKAN, req.getStatus());
    verifyNoInteractions(
        dep(TransaksiReversalRepository.class), dep(TransaksiEarlyPayoffRepository.class));
  }

  private TransaksiReversalMutationResponse ajukanReversal() {
    return reversalService.create(
        pengaju,
        new CreateTransaksiReversalRequest(
            SETORAN_KODE, "salah input", ASSIGNEE_ID, OtorisasiJalur.REMOTE, null));
  }

  private TransaksiPelunasanMutationResponse ajukanPelunasan() {
    return pelunasanService.create(
        pengaju,
        new CreateTransaksiPelunasanRequest(
            NOREK,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            ASSIGNEE_ID,
            OtorisasiJalur.REMOTE,
            null));
  }

  private void assertTanpaEfek() {
    assertEquals(new BigDecimal("100000.00"), balance.getSaldoTitipan());
    assertEquals(TransaksiDeposit.STATUS_POSTED, deposit.getStatus());
    assertEquals(LoanContractStatus.ACTIVE, loan.getStatus());
    verify(dep(ContractBalanceRepository.class), never()).save(any());
    verify(dep(CabangTrxJurnalService.class), never())
        .postReversalMirror(any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    verifyNoInteractions(dep(JurnalService.class));
  }

  private void stubPenyimpanan() {
    OtorisasiRequestRepository requestRepo = dep(OtorisasiRequestRepository.class);
    when(requestRepo.save(any(OtorisasiRequest.class)))
        .thenAnswer(inv -> simpan(requests, inv.getArgument(0), 500L));
    when(requestRepo.findById(anyLong()))
        .thenAnswer(
            inv -> requests.stream().filter(r -> r.getId().equals(inv.getArgument(0))).findFirst());

    TransaksiReversalRepository reversalRepo = dep(TransaksiReversalRepository.class);
    when(reversalRepo.save(any(TransaksiReversal.class)))
        .thenAnswer(inv -> simpan(reversals, inv.getArgument(0), 50L));
    when(reversalRepo.findByOtorisasiRequestId(anyLong()))
        .thenAnswer(
            inv ->
                reversals.stream()
                    .filter(r -> inv.getArgument(0).equals(r.getOtorisasiRequestId()))
                    .findFirst());
    when(reversalRepo.existsBySourceTableAndSourceIdAndStatusIn(anyString(), anyLong(), any()))
        .thenAnswer(
            inv -> {
              Collection<String> statuses = inv.getArgument(2);
              return reversals.stream()
                  .anyMatch(
                      r ->
                          r.getSourceTable().equals(inv.getArgument(0))
                              && r.getSourceId().equals(inv.getArgument(1))
                              && statuses.contains(r.getStatus()));
            });

    TransaksiEarlyPayoffRepository payoffRepo = dep(TransaksiEarlyPayoffRepository.class);
    when(payoffRepo.save(any(TransaksiEarlyPayoff.class)))
        .thenAnswer(inv -> simpan(payoffs, inv.getArgument(0), 70L));
    when(payoffRepo.findByOtorisasiRequestId(anyLong()))
        .thenAnswer(
            inv ->
                payoffs.stream()
                    .filter(p -> inv.getArgument(0).equals(p.getOtorisasiRequestId()))
                    .findFirst());
    when(payoffRepo.existsByLoanContractIdAndStatusIn(anyLong(), any()))
        .thenAnswer(
            inv -> {
              Collection<String> statuses = inv.getArgument(1);
              return payoffs.stream()
                  .anyMatch(
                      p ->
                          p.getLoanContractId().equals(inv.getArgument(0))
                              && statuses.contains(p.getStatus()));
            });
  }

  private void stubData() {
    when(dep(SystemDateService.class).current()).thenReturn(SYSTEM_DATE);
    // Limit kosong = semua reversal wajib otor.
    when(dep(HakLimitService.class).resolveLimits(PENGAJU_ID))
        .thenReturn(
            new UserLimitsDto(null, null, null, null, null, null, null, null, null, null, null));
    OtorisasiKandidatService kandidat = dep(OtorisasiKandidatService.class);
    when(kandidat.isKandidatDenganLimit(eq(ASSIGNEE_ID), anyString(), any())).thenReturn(true);
    when(kandidat.listKandidat(HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT))
        .thenReturn(List.of(new OtorisasiKandidatItemResponse(ASSIGNEE_ID, "otor", "Otor", true)));
    when(dep(UserAccountRepository.class).findById(ASSIGNEE_ID))
        .thenReturn(Optional.of(user(ASSIGNEE_ID)));

    deposit = new TransaksiDeposit();
    setId(deposit, DEPOSIT_ID);
    deposit.setLoanContractId(CONTRACT_ID);
    deposit.setUserTransaksiId(PENGAJU_ID);
    deposit.setNomorRekeningKredit(NOREK);
    deposit.setNominal(new BigDecimal("50000.00"));
    deposit.setMetode(TransaksiDeposit.METODE_TUNAI);
    deposit.setKeterangan("setor");
    deposit.setTanggalSetor(SYSTEM_DATE);
    deposit.setStatus(TransaksiDeposit.STATUS_POSTED);
    deposit.setCoaDebitId(10L);
    deposit.setCoaCreditId(11L);
    deposit.setTxnCode(TransaksiTxnCodes.SETORAN_TUNAI);
    deposit.setKodeTransaksi(SETORAN_KODE);
    when(dep(TransaksiDepositRepository.class).findByKodeTransaksi(SETORAN_KODE))
        .thenReturn(Optional.of(deposit));

    JournalEntry entry = new JournalEntry();
    setId(entry, 101L);
    when(dep(JournalEntryRepository.class)
            .findBySourceTypeAndSourceIdOrderByIdAsc(TransaksiReversal.SRC_DEPOSIT, DEPOSIT_ID))
        .thenReturn(List.of(entry));
    when(dep(JournalLineRepository.class).findByJournalEntryIdOrderByLineNoAsc(101L))
        .thenReturn(
            List.of(line(1, 10L, JournalLine.SIDE_DEBET), line(2, 11L, JournalLine.SIDE_KREDIT)));

    balance = new ContractBalance();
    balance.setLoanContractId(CONTRACT_ID);
    balance.setSaldoTitipan(new BigDecimal("100000.00"));
    when(dep(ContractBalanceRepository.class).findById(CONTRACT_ID))
        .thenReturn(Optional.of(balance));

    loan = new LoanContract();
    setId(loan, CONTRACT_ID);
    loan.setNomorRekeningKredit(NOREK);
    loan.setStatus(LoanContractStatus.ACTIVE);
    LoanContractRepository loanRepo = dep(LoanContractRepository.class);
    when(loanRepo.findByNomorRekeningKredit(NOREK)).thenReturn(Optional.of(loan));
    when(loanRepo.findById(CONTRACT_ID)).thenReturn(Optional.of(loan));

    PelunasanDipercepatSettings settings = new PelunasanDipercepatSettings();
    settings.setModeBunga(EarlyPayoffCalculator.MODE_SAMPAI_JTO_LEWAT);
    settings.setPenaltyPctDefault(BigDecimal.ZERO);
    when(dep(PelunasanDipercepatSettingsRepository.class).findById((short) 1))
        .thenReturn(Optional.of(settings));

    InstallmentSchedule angsuran = new InstallmentSchedule();
    setId(angsuran, 301L);
    angsuran.setLoanContractId(CONTRACT_ID);
    angsuran.setNoAngsuran(1);
    angsuran.setTglJatuhTempo(SYSTEM_DATE.plusMonths(1));
    angsuran.setSisaPokok(new BigDecimal("8000.00"));
    angsuran.setSisaBunga(BigDecimal.ZERO);
    angsuran.setDenda(BigDecimal.ZERO);
    angsuran.setStatus(InstallmentStatus.DUE);
    when(dep(InstallmentScheduleRepository.class)
            .findByLoanContractIdOrderByNoAngsuranAsc(CONTRACT_ID))
        .thenReturn(List.of(angsuran));
  }

  private <T> T dep(Class<T> type) {
    return type.cast(deps.computeIfAbsent(type, Mockito::mock));
  }

  /** Bangun service lewat konstruktor tunggalnya; dependensi yang belum ada menjadi mock. */
  private <T> T build(Class<T> type) {
    Constructor<?> ctor = type.getConstructors()[0];
    Object[] args = Arrays.stream(ctor.getParameterTypes()).map(this::dep).toArray();
    try {
      return type.cast(ctor.newInstance(args));
    } catch (ReflectiveOperationException e) {
      throw new AssertionError(e);
    }
  }

  private static <T> T simpan(List<T> rows, T row, long idAwal) {
    if (!rows.contains(row)) {
      setId(row, idAwal + rows.size());
      rows.add(row);
    }
    return row;
  }

  private static JournalLine line(int lineNo, long coaId, String side) {
    JournalLine line = new JournalLine();
    line.setLineNo((short) lineNo);
    line.setCoaId(coaId);
    line.setSide(side);
    line.setNominal(new BigDecimal("50000.00"));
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
