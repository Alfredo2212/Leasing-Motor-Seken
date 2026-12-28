package com.motokredit.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.transaksi.service.MasterKasKasanahDenominasiService;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.printvalidasi.PrintValidasiService;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.transaksi.domain.KasKasanahDenominasi;
import com.motokredit.transaksi.domain.TransaksiKasKasanah;
import com.motokredit.transaksi.domain.TransaksiKasKasanahDenominasi;
import com.motokredit.transaksi.repo.KasKasanahDenominasiRepository;
import com.motokredit.transaksi.repo.TransaksiKasKasanahDenominasiRepository;
import com.motokredit.transaksi.repo.TransaksiKasKasanahRepository;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class TransaksiKasKasanahReversalDenominasiTest {

  @Mock private TransaksiKasKasanahRepository repository;
  @Mock private TransaksiKasKasanahDenominasiRepository transaksiDenominasiRepository;
  @Mock private KasKasanahDenominasiRepository denominasiRepository;
  @Mock private KasKasanahDenominasiStokService stokService;
  @Mock private MasterKasKasanahDenominasiService masterDenominasiService;
  @Mock private MasterTransaksiService masterTransaksiService;
  @Mock private HakLimitService hakLimitService;
  @Mock private OtorisasiKandidatService kandidatService;
  @Mock private OtorisasiRequestRepository requestRepository;
  @Mock private OtorisasiSnapshotRepository snapshotRepository;
  @Mock private UserAccountRepository userAccountRepository;
  @Mock private PasswordAuthGuard passwordAuthGuard;
  @Mock private SystemDateService systemDateService;
  @Mock private JurnalService jurnalService;
  @Mock private JurnalPreviewHelper jurnalPreviewHelper;
  @Mock private OtorisasiAuthorizedByResolver authorizedByResolver;
  @Mock private CabangTrxJurnalService cabangTrxJurnalService;
  @Mock private PrintValidasiService printValidasiService;

  private TransaksiKasKasanahService service;

  @BeforeEach
  void setUp() {
    service =
        new TransaksiKasKasanahService(
            repository,
            transaksiDenominasiRepository,
            denominasiRepository,
            stokService,
            masterDenominasiService,
            masterTransaksiService,
            hakLimitService,
            kandidatService,
            requestRepository,
            snapshotRepository,
            userAccountRepository,
            passwordAuthGuard,
            new ObjectMapper(),
            systemDateService,
            jurnalService,
            jurnalPreviewHelper,
            authorizedByResolver,
            cabangTrxJurnalService,
            printValidasiService);
  }

  @Test
  void reversePenerimaan_mengembalikanQtyKeVault() {
    TransaksiKasKasanah trx = posted(10L, 7L, TransaksiKasKasanah.JENIS_PENERIMAAN);
    stubTellerHome(7L, "001");
    when(transaksiDenominasiRepository.findByTransaksiIdOrderByPecahanDesc(10L))
        .thenReturn(List.of(line(10L, 100_000, 1)));
    when(denominasiRepository.findByNilai(100_000)).thenReturn(Optional.of(pecahan(5L, 100_000)));

    service.applyReversalDenominasi(trx);

    verify(stokService).tambahQty("001", 5L, 1);
    verify(stokService, never()).kurangiQty(eq("001"), anyLong(), org.mockito.ArgumentMatchers.anyInt());
  }

  @Test
  void reversePengembalian_stokKurang_gagal() {
    TransaksiKasKasanah trx = posted(11L, 7L, TransaksiKasKasanah.JENIS_PENGEMBALIAN);
    stubTellerHome(7L, "001");
    when(transaksiDenominasiRepository.findByTransaksiIdOrderByPecahanDesc(11L))
        .thenReturn(List.of(line(11L, 50_000, 2)));
    when(denominasiRepository.findByNilai(50_000)).thenReturn(Optional.of(pecahan(6L, 50_000)));
    doThrow(new ApiException(HttpStatus.BAD_REQUEST, KasKasanahDenominasiStokService.MSG_DENOMINASI_TIDAK_VALID))
        .when(stokService)
        .kurangiQty("001", 6L, 2);

    ApiException ex =
        assertThrows(ApiException.class, () -> service.applyReversalDenominasi(trx));

    assertEquals(KasKasanahDenominasiStokService.MSG_DENOMINASI_TIDAK_VALID, ex.getMessage());
    verify(stokService).kurangiQty("001", 6L, 2);
    verify(stokService, never()).tambahQty(eq("001"), anyLong(), org.mockito.ArgumentMatchers.anyInt());
  }

  @Test
  void reverseTanpaBarisPecahan_ditolak() {
    TransaksiKasKasanah trx = posted(12L, 7L, TransaksiKasKasanah.JENIS_PENERIMAAN);
    when(transaksiDenominasiRepository.findByTransaksiIdOrderByPecahanDesc(12L))
        .thenReturn(List.of());

    ApiException ex =
        assertThrows(ApiException.class, () -> service.applyReversalDenominasi(trx));

    assertEquals(TransaksiKasKasanahService.MSG_REVERSAL_TANPA_DENOMINASI, ex.getMessage());
    verify(stokService, never()).tambahQty(eq("001"), anyLong(), org.mockito.ArgumentMatchers.anyInt());
    verify(stokService, never()).kurangiQty(eq("001"), anyLong(), org.mockito.ArgumentMatchers.anyInt());
  }

  @Test
  void dryRunPengembalian_stokKurang_mengembalikanAlasan() {
    TransaksiKasKasanah trx = posted(14L, 7L, TransaksiKasKasanah.JENIS_PENGEMBALIAN);
    stubTellerHome(7L, "001");
    when(transaksiDenominasiRepository.findByTransaksiIdOrderByPecahanDesc(14L))
        .thenReturn(List.of(line(14L, 50_000, 2)));
    when(denominasiRepository.findByNilai(50_000)).thenReturn(Optional.of(pecahan(6L, 50_000)));
    when(stokService.bacaQtyCabang("001", 6L)).thenReturn(1);

    String alasan = service.alasanReversalDenominasiTidakAman(trx);

    assertEquals(KasKasanahDenominasiStokService.MSG_DENOMINASI_TIDAK_VALID, alasan);
    verify(stokService, never()).kurangiQty(eq("001"), anyLong(), org.mockito.ArgumentMatchers.anyInt());
    verify(stokService, never()).tambahQty(eq("001"), anyLong(), org.mockito.ArgumentMatchers.anyInt());
  }

  @Test
  void reversePecahanMasterHilang_ditolak() {
    TransaksiKasKasanah trx = posted(13L, 7L, TransaksiKasKasanah.JENIS_PENERIMAAN);
    stubTellerHome(7L, "001");
    when(transaksiDenominasiRepository.findByTransaksiIdOrderByPecahanDesc(13L))
        .thenReturn(List.of(line(13L, 100_000, 1)));
    when(denominasiRepository.findByNilai(100_000)).thenReturn(Optional.empty());

    ApiException ex =
        assertThrows(ApiException.class, () -> service.applyReversalDenominasi(trx));

    assertEquals(TransaksiKasKasanahService.MSG_REVERSAL_PECAHAN_HILANG, ex.getMessage());
    verify(stokService, never()).tambahQty(eq("001"), anyLong(), org.mockito.ArgumentMatchers.anyInt());
  }

  private void stubTellerHome(long userId, String home) {
    UserAccount teller = new UserAccount();
    teller.setHomeBranch(home);
    when(userAccountRepository.findById(userId)).thenReturn(Optional.of(teller));
    when(cabangTrxJurnalService.resolveHomePoster(teller)).thenReturn(home);
  }

  private static TransaksiKasKasanah posted(long id, long userId, String jenis) {
    TransaksiKasKasanah row = new TransaksiKasKasanah();
    setId(row, id);
    row.setUserTransaksiId(userId);
    row.setJenis(jenis);
    row.setNominal(BigDecimal.ZERO);
    row.setStatus(TransaksiKasKasanah.STATUS_POSTED);
    return row;
  }

  private static TransaksiKasKasanahDenominasi line(long trxId, int pecahan, int qty) {
    TransaksiKasKasanahDenominasi row = new TransaksiKasKasanahDenominasi();
    row.setTransaksiId(trxId);
    row.setPecahan(pecahan);
    row.setQty(qty);
    return row;
  }

  private static KasKasanahDenominasi pecahan(long id, int nilai) {
    KasKasanahDenominasi row = new KasKasanahDenominasi();
    setId(row, id);
    row.setNilai(nilai);
    return row;
  }

  private static void setId(Object entity, long id) {
    try {
      Field f = entity.getClass().getDeclaredField("id");
      f.setAccessible(true);
      f.set(entity, id);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }
}
