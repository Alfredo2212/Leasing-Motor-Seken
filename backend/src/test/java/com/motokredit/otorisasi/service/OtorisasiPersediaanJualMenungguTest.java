package com.motokredit.otorisasi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.agunan.repo.AgunanFotoRepository;
import com.motokredit.agunan.repo.AgunanRepository;
import com.motokredit.agunan.service.AgunanFileStorageService;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.pembukuan.amor.service.AmorFlatTransaksiSupport;
import com.motokredit.pembukuan.persediaan.domain.PersediaanJenis;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanFotoRepository;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.pembukuan.persediaan.service.PersediaanFileStorageService;
import com.motokredit.pembukuan.persediaan.service.PersediaanJejakService;
import com.motokredit.pembukuan.persediaan.service.PersediaanMutasiPoster;
import com.motokredit.pembukuan.persediaan.web.dto.ConvertPersediaanRequest;
import com.motokredit.pembukuan.persediaan.web.dto.UpdatePersediaanRequest;
import com.motokredit.transaksi.service.PersediaanJualMenungguQuery;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class OtorisasiPersediaanJualMenungguTest {

  private static final long UNIT_ID = 7L;
  private static final String MSG_JUAL = "Unit sedang menunggu jual di Ledger Lokal.";

  @Mock private OtorisasiRequestRepository requestRepository;
  @Mock private OtorisasiSnapshotRepository snapshotRepository;
  @Mock private TransaksiPersediaanRepository persediaanRepository;
  @Mock private TransaksiPersediaanFotoRepository fotoRepository;
  @Mock private UserAccountRepository userAccountRepository;
  @Mock private PasswordAuthGuard passwordAuthGuard;
  @Mock private OtorisasiKandidatService kandidatService;
  @Mock private JurnalService jurnalService;
  @Mock private SystemDateService systemDateService;
  @Mock private MasterTransaksiService masterTransaksiService;
  @Mock private PersediaanFileStorageService fileStorage;
  @Mock private OtorisasiEmailService otorisasiEmailService;
  @Mock private AmorFlatTransaksiSupport amorSupport;
  @Mock private LoanContractRepository loanContractRepository;
  @Mock private ContractBalanceRepository balanceRepository;
  @Mock private CabangTrxJurnalService cabangTrxJurnalService;
  @Mock private AgunanRepository agunanRepository;
  @Mock private AgunanFotoRepository agunanFotoRepository;
  @Mock private AgunanFileStorageService agunanFileStorage;
  @Mock private PersediaanMutasiPoster persediaanMutasiPoster;
  @Mock private PersediaanJualMenungguQuery jualMenungguQuery;
  @Mock private PersediaanJejakService persediaanJejakService;

  private OtorisasiPersediaanService service;

  @BeforeEach
  void setUp() {
    service =
        new OtorisasiPersediaanService(
            requestRepository,
            snapshotRepository,
            persediaanRepository,
            fotoRepository,
            userAccountRepository,
            passwordAuthGuard,
            kandidatService,
            new ObjectMapper(),
            jurnalService,
            systemDateService,
            masterTransaksiService,
            fileStorage,
            otorisasiEmailService,
            amorSupport,
            loanContractRepository,
            balanceRepository,
            cabangTrxJurnalService,
            agunanRepository,
            agunanFotoRepository,
            agunanFileStorage,
            persediaanMutasiPoster,
            jualMenungguQuery,
            persediaanJejakService);
  }

  @Test
  void pengkinianDitolakSaatUnitMenungguJual() {
    when(jualMenungguQuery.isJualMenunggu(UNIT_ID, null)).thenReturn(true);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.ajukan(unit(PersediaanStatus.AKTIF), pengkinianKosong(), null, null));

    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(MSG_JUAL, ex.getMessage());
    verify(jualMenungguQuery).isJualMenunggu(eq(UNIT_ID), isNull());
    verify(requestRepository, never()).save(any());
    verify(requestRepository, never()).saveAndFlush(any());
    verifyNoInteractions(jurnalService, agunanRepository, cabangTrxJurnalService);
  }

  @Test
  void jadikanAgunanDitolakSaatUnitMenungguJual() {
    when(jualMenungguQuery.isJualMenunggu(UNIT_ID, null)).thenReturn(true);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.ajukanConvert(kendaraan(PersediaanStatus.AKTIF), convertKosong(), null));

    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(MSG_JUAL, ex.getMessage());
    verify(jualMenungguQuery).isJualMenunggu(eq(UNIT_ID), isNull());
    verify(loanContractRepository, never()).findById(any());
    verify(requestRepository, never()).saveAndFlush(any());
    verifyNoInteractions(
        jurnalService, agunanRepository, agunanFotoRepository, cabangTrxJurnalService);
  }

  @Test
  void pengkinianLanjutSetelahPermintaanJualTidakMenunggu() {
    when(jualMenungguQuery.isJualMenunggu(UNIT_ID, null)).thenReturn(false);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.ajukan(unit(PersediaanStatus.AKTIF), pengkinianKosong(), null, null));

    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals("Tidak ada perubahan untuk dikinikan.", ex.getMessage());
    verify(jualMenungguQuery).isJualMenunggu(eq(UNIT_ID), isNull());
    verifyNoInteractions(jurnalService, agunanRepository);
  }

  @Test
  void jadikanAgunanLanjutSetelahPermintaanJualTidakMenunggu() {
    when(jualMenungguQuery.isJualMenunggu(UNIT_ID, null)).thenReturn(false);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.ajukanConvert(kendaraan(PersediaanStatus.AKTIF), convertKosong(), null));

    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals("Kontrak kredit wajib dipilih.", ex.getMessage());
    verify(jualMenungguQuery).isJualMenunggu(eq(UNIT_ID), isNull());
    verify(loanContractRepository, never()).findById(any());
    verifyNoInteractions(jurnalService, agunanRepository, cabangTrxJurnalService);
  }

  @Test
  void pengkinianUnitTerjualTetapDitolakKarenaBukanAktif() {
    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.ajukan(unit(PersediaanStatus.TERJUAL), pengkinianKosong(), null, null));

    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals("Hanya Persediaan AKTIF yang dapat dikinikan.", ex.getMessage());
    verifyNoInteractions(jualMenungguQuery, jurnalService, agunanRepository);
  }

  @Test
  void jadikanAgunanUnitTerjualTetapDitolakKarenaBukanAktif() {
    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.ajukanConvert(
                    kendaraan(PersediaanStatus.TERJUAL), convertKosong(), null));

    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals("Hanya Persediaan AKTIF yang dapat dikonversi.", ex.getMessage());
    verifyNoInteractions(jualMenungguQuery, jurnalService, agunanRepository, cabangTrxJurnalService);
  }

  @Test
  void jadikanAgunanUnitDipindahkanAgunanTetapDitolakKarenaBukanAktif() {
    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.ajukanConvert(
                    kendaraan(PersediaanStatus.DIPINDAHKAN_AGUNAN), convertKosong(), null));

    assertEquals("Hanya Persediaan AKTIF yang dapat dikonversi.", ex.getMessage());
    verifyNoInteractions(jualMenungguQuery, agunanRepository, cabangTrxJurnalService);
  }

  @Test
  void kunciOtorPersediaanTetapDidahulukan() {
    when(requestRepository.existsByPersediaanIdAndJenisAndStatus(
            UNIT_ID, HakOtorisasiCodes.OTOR_PERSEDIAAN, OtorisasiRequestStatus.MENUNGGU))
        .thenReturn(true);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.ajukan(unit(PersediaanStatus.AKTIF), pengkinianKosong(), null, null));

    assertEquals(
        "Sudah ada pengkinian / convert Persediaan yang menunggu otorisasi.", ex.getMessage());
    verifyNoInteractions(jualMenungguQuery);
  }

  @Test
  void jualStokLainnyaTidakMemakaiKunciJualKendaraan() {
    TransaksiPersediaan live = unit(PersediaanStatus.AKTIF);
    live.setJenis(PersediaanJenis.LAINNYA.name());
    live.setCoaDebetId(11L);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.ajukanMutasi(
                    live, "JUAL", 1, new BigDecimal("1000"), 11L, null, null, "REMOTE", null));

    assertEquals("COA lawan tidak boleh sama dengan COA Persediaan.", ex.getMessage());
    verifyNoInteractions(jualMenungguQuery);
  }

  private static TransaksiPersediaan unit(String status) {
    TransaksiPersediaan row = new TransaksiPersediaan();
    setId(row, UNIT_ID);
    row.setStatus(status);
    row.setHarga(new BigDecimal("25000000"));
    return row;
  }

  private static TransaksiPersediaan kendaraan(String status) {
    TransaksiPersediaan row = unit(status);
    row.setJenis(PersediaanJenis.KENDARAAN.name());
    return row;
  }

  private static UpdatePersediaanRequest pengkinianKosong() {
    return new UpdatePersediaanRequest(
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
        null, null, null, null, null, null, null, null);
  }

  private static ConvertPersediaanRequest convertKosong() {
    return new ConvertPersediaanRequest(null, null, null, null, null);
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
