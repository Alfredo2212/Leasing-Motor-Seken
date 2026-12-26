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
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.pembukuan.service.MasterPembukuanService;
import com.motokredit.master.pembukuan.web.dto.MasterPembukuanPersediaanResponse;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.otorisasi.service.OtorisasiPersediaanService;
import com.motokredit.printvalidasi.PrintValidasiService;
import com.motokredit.pembukuan.persediaan.domain.PersediaanJenis;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.pembukuan.rincianaba.service.RincianAbaService;
import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalLineRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiLedgerLokalRequest;
import com.motokredit.transaksi.web.dto.LedgerLokalLineRequest;
import com.motokredit.transaksi.web.dto.LedgerLokalPersediaanHintResponse;
import com.motokredit.transaksi.web.dto.TransaksiLedgerLokalMutationResponse;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
class TransaksiLedgerLokalPersediaanJualTest {

  private static final long TELLER_ID = 4L;
  private static final long ASSIGNEE_ID = 8L;
  private static final long PARENT_ID = 100L;
  private static final long COA_STOK = 10L;
  private static final long COA_STOK_LAIN = 11L;
  private static final long COA_KAS = 20L;
  private static final long COA_PENDAPATAN = 30L;
  private static final long COA_BEBAN = 40L;
  private static final long UNIT_ID = 7L;

  @Mock private TransaksiLedgerLokalRepository repository;
  @Mock private TransaksiLedgerLokalLineRepository lineRepository;
  @Mock private CoaService coaService;
  @Mock private HakLimitService hakLimitService;
  @Mock private OtorisasiKandidatService kandidatService;
  @Mock private OtorisasiRequestRepository requestRepository;
  @Mock private OtorisasiSnapshotRepository snapshotRepository;
  @Mock private UserAccountRepository userAccountRepository;
  @Mock private PasswordAuthGuard passwordAuthGuard;
  @Mock private SystemDateService systemDateService;
  @Mock private JurnalService jurnalService;
  @Mock private CabangTrxJurnalService cabangTrxJurnalService;
  @Mock private JurnalPreviewHelper jurnalPreviewHelper;
  @Mock private RincianAbaService rincianAbaService;
  @Mock private MasterTransaksiService masterTransaksiService;
  @Mock private OtorisasiAuthorizedByResolver authorizedByResolver;
  @Mock private OtorisasiPersediaanService otorisasiPersediaanService;
  @Mock private PersediaanJualMenungguQuery persediaanJualMenungguQuery;
  @Mock private TransaksiPersediaanRepository persediaanRepository;
  @Mock private MasterPembukuanService masterPembukuanService;
  @Mock private PrintValidasiService printValidasiService;

  private final ObjectMapper objectMapper = new ObjectMapper();
  private final Map<Long, TransaksiPersediaan> units = new HashMap<>();
  private final AtomicLong ledgerIds = new AtomicLong(100);

  private UserAccount teller;
  private TransaksiLedgerLokalService service;

  @BeforeEach
  void setUp() throws Exception {
    teller = user(TELLER_ID, "teller");
    UserAccount assignee = user(ASSIGNEE_ID, "otor");
    service =
        new TransaksiLedgerLokalService(
            repository,
            lineRepository,
            coaService,
            hakLimitService,
            kandidatService,
            requestRepository,
            snapshotRepository,
            userAccountRepository,
            passwordAuthGuard,
            objectMapper,
            systemDateService,
            jurnalService,
            cabangTrxJurnalService,
            jurnalPreviewHelper,
            rincianAbaService,
            masterTransaksiService,
            authorizedByResolver,
            otorisasiPersediaanService,
            persediaanJualMenungguQuery,
            persediaanRepository,
            masterPembukuanService,
            printValidasiService);

    lenient().when(systemDateService.current()).thenReturn(LocalDate.of(2026, 12, 13));
    lenient().when(userAccountRepository.findById(TELLER_ID)).thenReturn(Optional.of(teller));
    lenient().when(userAccountRepository.findById(ASSIGNEE_ID)).thenReturn(Optional.of(assignee));
    lenient().when(cabangTrxJurnalService.resolveHomePoster(any())).thenReturn("001");
    lenient()
        .when(coaService.requireLeafForTransaksi(anyLong(), anyString()))
        .thenAnswer(
            inv -> {
              ChartOfAccount coa = new ChartOfAccount();
              setId(coa, inv.getArgument(0));
              return coa;
            });
    lenient().when(hakLimitService.resolveLimits(anyLong())).thenReturn(limits(new BigDecimal("999999999")));
    lenient().when(rincianAbaService.resolveDemandJenis(any())).thenReturn(null);
    lenient().when(rincianAbaService.isLeafUnderDeposito(any())).thenReturn(false);
    lenient().when(masterPembukuanService.getPersediaan()).thenReturn(pembukuan(PARENT_ID));
    lenient()
        .when(coaService.collectSelfAndDescendantIds(PARENT_ID))
        .thenReturn(Set.of(PARENT_ID, COA_STOK, COA_STOK_LAIN));
    lenient().when(otorisasiPersediaanService.isMenunggu(any())).thenReturn(false);
    lenient()
        .when(persediaanJualMenungguQuery.isJualMenunggu(any(), nullable(Long.class)))
        .thenReturn(false);
    lenient()
        .when(persediaanRepository.findById(anyLong()))
        .thenAnswer(inv -> Optional.ofNullable(units.get(inv.getArgument(0))));
    lenient()
        .when(repository.save(any()))
        .thenAnswer(
            inv -> {
              TransaksiLedgerLokal row = inv.getArgument(0);
              if (row.getId() == null) {
                setId(row, ledgerIds.getAndIncrement());
              }
              return row;
            });
    lenient().when(lineRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    lenient().when(repository.existsByKodeTransaksi(anyString())).thenReturn(false);
    lenient()
        .when(jurnalPreviewHelper.fromMulti(any(), any(), any()))
        .thenReturn(List.of());
    lenient()
        .when(cabangTrxJurnalService.augmentWithNetRakPerCabang(any()))
        .thenAnswer(inv -> inv.getArgument(0));
  }

  @Test
  void jualPasHargaMenulisTerjualDanMenimpaCabang() throws Exception {
    TransaksiPersediaan unit = kendaraan(UNIT_ID, PersediaanStatus.AKTIF, COA_STOK, "1000000.00", "002");
    units.put(UNIT_ID, unit);
    doThrow(new ApiException(HttpStatus.BAD_REQUEST, "Cabang tidak siap."))
        .when(cabangTrxJurnalService)
        .assertCabangSiapUntukTag("999");

    TransaksiLedgerLokalMutationResponse res =
        service.create(
            teller,
            jurnal(
                baris("D", COA_KAS, "1000000.00", "001", null),
                baris("C", COA_STOK, "1000000.00", "999", UNIT_ID)));

    assertEquals("POSTED", res.status());
    assertEquals(PersediaanStatus.TERJUAL, unit.getStatus());
    assertEquals(COA_STOK, unit.getCoaDebetId());
    ArgumentCaptor<com.motokredit.transaksi.domain.TransaksiLedgerLokalLine> lineCaptor =
        ArgumentCaptor.forClass(com.motokredit.transaksi.domain.TransaksiLedgerLokalLine.class);
    verify(lineRepository, org.mockito.Mockito.atLeastOnce()).save(lineCaptor.capture());
    assertTrue(
        lineCaptor.getAllValues().stream()
            .anyMatch(l -> l.getPersediaanId() != null && l.getPersediaanId() == UNIT_ID));
    List<JurnalService.MultiLineSpec> posted = postedLines();
    assertEquals(2, posted.size());
    assertEquals("001", posted.get(0).kodeCabang());
    assertEquals("002", posted.get(1).kodeCabang());
    assertEquals(new BigDecimal("1000000.00"), posted.get(1).nominal());
    verify(persediaanJualMenungguQuery).isJualMenunggu(UNIT_ID, null);
    verify(requestRepository, never()).save(any());
  }

  @Test
  void jualDiBawahDanDiAtasHargaTidakMenyisipkanLabaRugi() throws Exception {
    TransaksiPersediaan rugi = kendaraan(UNIT_ID, PersediaanStatus.AKTIF, COA_STOK, "1000000.00", "002");
    units.put(UNIT_ID, rugi);
    service.create(
        teller,
        jurnal(
            baris("D", COA_KAS, "800000.00", "001", null),
            baris("D", COA_BEBAN, "200000.00", "001", null),
            baris("C", COA_STOK, "1000000.00", "001", UNIT_ID)));
    List<JurnalService.MultiLineSpec> diBawah = postedLines();
    assertEquals(3, diBawah.size());
    assertEquals(new BigDecimal("1000000.00"), diBawah.get(2).nominal());
    assertEquals(PersediaanStatus.TERJUAL, rugi.getStatus());

    clearInvocations(cabangTrxJurnalService);
    units.clear();
    TransaksiPersediaan laba =
        kendaraan(9L, PersediaanStatus.AKTIF, COA_STOK, "1000000.00", "002");
    units.put(9L, laba);
    service.create(
        teller,
        jurnal(
            baris("D", COA_KAS, "1200000.00", "001", null),
            baris("C", COA_STOK, "1000000.00", "001", 9L),
            baris("C", COA_PENDAPATAN, "200000.00", "001", null)));
    List<JurnalService.MultiLineSpec> diAtas = postedLines();
    assertEquals(3, diAtas.size());
    assertEquals(COA_PENDAPATAN, diAtas.get(2).coaId());
    assertEquals("001", diAtas.get(2).kodeCabang());
    assertEquals(new BigDecimal("200000.00"), diAtas.get(2).nominal());
    assertEquals(PersediaanStatus.TERJUAL, laba.getStatus());
    assertEquals(COA_STOK, laba.getCoaDebetId());
  }

  @Test
  void beberapaUnitSekaliJurnal() {
    TransaksiPersediaan pertama =
        kendaraan(UNIT_ID, PersediaanStatus.AKTIF, COA_STOK, "1000000.00", "002");
    TransaksiPersediaan kedua =
        kendaraan(8L, PersediaanStatus.AKTIF, COA_STOK_LAIN, "250000.00", "003");
    units.put(UNIT_ID, pertama);
    units.put(8L, kedua);

    service.create(
        teller,
        jurnal(
            baris("D", COA_KAS, "1250000.00", "001", null),
            baris("C", COA_STOK, "1000000.00", "001", UNIT_ID),
            baris("C", COA_STOK_LAIN, "250000.00", "001", 8L)));

    assertEquals(PersediaanStatus.TERJUAL, pertama.getStatus());
    assertEquals(PersediaanStatus.TERJUAL, kedua.getStatus());
    assertEquals(COA_STOK, pertama.getCoaDebetId());
    assertEquals(COA_STOK_LAIN, kedua.getCoaDebetId());
    verify(persediaanRepository, times(2)).save(any());
  }

  @Test
  void debetPersediaanDitolak() {
    assertTolak(
        jurnal(
            baris("D", COA_STOK, "1000000.00", "001", null),
            baris("C", COA_KAS, "1000000.00", "001", null)),
        "Baris Debet ke-1",
        "catat motor");
  }

  @Test
  void unitTidakMemenuhiSyaratDitolak() {
    assertTolak(
        jurnal(
            baris("D", COA_KAS, "1000000.00", "001", null),
            baris("C", COA_STOK, "1000000.00", "001", null)),
        "Baris Kredit ke-2",
        "wajib dipilih");

    assertTolak(
        jurnal(
            baris("D", COA_KAS, "1000000.00", "001", null),
            baris("C", COA_STOK, "1000000.00", "001", 99L)),
        "tidak ditemukan");

    units.put(UNIT_ID, kendaraan(UNIT_ID, PersediaanStatus.AKTIF, COA_STOK, "1000000.00", "002"));
    units.get(UNIT_ID).setJenis(PersediaanJenis.LAINNYA.name());
    assertTolak(jualPas(), "Hanya unit kendaraan");

    units.get(UNIT_ID).setJenis(PersediaanJenis.KENDARAAN.name());
    units.get(UNIT_ID).setStatus(PersediaanStatus.TERJUAL);
    assertTolak(jualPas(), "harus berstatus AKTIF");
    units.get(UNIT_ID).setStatus(PersediaanStatus.DIPINDAHKAN_AGUNAN);
    assertTolak(jualPas(), "harus berstatus AKTIF");

    units.get(UNIT_ID).setStatus(PersediaanStatus.AKTIF);
    units.get(UNIT_ID).setCoaDebetId(99L);
    assertTolak(jualPas(), "tidak berada pada COA");

    units.get(UNIT_ID).setCoaDebetId(COA_STOK);
    when(otorisasiPersediaanService.isMenunggu(UNIT_ID)).thenReturn(true);
    assertTolak(jualPas(), "menunggu otorisasi Persediaan");
    when(otorisasiPersediaanService.isMenunggu(UNIT_ID)).thenReturn(false);

    when(persediaanJualMenungguQuery.isJualMenunggu(UNIT_ID, null)).thenReturn(true);
    assertTolak(jualPas(), "menunggu jual");
    when(persediaanJualMenungguQuery.isJualMenunggu(UNIT_ID, null)).thenReturn(false);

    assertTolak(
        jurnal(
            baris("D", COA_KAS, "900000.00", "001", null),
            baris("C", COA_STOK, "900000.00", "001", UNIT_ID)),
        "harga buku");

    units.get(UNIT_ID).setKodeCabang("  ");
    assertTolak(jualPas(), "Kode cabang unit kosong");
    units.get(UNIT_ID).setKodeCabang("002");

    assertTolak(
        jurnal(
            baris("D", COA_KAS, "2000000.00", "001", null),
            baris("C", COA_STOK, "1000000.00", "001", UNIT_ID),
            baris("C", COA_STOK, "1000000.00", "001", UNIT_ID)),
        "Baris Kredit ke-3",
        "lebih dari sekali");
  }

  @Test
  void indukBelumDiaturTidakMenganggapLeafBiasaSebagaiPersediaan() {
    when(masterPembukuanService.getPersediaan()).thenReturn(pembukuan(null));
    units.put(UNIT_ID, kendaraan(UNIT_ID, PersediaanStatus.AKTIF, COA_STOK, "1000000.00", "002"));

    TransaksiLedgerLokalMutationResponse res =
        service.create(
            teller,
            jurnal(
                baris("D", COA_KAS, "1000000.00", "001", UNIT_ID),
                baris("C", COA_STOK, "1000000.00", "001", UNIT_ID)));

    assertEquals("POSTED", res.status());
    assertEquals(PersediaanStatus.AKTIF, units.get(UNIT_ID).getStatus());
    verify(persediaanRepository, never()).save(any());
    verify(coaService, never()).collectSelfAndDescendantIds(any());
  }

  @Test
  void jalurRemoteMenyimpanSnapshotDanBelumTerjual() throws Exception {
    TransaksiPersediaan unit = kendaraan(UNIT_ID, PersediaanStatus.AKTIF, COA_STOK, "1000000.00", "002");
    units.put(UNIT_ID, unit);
    when(hakLimitService.resolveLimits(TELLER_ID)).thenReturn(limits(new BigDecimal("1.00")));
    when(kandidatService.isKandidatDenganLimit(eq(ASSIGNEE_ID), anyString(), any(), anyString()))
        .thenReturn(true);
    when(requestRepository.save(any()))
        .thenAnswer(
            inv -> {
              OtorisasiRequest row = inv.getArgument(0);
              setId(row, 55L);
              return row;
            });

    TransaksiLedgerLokalMutationResponse res =
        service.create(
            teller,
            new CreateTransaksiLedgerLokalRequest(
                List.of(
                    baris("D", COA_KAS, "1000000.00", "001", null),
                    baris("C", COA_STOK, "1000000.00", "001", UNIT_ID)),
                ASSIGNEE_ID,
                "REMOTE",
                null));

    assertEquals("MENUNGGU_OTOR", res.status());
    assertEquals(PersediaanStatus.AKTIF, unit.getStatus());
    verify(persediaanRepository, never()).save(any());
    verify(cabangTrxJurnalService, never())
        .postLedgerLokal(
            any(), any(), any(), any(), any(), any(), any(), any(), any(), any());

    ArgumentCaptor<OtorisasiRequest> saved = ArgumentCaptor.forClass(OtorisasiRequest.class);
    verify(requestRepository).save(saved.capture());
    OtorisasiRequest req = saved.getValue();
    assertEquals(OtorisasiRequestStatus.MENUNGGU, req.getStatus());
    assertNull(req.getPersediaanId());
    JsonNode lines = objectMapper.readTree(req.getSnapshotRingkas()).get("lines");
    JsonNode kredit =
        lines.get(1);
    assertEquals(UNIT_ID, kredit.get("persediaanId").asLong());
    assertEquals("002", kredit.get("kodeCabang").asText());
    assertEquals(TransaksiTxnCodes.LEDGER_LOKAL, objectMapper.readTree(req.getSnapshotRingkas()).get("txnCode").asText());
  }

  @Test
  void previewDanSetujuPermintaanSendiriLolosLaluMenulisTerjual() throws Exception {
    TransaksiPersediaan unit = kendaraan(UNIT_ID, PersediaanStatus.AKTIF, COA_STOK, "1000000.00", "002");
    units.put(UNIT_ID, unit);
    when(persediaanJualMenungguQuery.isJualMenunggu(UNIT_ID, null)).thenReturn(true);
    when(persediaanJualMenungguQuery.isJualMenunggu(UNIT_ID, 55L)).thenReturn(false);
    doThrow(new ApiException(HttpStatus.BAD_REQUEST, "Cabang tidak siap."))
        .when(cabangTrxJurnalService)
        .assertCabangSiapUntukTag("999");
    OtorisasiRequest req = permintaan(55L);

    assertTolak(jualPas(), "menunggu jual");
    assertTrue(service.previewJurnalFromOtor(req).isEmpty());
    verify(persediaanRepository, never()).save(any());

    var posted = service.applyOtorSetuju(req);
    assertEquals(PersediaanStatus.TERJUAL, unit.getStatus());
    assertEquals(COA_STOK, unit.getCoaDebetId());
    assertEquals("POSTED", posted.status());
    verify(persediaanJualMenungguQuery, times(2)).isJualMenunggu(UNIT_ID, 55L);
    List<JurnalService.MultiLineSpec> lines = postedLines();
    assertEquals("002", lines.get(1).kodeCabang());
  }

  @Test
  void previewDanSetujuGagalBilaUnitDikunciPermintaanLain() throws Exception {
    units.put(UNIT_ID, kendaraan(UNIT_ID, PersediaanStatus.AKTIF, COA_STOK, "1000000.00", "002"));
    when(persediaanJualMenungguQuery.isJualMenunggu(UNIT_ID, 55L)).thenReturn(true);
    OtorisasiRequest req = permintaan(55L);

    ApiException preview =
        assertThrows(ApiException.class, () -> service.previewJurnalFromOtor(req));
    assertTrue(preview.getMessage().contains("menunggu jual"));
    ApiException setuju = assertThrows(ApiException.class, () -> service.applyOtorSetuju(req));
    assertTrue(setuju.getMessage().contains("menunggu jual"));
    assertEquals(PersediaanStatus.AKTIF, units.get(UNIT_ID).getStatus());
    verify(persediaanRepository, never()).save(any());
  }

  @Test
  void unitBerubahSebelumTulisTerjualMembatalkanPosting() {
    TransaksiPersediaan saatAturan =
        kendaraan(UNIT_ID, PersediaanStatus.AKTIF, COA_STOK, "1000000.00", "002");
    TransaksiPersediaan saatTulis =
        kendaraan(UNIT_ID, PersediaanStatus.DIPINDAHKAN_AGUNAN, COA_STOK, "1000000.00", "002");
    when(persediaanRepository.findById(UNIT_ID))
        .thenReturn(Optional.of(saatAturan), Optional.of(saatTulis));

    ApiException ex =
        assertThrows(ApiException.class, () -> service.create(teller, jualPas()));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertTrue(ex.getMessage().contains("tidak lagi dapat dijual"));
    verify(persediaanRepository, never()).save(any());
    assertEquals(COA_STOK, saatTulis.getCoaDebetId());
  }

  @Test
  void hintHanyaUnitYangLolos() {
    TransaksiPersediaan lolos =
        kendaraan(UNIT_ID, PersediaanStatus.AKTIF, COA_STOK, "1000000.00", "002");
    lolos.setJenisKendaraan("Motor");
    lolos.setMerk("Honda");
    lolos.setTipe("Beat");
    lolos.setNomorPolisi("B 1234 XY");
    TransaksiPersediaan tungguOtor =
        kendaraan(2L, PersediaanStatus.AKTIF, COA_STOK, "10.00", "002");
    TransaksiPersediaan tungguJual =
        kendaraan(3L, PersediaanStatus.AKTIF, COA_STOK, "10.00", "002");
    TransaksiPersediaan cabangKosong =
        kendaraan(4L, PersediaanStatus.AKTIF, COA_STOK, "10.00", " ");
    TransaksiPersediaan hargaNol =
        kendaraan(5L, PersediaanStatus.AKTIF, COA_STOK, "0.00", "002");
    TransaksiPersediaan lainnya =
        kendaraan(6L, PersediaanStatus.AKTIF, COA_STOK, "10.00", "002");
    lainnya.setJenis(PersediaanJenis.LAINNYA.name());
    TransaksiPersediaan pindah =
        kendaraan(8L, PersediaanStatus.DIPINDAHKAN_AGUNAN, COA_STOK, "10.00", "002");
    TransaksiPersediaan coaLain =
        kendaraan(9L, PersediaanStatus.AKTIF, 99L, "10.00", "002");
    when(otorisasiPersediaanService.isMenunggu(2L)).thenReturn(true);
    when(persediaanJualMenungguQuery.isJualMenunggu(3L, null)).thenReturn(true);
    when(persediaanRepository.findByJenisAndStatusAndCoaDebetIdOrderByIdDesc(
            PersediaanJenis.KENDARAAN.name(), PersediaanStatus.AKTIF, COA_STOK))
        .thenReturn(
            List.of(lolos, tungguOtor, tungguJual, cabangKosong, hargaNol, lainnya, pindah, coaLain));

    LedgerLokalPersediaanHintResponse hint = service.persediaanHint(COA_STOK);

    assertTrue(hint.leafUnderPersediaanKendaraan());
    assertEquals(1, hint.units().size());
    assertEquals(UNIT_ID, hint.units().get(0).id());
    assertEquals("Motor Honda Beat B 1234 XY", hint.units().get(0).ringkasan());
    assertEquals(new BigDecimal("1000000.00"), hint.units().get(0).harga());
    assertEquals("002", hint.units().get(0).kodeCabang());
  }

  @Test
  void hintKosongBilaIndukKosongAtauLeafDiLuarInduk() {
    when(masterPembukuanService.getPersediaan()).thenReturn(pembukuan(null));
    LedgerLokalPersediaanHintResponse tanpaInduk = service.persediaanHint(COA_STOK);
    assertFalse(tanpaInduk.leafUnderPersediaanKendaraan());
    assertTrue(tanpaInduk.units().isEmpty());

    when(masterPembukuanService.getPersediaan()).thenReturn(pembukuan(PARENT_ID));
    LedgerLokalPersediaanHintResponse bukanLeaf = service.persediaanHint(COA_KAS);
    assertFalse(bukanLeaf.leafUnderPersediaanKendaraan());
    assertTrue(bukanLeaf.units().isEmpty());
    verify(persediaanRepository, never())
        .findByJenisAndStatusAndCoaDebetIdOrderByIdDesc(any(), any(), any());

    ApiException kosong =
        assertThrows(ApiException.class, () -> service.persediaanHint(null));
    assertTrue(kosong.getMessage().contains("COA wajib dipilih"));
  }

  private void assertTolak(CreateTransaksiLedgerLokalRequest request, String... cuplikan) {
    ApiException ex = assertThrows(ApiException.class, () -> service.create(teller, request));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    for (String bagian : cuplikan) {
      assertTrue(ex.getMessage().contains(bagian), ex.getMessage());
    }
    verify(persediaanRepository, never()).save(any());
  }

  private List<JurnalService.MultiLineSpec> postedLines() {
    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<JurnalService.MultiLineSpec>> captor = ArgumentCaptor.forClass(List.class);
    verify(cabangTrxJurnalService, times(1))
        .postLedgerLokal(
            any(LocalDate.class),
            eq(JournalEventTypes.TRANSAKSI_LEDGER_LOKAL),
            anyString(),
            isNull(),
            captor.capture(),
            eq(JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL),
            anyLong(),
            isNull(),
            eq(TELLER_ID),
            nullable(Long.class));
    return captor.getValue();
  }

  private OtorisasiRequest permintaan(long id) throws Exception {
    OtorisasiRequest req = new OtorisasiRequest();
    setId(req, id);
    req.setJenis(com.motokredit.access.HakOtorisasiCodes.OTOR_TRANSAKSI);
    req.setStatus(OtorisasiRequestStatus.MENUNGGU);
    req.setUserPengajuId(TELLER_ID);
    req.setSnapshotRingkas(
        """
        {"txnCode":"%s","lines":[
          {"side":"D","coaId":20,"nominal":1000000.00,"keterangan":"Kas","kodeCabang":"001"},
          {"side":"C","coaId":10,"nominal":1000000.00,"keterangan":"Jual","kodeCabang":"999","persediaanId":7}
        ]}
        """
            .formatted(TransaksiTxnCodes.LEDGER_LOKAL));
    return req;
  }

  private static CreateTransaksiLedgerLokalRequest jualPas() {
    return jurnal(
        baris("D", COA_KAS, "1000000.00", "001", null),
        baris("C", COA_STOK, "1000000.00", "001", UNIT_ID));
  }

  private static CreateTransaksiLedgerLokalRequest jurnal(LedgerLokalLineRequest... lines) {
    return new CreateTransaksiLedgerLokalRequest(List.of(lines), null, null, null);
  }

  private static LedgerLokalLineRequest baris(
      String side, long coaId, String nominal, String kodeCabang, Long persediaanId) {
    return new LedgerLokalLineRequest(
        side,
        coaId,
        new BigDecimal(nominal),
        "keterangan",
        null,
        null,
        null,
        null,
        null,
        null,
        kodeCabang,
        persediaanId);
  }

  private static TransaksiPersediaan kendaraan(
      long id, String status, long coaDebetId, String harga, String kodeCabang) {
    TransaksiPersediaan row = new TransaksiPersediaan();
    setId(row, id);
    row.setJenis(PersediaanJenis.KENDARAAN.name());
    row.setStatus(status);
    row.setCoaDebetId(coaDebetId);
    row.setHarga(new BigDecimal(harga));
    row.setKodeCabang(kodeCabang);
    return row;
  }

  private static MasterPembukuanPersediaanResponse pembukuan(Long kendaraanCoaId) {
    return new MasterPembukuanPersediaanResponse(
        kendaraanCoaId, null, null, null, kendaraanCoaId != null, false, Instant.now());
  }

  private static UserLimitsDto limits(BigDecimal ledger) {
    return new UserLimitsDto(
        null, null, null, null, null, null, ledger, null, null, null, null);
  }

  private static UserAccount user(long id, String username) {
    UserAccount user = new UserAccount();
    setId(user, id);
    user.setUsername(username);
    user.setFullName(username);
    return user;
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
