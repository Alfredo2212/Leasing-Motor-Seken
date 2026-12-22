package com.motokredit.laporan.kaskasanah.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.eod.domain.KasKasanahDenominasiEodSnapshot;
import com.motokredit.eod.repo.KasKasanahDenominasiEodSnapshotRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.kaskasanah.repo.LaporanKasKasanahRepository;
import com.motokredit.laporan.kaskasanah.web.dto.LaporanKasKasanahListResponse;
import com.motokredit.laporan.kaskasanah.web.dto.LaporanKasKasanahPosisiHarianResponse;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.transaksi.domain.KasKasanahDenominasi;
import com.motokredit.transaksi.repo.KasKasanahDenominasiRepository;
import com.motokredit.transaksi.repo.TransaksiKasKasanahDenominasiRepository;
import com.motokredit.transaksi.service.KasKasanahDenominasiStokService;
import com.motokredit.transaksi.web.dto.KasKasanahDenominasiQtyResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LaporanKasKasanahServicePosisiTest {

  private static final LocalDate SYSTEM = LocalDate.of(2026, 3, 10);

  @Mock private LaporanKasKasanahRepository laporanRepository;
  @Mock private TransaksiKasKasanahDenominasiRepository transaksiDenominasiRepository;
  @Mock private KasKasanahDenominasiRepository denominasiRepository;
  @Mock private KasKasanahDenominasiEodSnapshotRepository snapshotRepository;
  @Mock private KasKasanahDenominasiStokService stokService;
  @Mock private SystemDateService systemDateService;
  @Mock private OtorisasiAuthorizedByResolver authorizedByResolver;
  @Mock private UserAccountRepository userAccountRepository;

  private LaporanKasKasanahService service;

  @BeforeEach
  void setUp() {
    service =
        new LaporanKasKasanahService(
            laporanRepository,
            transaksiDenominasiRepository,
            denominasiRepository,
            snapshotRepository,
            stokService,
            systemDateService,
            authorizedByResolver,
            userAccountRepository);
    when(systemDateService.current()).thenReturn(SYSTEM);
    when(laporanRepository.findList(any(), any(), anyList(), anyList())).thenReturn(List.of());
  }

  @Test
  void rangeTigaHari_liveSnapshotMissing() {
    KasKasanahDenominasi p100 = pecahan(1L, 100_000);
    when(denominasiRepository.findAllByOrderByNilaiDesc()).thenReturn(List.of(p100));
    when(stokService.bacaQtyCabang("001"))
        .thenReturn(List.of(new KasKasanahDenominasiQtyResponse(1L, 100_000, 2)));

    LocalDate closed = SYSTEM.minusDays(1);
    when(snapshotRepository.existsByBusinessDate(closed)).thenReturn(true);
    KasKasanahDenominasiEodSnapshot snap = new KasKasanahDenominasiEodSnapshot();
    snap.setBusinessDate(closed);
    snap.setKodeCabang("001");
    snap.setPecahan(100_000);
    snap.setQty(5);
    when(snapshotRepository.findByBusinessDateAndKodeCabangInOrderByPecahanDesc(
            eq(closed), anyList()))
        .thenReturn(List.of(snap));

    LocalDate future = SYSTEM.plusDays(1);

    LaporanKasKasanahListResponse res =
        service.list(closed, future, "001", List.of("001"));

    assertEquals(3, res.posisiHarian().size());

    LaporanKasKasanahPosisiHarianResponse snapPos = res.posisiHarian().get(0);
    assertEquals(LaporanKasKasanahService.SUMBER_SNAPSHOT, snapPos.sumber());
    assertEquals(null, snapPos.warning());
    assertEquals(0, BigDecimal.valueOf(500_000).compareTo(snapPos.totalRupiah()));
    assertEquals(5, snapPos.pecahan().get(0).qty());

    LaporanKasKasanahPosisiHarianResponse live = res.posisiHarian().get(1);
    assertEquals(LaporanKasKasanahService.SUMBER_LIVE, live.sumber());
    assertEquals(0, BigDecimal.valueOf(200_000).compareTo(live.totalRupiah()));
    assertEquals(2, live.pecahan().get(0).qty());

    LaporanKasKasanahPosisiHarianResponse missing = res.posisiHarian().get(2);
    assertEquals(LaporanKasKasanahService.SUMBER_MISSING, missing.sumber());
    assertEquals(LaporanKasKasanahService.MSG_SNAPSHOT_TIDAK_ADA, missing.warning());
    assertTrue(missing.pecahan().isEmpty());
  }

  @Test
  void filter000_sumsLiveQtyAcrossScope() {
    when(denominasiRepository.findAllByOrderByNilaiDesc())
        .thenReturn(List.of(pecahan(1L, 50_000)));
    when(stokService.bacaQtyCabang("001"))
        .thenReturn(List.of(new KasKasanahDenominasiQtyResponse(1L, 50_000, 1)));
    when(stokService.bacaQtyCabang("002"))
        .thenReturn(List.of(new KasKasanahDenominasiQtyResponse(1L, 50_000, 3)));

    LaporanKasKasanahListResponse res =
        service.list(SYSTEM, SYSTEM, "000", List.of("001", "002"));

    assertEquals(1, res.posisiHarian().size());
    LaporanKasKasanahPosisiHarianResponse live = res.posisiHarian().get(0);
    assertEquals(LaporanKasKasanahService.SUMBER_LIVE, live.sumber());
    assertEquals(4, live.pecahan().get(0).qty());
    assertEquals(0, BigDecimal.valueOf(200_000).compareTo(live.totalRupiah()));
  }

  private static KasKasanahDenominasi pecahan(long ignoredId, int nilai) {
    KasKasanahDenominasi row = new KasKasanahDenominasi();
    row.setNilai(nilai);
    return row;
  }
}
