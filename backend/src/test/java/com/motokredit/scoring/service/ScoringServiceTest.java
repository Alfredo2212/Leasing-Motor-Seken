package com.motokredit.scoring.service;

import static com.motokredit.scoring.service.ScoringTestData.bd;
import static com.motokredit.scoring.service.ScoringTestData.budiman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.scoring.domain.ScoringKredit;
import com.motokredit.scoring.domain.ScoringNomorCounter;
import com.motokredit.scoring.domain.ScoringParameter;
import com.motokredit.scoring.domain.ScoringStatus;
import com.motokredit.scoring.model.KolomBobot;
import com.motokredit.scoring.model.Pekerjaan;
import com.motokredit.scoring.model.ScoringInput;
import com.motokredit.scoring.model.ScoringInput.DataPemohonInput;
import com.motokredit.scoring.model.ScoringParameterData;
import com.motokredit.scoring.model.ScoringParameterData.IndikatorParameter;
import com.motokredit.scoring.model.ScoringParameterDefaults;
import com.motokredit.scoring.model.ScoringPesan;
import com.motokredit.scoring.model.SeverityPesan;
import com.motokredit.scoring.model.SkemaKredit;
import com.motokredit.scoring.model.TipeIndikator;
import com.motokredit.scoring.repo.ScoringKreditRepository;
import com.motokredit.scoring.repo.ScoringNomorCounterRepository;
import com.motokredit.scoring.repo.ScoringParameterRepository;
import com.motokredit.scoring.web.dto.ScoringDtos.Detail;
import com.motokredit.scoring.web.dto.ScoringDtos.HitungResponse;
import com.motokredit.scoring.web.dto.ScoringDtos.ParameterResponse;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

class ScoringServiceTest {

  private static final Clock CLOCK_2026 = clock("2026-12-28T06:00:00Z");

  private final Map<Long, ScoringKredit> rows = new HashMap<>();
  private final Map<Integer, ScoringNomorCounter> counters = new HashMap<>();
  private long nextId = 1;

  private ScoringKreditRepository repository;
  private ScoringNomorCounterRepository counterRepository;
  private ScoringParameterRepository parameterRepository;
  private UserAccountRepository userRepository;
  private MenuAccessService menuAccessService;
  private ScoringParameterService parameterService;
  private ScoringService service;
  private UserAccount actor;

  @BeforeEach
  void setUp() {
    repository = mock(ScoringKreditRepository.class);
    counterRepository = mock(ScoringNomorCounterRepository.class);
    parameterRepository = mock(ScoringParameterRepository.class);
    userRepository = mock(UserAccountRepository.class);
    menuAccessService = mock(MenuAccessService.class);

    when(repository.save(any(ScoringKredit.class)))
        .thenAnswer(
            inv -> {
              ScoringKredit row = inv.getArgument(0);
              if (row.getId() == null) {
                ReflectionTestUtils.setField(row, "id", nextId++);
              }
              rows.put(row.getId(), row);
              return row;
            });
    when(repository.findById(anyLong()))
        .thenAnswer(inv -> Optional.ofNullable(rows.get((Long) inv.getArgument(0))));
    when(repository.lockById(anyLong()))
        .thenAnswer(inv -> Optional.ofNullable(rows.get((Long) inv.getArgument(0))));
    doAnswer(inv -> rows.remove(((ScoringKredit) inv.getArgument(0)).getId()))
        .when(repository)
        .delete(any(ScoringKredit.class));
    when(counterRepository.lockByTahun(anyInt()))
        .thenAnswer(inv -> Optional.ofNullable(counters.get((Integer) inv.getArgument(0))));
    when(counterRepository.save(any(ScoringNomorCounter.class)))
        .thenAnswer(
            inv -> {
              ScoringNomorCounter c = inv.getArgument(0);
              counters.put(c.getTahun(), c);
              return c;
            });
    setParameter(ScoringParameterDefaults.create());

    actor = new UserAccount();
    ReflectionTestUtils.setField(actor, "id", 5L);
    actor.setFullName("Analis Satu");
    actor.setHomeBranch("002");

    parameterService =
        new ScoringParameterService(
            parameterRepository, userRepository, new ScoringValidator(), menuAccessService);
    service = serviceWith(CLOCK_2026);
  }

  // ---------------------------------------------------------------- Nomor

  @Test
  void nomorBerurutPerTahunDanMulaiDariSatuDiTahunBaru() {
    Detail a = service.create(actor, budiman(true));
    Detail b = service.create(actor, budiman(true));
    assertEquals("0001/SCR/2026", a.nomorScoring());
    assertEquals("0002/SCR/2026", b.nomorScoring());

    Detail c = serviceWith(clock("2027-01-01T00:30:00Z")).create(actor, budiman(true));
    assertEquals("0001/SCR/2027", c.nomorScoring());
    assertEquals(2, counters.get(2026).getLastUrut());
    assertEquals(1, counters.get(2027).getLastUrut());

    ScoringKredit row = rows.get(c.id());
    assertEquals(2027, row.getNomorTahun());
    assertEquals(1, row.getNomorUrut());
  }

  @Test
  void nomorMelanjutkanCounterDanCelahDraftDihapusTidakDipakaiUlang() {
    counters.put(2026, new ScoringNomorCounter(2026, 41));
    Detail a = service.create(actor, budiman(true));
    assertEquals("0042/SCR/2026", a.nomorScoring());

    service.delete(actor, a.id());
    Detail b = service.create(actor, budiman(true));
    assertEquals("0043/SCR/2026", b.nomorScoring());
  }

  @Test
  void createDraftDitolakTidakMemakaiNomor() {
    ScoringValidasiException ex =
        assertThrows(ScoringValidasiException.class, () -> service.create(actor, null));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals(ScoringValidator.MSG_NAMA_WAJIB, ex.getPesan().get(0).pesan());
    assertTrue(ex.getMessage().startsWith(ScoringService.JUDUL_DRAFT));
    verifyNoInteractions(counterRepository);
    verify(repository, never()).save(any());
  }

  // ---------------------------------------------------------------- Create / kolom ringkasan

  @Test
  void createMenyimpanDraftSnapshotDanKolomRingkasan() {
    Detail d = service.create(actor, budiman(true));

    assertEquals(ScoringStatus.DRAFT, d.status());
    assertEquals("Budiman", d.namaPemohon());
    assertEquals(bd("13000000.00"), d.nominalPermohonan());
    assertEquals(bd("2.42"), d.totalSkor());
    assertEquals("Tidak layak", d.kesimpulan());
    assertEquals("002", d.kodeCabang());
    assertEquals(5L, d.createdByUserId());
    assertNull(d.finalizedAt());
    assertEquals(ScoringParameterDefaults.create(), d.parameter());
    assertEquals(bd("2.42"), d.hasil().rekap().totalSkor());
    assertFalse(ScoringValidator.adaBlocking(d.pesan()));

    ScoringKredit row = rows.get(d.id());
    assertEquals(bd("2.42"), row.getTotalSkor());
    assertEquals("Tidak layak", row.getKesimpulan());
    assertNotNull(row.getHasil());
  }

  @Test
  void draftBelumLengkapKolomSkorDanKesimpulanKosong() {
    ScoringInput sebagian =
        new ScoringInput(
            new DataPemohonInput(
                "  Siti  ",
                Pekerjaan.NON_PENGUSAHA,
                null,
                null,
                null,
                null,
                null,
                SkemaKredit.KTA),
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);
    Detail d = service.create(actor, sebagian);

    assertEquals("Siti", d.namaPemohon());
    assertNotNull(d.hasil().rekap().totalSkor());
    assertFalse(d.hasil().rekap().lengkap());
    assertNull(d.totalSkor());
    assertNull(d.kesimpulan());
    assertNull(d.nominalPermohonan());
    assertTrue(ScoringValidator.adaBlocking(d.pesan()));
  }

  @Test
  void updateMenghitungUlangDanMemperbaruiKolomRingkasan() {
    Detail d = service.create(actor, budiman(true));
    Detail u = service.update(actor, d.id(), budiman(false));

    assertEquals(d.nomorScoring(), u.nomorScoring());
    assertEquals(bd("2.96"), u.totalSkor());
    assertEquals("Kurang layak", u.kesimpulan());
  }

  // ---------------------------------------------------------------- Final

  @Test
  void finalkanMenguncidanMenyimpanWaktuFinal() {
    Detail d = service.create(actor, budiman(true));
    Detail f = service.finalkan(actor, d.id());

    assertEquals(ScoringStatus.FINAL, f.status());
    assertEquals(Instant.parse("2026-12-28T06:00:00Z"), f.finalizedAt());
    assertEquals(bd("2.42"), f.totalSkor());
    assertEquals("Tidak layak", f.kesimpulan());
  }

  @Test
  void finalTidakDapatDiubahDihapusAtauDifinalkanLagi() {
    Detail d = service.create(actor, budiman(true));
    service.finalkan(actor, d.id());
    ScoringInput sebelum = rows.get(d.id()).getInput();

    ApiException ubah =
        assertThrows(ApiException.class, () -> service.update(actor, d.id(), budiman(false)));
    assertEquals(HttpStatus.CONFLICT, ubah.getStatus());
    assertEquals(ScoringService.MSG_FINAL_UBAH, ubah.getMessage());

    ApiException hapus = assertThrows(ApiException.class, () -> service.delete(actor, d.id()));
    assertEquals(HttpStatus.CONFLICT, hapus.getStatus());
    assertEquals(ScoringService.MSG_FINAL_HAPUS, hapus.getMessage());

    ApiException lagi = assertThrows(ApiException.class, () -> service.finalkan(actor, d.id()));
    assertEquals(HttpStatus.CONFLICT, lagi.getStatus());
    assertEquals(ScoringService.MSG_SUDAH_FINAL, lagi.getMessage());

    ScoringKredit row = rows.get(d.id());
    assertEquals(ScoringStatus.FINAL, row.getStatus());
    assertEquals(sebelum, row.getInput());
    assertEquals(bd("2.42"), row.getTotalSkor());
    verify(repository, never()).delete(any(ScoringKredit.class));
  }

  @Test
  void finalkanDitolakDenganPesanBlocking() {
    ScoringInput hanyaNama =
        new ScoringInput(
            new DataPemohonInput("Budiman", null, null, null, null, null, null, null),
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null);
    Detail d = service.create(actor, hanyaNama);

    ScoringValidasiException ex =
        assertThrows(ScoringValidasiException.class, () -> service.finalkan(actor, d.id()));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().startsWith(ScoringService.JUDUL_FINAL + ": "));
    assertFalse(ex.getPesan().isEmpty());
    assertTrue(ex.getPesan().stream().allMatch(p -> p.severity() == SeverityPesan.BLOCKING));
    assertTrue(
        ex.getPesan().stream()
            .map(ScoringPesan::field)
            .anyMatch("dataPemohon.pekerjaan"::equals));
    assertEquals(ScoringStatus.DRAFT, rows.get(d.id()).getStatus());
    assertNull(rows.get(d.id()).getFinalizedAt());
  }

  @Test
  void finalkanTidakDitolakOlehPeringatan() {
    ScoringInput melebihi =
        ScoringTestData.withKonsumsi(
            budiman(false), ScoringTestData.konsumsiBudiman(true, bd("30000000")));
    Detail d = service.create(actor, melebihi);
    assertTrue(
        d.pesan().stream()
            .anyMatch(p -> ScoringValidator.MSG_USULAN_MELEBIHI.equals(p.pesan())));

    assertEquals(ScoringStatus.FINAL, service.finalkan(actor, d.id()).status());
  }

  // ---------------------------------------------------------------- Delete

  @Test
  void hapusDraft() {
    Detail d = service.create(actor, budiman(true));
    service.delete(actor, d.id());
    assertFalse(rows.containsKey(d.id()));

    ApiException ex = assertThrows(ApiException.class, () -> service.get(actor, d.id()));
    assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    assertEquals(ScoringService.MSG_TIDAK_DITEMUKAN, ex.getMessage());
  }

  // ---------------------------------------------------------------- Snapshot

  @Test
  void perubahanParameterTidakMengubahScoringYangSudahAda() {
    Detail lama = service.create(actor, budiman(true));
    assertEquals(bd("3.60"), lama.hasil().character().skor());

    // Character 40/20/40 → 20/40/40: skala 3,4,4 jadi 3.8 dan total Rekap 2.48.
    ParameterResponse baru = parameterService.update(actor, characterDiubah());
    setParameter(baru.data());

    Detail diubah = service.update(actor, lama.id(), budiman(true));
    assertEquals(bd("3.60"), diubah.hasil().character().skor());
    assertEquals(bd("2.42"), diubah.totalSkor());
    assertEquals(ScoringParameterDefaults.create(), diubah.parameter());

    HitungResponse denganId = service.hitung(actor, budiman(true), lama.id());
    assertEquals(bd("2.42"), denganId.hasil().rekap().totalSkor());

    HitungResponse tanpaId = service.hitung(actor, budiman(true), null);
    assertEquals(bd("3.80"), tanpaId.hasil().character().skor());
    assertEquals(bd("2.48"), tanpaId.hasil().rekap().totalSkor());

    Detail scoringBaru = service.create(actor, budiman(true));
    assertEquals(bd("2.48"), scoringBaru.totalSkor());
    assertEquals(characterDiubah(), scoringBaru.parameter());

    assertEquals(bd("2.42"), service.finalkan(actor, lama.id()).totalSkor());
  }

  // ---------------------------------------------------------------- Hitung

  @Test
  void hitungTidakMenyimpanDanMengembalikanPesan() {
    HitungResponse ok = service.hitung(actor, budiman(true), null);
    assertTrue(ok.bisaDifinalkan());
    assertEquals(bd("2.42"), ok.hasil().rekap().totalSkor());

    HitungResponse kosong = service.hitung(actor, null, null);
    assertFalse(kosong.bisaDifinalkan());
    assertTrue(
        kosong.pesan().stream()
            .anyMatch(p -> ScoringValidator.MSG_NAMA_WAJIB.equals(p.pesan())));

    verify(repository, never()).save(any());
    verifyNoInteractions(counterRepository);
  }

  @Test
  void hitungDenganIdTidakDikenalDitolak() {
    ApiException ex =
        assertThrows(ApiException.class, () -> service.hitung(actor, budiman(true), 99L));
    assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
  }

  // ---------------------------------------------------------------- List

  @Test
  void statusFilterTidakDikenalDitolak() {
    ApiException ex =
        assertThrows(
            ApiException.class, () -> service.list(actor, null, "batal", null, null, 0, 20));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
  }

  // ---------------------------------------------------------------- Menu

  @Test
  void semuaOperasiMemerlukanMenuScoring() {
    doThrow(new ApiException(HttpStatus.FORBIDDEN, "Anda tidak memiliki akses menu Scoring"))
        .when(menuAccessService)
        .requireMenu(actor, MenuCodes.PENGAJUAN_SCORING);

    List<Runnable> semua =
        List.of(
            () -> service.list(actor, null, null, null, null, 0, 20),
            () -> service.get(actor, 1L),
            () -> service.create(actor, budiman(true)),
            () -> service.update(actor, 1L, budiman(true)),
            () -> service.finalkan(actor, 1L),
            () -> service.delete(actor, 1L),
            () -> service.hitung(actor, budiman(true), null));
    for (Runnable r : semua) {
      ApiException ex = assertThrows(ApiException.class, r::run);
      assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }
    verifyNoInteractions(repository, counterRepository);
  }

  // ---------------------------------------------------------------- util

  private ScoringService serviceWith(Clock clock) {
    return new ScoringService(
        repository,
        counterRepository,
        parameterService,
        new ScoringCalculator(),
        new ScoringValidator(),
        userRepository,
        menuAccessService,
        clock);
  }

  private void setParameter(ScoringParameterData data) {
    ScoringParameter row = new ScoringParameter();
    row.setData(data);
    when(parameterRepository.findById(ScoringParameter.SINGLETON_ID)).thenReturn(Optional.of(row));
    when(parameterRepository.save(any(ScoringParameter.class)))
        .thenAnswer(inv -> inv.getArgument(0));
  }

  private static ScoringParameterData characterDiubah() {
    ScoringParameterData d = ScoringParameterDefaults.create();
    return new ScoringParameterData(
        List.of(
            character("Kelengkapan Data Kredit", "20"),
            character("Kejujuran/Terbuka", "40"),
            character("Ketepatan pembayaran angsuran kredit", "40")),
        d.capacity(),
        d.capital(),
        d.condition(),
        d.collateral(),
        d.ambangCapacity(),
        d.ambangRasioAgunan(),
        d.jenisAgunan(),
        d.bobotRekap(),
        d.batasAtasKategori(),
        d.minimumCollateral(),
        d.faktorPengurangPihakLainPersen(),
        d.defaultInput());
  }

  private static IndikatorParameter character(String label, String bobot) {
    return new IndikatorParameter(
        label, TipeIndikator.MANUAL, Map.of(KolomBobot.TUNGGAL, new BigDecimal(bobot)));
  }

  private static Clock clock(String instant) {
    return Clock.fixed(Instant.parse(instant), ScoringService.ZONE_WIB);
  }
}
