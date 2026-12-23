package com.motokredit.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.EodRun;
import com.motokredit.eod.repo.EodRunRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.otorisasi.domain.OtorisasiJalur;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.pembukuan.amor.AmorLineStatuses;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddAmorLineRepository;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddRepository;
import com.motokredit.pembukuan.inventaris.domain.InventarisPenyelesaianJejak;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventarisAmorLine;
import com.motokredit.pembukuan.inventaris.repo.InventarisPenyelesaianJejakRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisAmorLineRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisRepository;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.repo.TransaksiReversalRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiReversalRequest;
import com.motokredit.transaksi.web.dto.TransaksiReversalLookupResponse;
import com.motokredit.transaksi.web.dto.TransaksiReversalMutationResponse;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/**
 * Mesin reversal + komplemen inventaris asli: setiap penyelesaian di-reverse sendiri memakai id
 * jejak. Repository disimulasikan di memori, termasuk cek bukti reversal yang memblokir.
 */
class TransaksiReversalInventarisSettleUlangTest {

  private static final long USER_ID = 4L;
  private static final long OTOR_ID = 7L;
  private static final long INV_ID = 21L;
  private static final long LINE_ID = 12L;
  private static final long JEJAK_1 = 901L;
  private static final long JEJAK_2 = 902L;
  private static final String NOMOR = "INV00021";
  private static final LocalDate HARI_INI = LocalDate.of(2026, 12, 23);

  private final Map<Class<?>, Object> deps = new HashMap<>();
  private final List<TransaksiReversal> buktiList = new ArrayList<>();
  private final List<InventarisPenyelesaianJejak> jejakList = new ArrayList<>();
  private final List<List<Long>> mirrorCoa = new ArrayList<>();

  private final TransaksiInventaris header = new TransaksiInventaris();
  private final TransaksiInventarisAmorLine line = new TransaksiInventarisAmorLine();
  private final UserAccount teller = user(USER_ID);

  private EodRunRepository eodRunRepository;
  private TransaksiInventarisBddReversalKomplemenService komplemen;
  private TransaksiReversalService service;

  @BeforeEach
  void setUp() throws Exception {
    setId(header, INV_ID);
    header.setNomorInventaris(NOMOR);
    header.setUserTransaksiId(USER_ID);
    header.setNominal(new BigDecimal("100000.00"));
    header.setTanggalSet(HARI_INI);
    header.setStatus(TransaksiAmorStatuses.AKTIF);
    setId(line, LINE_ID);
    line.setTransaksiInventarisId(INV_ID);
    line.setStatus(AmorLineStatuses.PENDING);

    stubInventaris();
    stubBuktiReversal();
    when(dep(SystemDateService.class).current()).thenReturn(HARI_INI);
    limitReversal("999999999");
    when(dep(CabangTrxJurnalService.class)
            .postReversalMirror(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any()))
        .thenAnswer(
            inv -> {
              mirrorCoa.add(coaIds(inv.getArgument(4)));
              return new JournalEntry();
            });

    eodRunRepository = dep(EodRunRepository.class);
    komplemen =
        new TransaksiInventarisBddReversalKomplemenService(
            dep(TransaksiInventarisRepository.class),
            dep(TransaksiInventarisAmorLineRepository.class),
            dep(InventarisPenyelesaianJejakRepository.class),
            dep(TransaksiBddRepository.class),
            dep(TransaksiBddAmorLineRepository.class),
            dep(JournalEntryRepository.class),
            eodRunRepository);
    deps.put(TransaksiInventarisBddReversalKomplemenService.class, komplemen);
    deps.put(ObjectMapper.class, new ObjectMapper());

    Constructor<?> ctor = TransaksiReversalService.class.getConstructors()[0];
    Object[] args = new Object[ctor.getParameterCount()];
    for (int i = 0; i < args.length; i++) {
      args[i] = dep(ctor.getParameterTypes()[i]);
    }
    service = (TransaksiReversalService) ctor.newInstance(args);
  }

  @Test
  void settleReverseSettleReverse_keduanyaBerhasilDenganJurnalSendiri() {
    settle(JEJAK_1, 301L, 302L);
    assertEquals("POSTED", reverse().status());
    assertEquals(TransaksiAmorStatuses.AKTIF, header.getStatus());
    assertEquals(AmorLineStatuses.PENDING, line.getStatus());

    settle(JEJAK_2, 401L, 402L);
    TransaksiReversalLookupResponse lookup = lookup();
    assertTrue(lookup.eligible(), lookup.ineligibleReason());
    assertEquals(JEJAK_2, lookup.sourceId());
    assertEquals("POSTED", reverse().status());

    assertEquals(TransaksiAmorStatuses.AKTIF, header.getStatus());
    assertEquals(AmorLineStatuses.PENDING, line.getStatus());
    assertEquals(
        List.of(JEJAK_1, JEJAK_2), buktiList.stream().map(TransaksiReversal::getSourceId).toList());
    assertEquals(List.of(List.of(301L, 302L), List.of(401L, 402L)), mirrorCoa);
  }

  @Test
  void penyelesaianYangSama_tidakBisaDireverseDuaKali() {
    settle(JEJAK_1, 301L, 302L);
    reverse();

    TransaksiReversalLookupResponse lookup = lookup();
    assertEquals(JEJAK_1, lookup.sourceId());
    assertEquals("REVERSED", lookup.status());
    assertFalse(lookup.eligible());
    assertDitolak(TransaksiInventarisBddReversalKomplemenService.MSG_SUDAH_REVERSED);

    // Penyelesaian baru tidak menghidupkan lagi penyelesaian lama.
    settle(JEJAK_2, 401L, 402L);
    assertEquals(
        TransaksiInventarisBddReversalKomplemenService.MSG_SUDAH_REVERSED,
        komplemen.alasanTidakDapatDiundo(TransaksiReversal.SRC_INVENTARIS_SETTLE, JEJAK_1));
    assertThrows(
        ApiException.class, () -> komplemen.undo(TransaksiReversal.SRC_INVENTARIS_SETTLE, JEJAK_1));
    assertEquals(TransaksiAmorStatuses.SELESAI, header.getStatus());
    assertEquals(1, mirrorCoa.size());
  }

  @Test
  void remote_setujuMemakaiIdJejak() {
    settle(JEJAK_1, 301L, 302L);
    reverse();
    settle(JEJAK_2, 401L, 402L);
    limitReversal("1");

    TransaksiReversalMutationResponse res = reverse();
    assertEquals(TransaksiReversal.STATUS_MENUNGGU_OTOR, res.status());
    TransaksiReversal pending = buktiList.get(1);
    assertEquals(JEJAK_2, pending.getSourceId());
    assertEquals(TransaksiAmorStatuses.SELESAI, header.getStatus());
    assertEquals(1, mirrorCoa.size());

    // Pengajuan yang masih menunggu tetap memblokir pengajuan kedua.
    assertDitolak("Transaksi ini sudah di-reversal atau masih menunggu otorisasi reversal.");

    OtorisasiRequest req = new OtorisasiRequest();
    setId(req, pending.getOtorisasiRequestId());
    req.setJenis(HakOtorisasiCodes.OTOR_REVERSAL);

    List<List<Long>> previewCoa = new ArrayList<>();
    when(dep(CabangTrxJurnalService.class).buildReversalMirrorLines(any(), any(), any()))
        .thenAnswer(
            inv -> {
              previewCoa.add(coaIds(inv.getArgument(0)));
              return List.of();
            });
    service.previewJurnalFromOtor(req);
    assertEquals(List.of(List.of(401L, 402L)), previewCoa);

    service.applyOtorSetuju(req);
    assertEquals(TransaksiReversal.STATUS_POSTED, pending.getStatus());
    assertEquals(TransaksiAmorStatuses.AKTIF, header.getStatus());
    assertTrue(jejakList.get(1).isReversed());
    assertEquals(List.of(401L, 402L), mirrorCoa.get(1));
  }

  @Test
  void eodSetelahPenyelesaianUlang_tetapDitolak() {
    settle(JEJAK_1, 301L, 302L);
    reverse();
    settle(JEJAK_2, 401L, 402L);
    when(eodRunRepository.existsByBusinessDateAndStatus(HARI_INI, EodRun.STATUS_SUCCESS))
        .thenReturn(true);

    assertDitolak(TransaksiInventarisBddReversalKomplemenService.MSG_EOD_SETELAH_SETTLE);
    assertEquals(TransaksiAmorStatuses.SELESAI, header.getStatus());
    assertFalse(jejakList.get(1).isReversed());
    assertEquals(1, mirrorCoa.size());
  }

  @Test
  void tanpaJejakSamaSekali_ditolak() {
    header.setStatus(TransaksiAmorStatuses.SELESAI);
    assertDitolak(TransaksiInventarisBddReversalKomplemenService.MSG_JEJAK_SETTLE_HILANG);
    assertThrows(ApiException.class, this::lookup);
  }

  private TransaksiReversalLookupResponse lookup() {
    return service.lookupJenis(teller, TransaksiReversal.JENIS_INVENTARIS_PENYELESAIAN, NOMOR);
  }

  private TransaksiReversalMutationResponse reverse() {
    return service.create(
        teller,
        new CreateTransaksiReversalRequest(
            null,
            "batal selesai",
            OTOR_ID,
            OtorisasiJalur.REMOTE,
            null,
            TransaksiReversal.JENIS_INVENTARIS_PENYELESAIAN,
            NOMOR));
  }

  private void assertDitolak(String pesan) {
    ApiException ex = assertThrows(ApiException.class, this::reverse);
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(pesan, ex.getMessage());
  }

  /** Meniru efek penyelesaian: header SELESAI, jadwal dibatalkan, jejak baru dengan jurnalnya. */
  private void settle(long jejakId, long pair2Id, long specialId) {
    assertEquals(TransaksiAmorStatuses.AKTIF, header.getStatus());
    stubJurnal(pair2Id, JournalEventTypes.SRC_INVENTARIS_SETTLE_PAIR2);
    stubJurnal(specialId, JournalEventTypes.SRC_INVENTARIS_SETTLE);
    line.setStatus(AmorLineStatuses.CANCELLED);
    header.setStatus(TransaksiAmorStatuses.SELESAI);
    header.setTanggalPenyelesaian(HARI_INI);
    header.setUserPenyelesaianId(USER_ID);
    header.setSettlePair2JournalEntryId(pair2Id);
    header.setSettleSpecialJournalEntryId(specialId);
    InventarisPenyelesaianJejak jejak = new InventarisPenyelesaianJejak();
    setId(jejak, jejakId);
    jejak.setTransaksiInventarisId(INV_ID);
    jejak.setUserId(USER_ID);
    jejak.setTanggal(HARI_INI);
    jejak.setCancelledLineIds(String.valueOf(LINE_ID));
    jejak.setSettlePair2JournalEntryId(pair2Id);
    jejak.setSettleSpecialJournalEntryId(specialId);
    jejakList.add(jejak);
  }

  /** Baris jurnal memakai COA = id jurnal supaya mirror bisa ditelusuri ke jurnal asalnya. */
  private void stubJurnal(long journalId, String sourceType) {
    JournalEntry entry = new JournalEntry();
    setId(entry, journalId);
    entry.setSourceType(sourceType);
    entry.setSourceId(INV_ID);
    entry.setBusinessDate(HARI_INI);
    when(dep(JournalEntryRepository.class).findById(journalId)).thenReturn(Optional.of(entry));
    JournalLine jl = new JournalLine();
    jl.setLineNo((short) 1);
    jl.setCoaId(journalId);
    jl.setSide(JournalLine.SIDE_DEBET);
    jl.setNominal(new BigDecimal("100000.00"));
    when(dep(JournalLineRepository.class).findByJournalEntryIdOrderByLineNoAsc(journalId))
        .thenReturn(List.of(jl));
  }

  private void stubInventaris() {
    TransaksiInventarisRepository inventaris = dep(TransaksiInventarisRepository.class);
    when(inventaris.findById(INV_ID)).thenReturn(Optional.of(header));
    when(inventaris.findByNomorInventaris(NOMOR)).thenReturn(Optional.of(header));
    when(dep(TransaksiInventarisAmorLineRepository.class)
            .findByTransaksiInventarisIdOrderByNoBulanAsc(INV_ID))
        .thenReturn(List.of(line));

    InventarisPenyelesaianJejakRepository jejak = dep(InventarisPenyelesaianJejakRepository.class);
    Comparator<InventarisPenyelesaianJejak> byId =
        Comparator.comparing(InventarisPenyelesaianJejak::getId);
    when(jejak.findById(anyLong()))
        .thenAnswer(
            inv -> jejakList.stream().filter(j -> j.getId().equals(inv.getArgument(0))).findFirst());
    when(jejak.findFirstByTransaksiInventarisIdAndReversedFalseOrderByIdDesc(INV_ID))
        .thenAnswer(inv -> jejakList.stream().filter(j -> !j.isReversed()).max(byId));
    when(jejak.findFirstByTransaksiInventarisIdOrderByIdDesc(INV_ID))
        .thenAnswer(inv -> jejakList.stream().max(byId));
  }

  private void stubBuktiReversal() {
    TransaksiReversalRepository bukti = dep(TransaksiReversalRepository.class);
    when(bukti.save(any(TransaksiReversal.class)))
        .thenAnswer(
            inv -> {
              TransaksiReversal row = inv.getArgument(0);
              if (row.getId() == null) {
                setId(row, 80L + buktiList.size());
                buktiList.add(row);
              }
              return row;
            });
    when(bukti.existsBySourceTableAndSourceIdAndStatusIn(anyString(), anyLong(), any()))
        .thenAnswer(
            inv -> memblokir(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2), null));
    when(bukti.existsBySourceTableAndSourceIdAndStatusInAndIdNot(
            anyString(), anyLong(), any(), anyLong()))
        .thenAnswer(
            inv ->
                memblokir(
                    inv.getArgument(0),
                    inv.getArgument(1),
                    inv.getArgument(2),
                    inv.getArgument(3)));
    when(bukti.findByOtorisasiRequestId(anyLong()))
        .thenAnswer(
            inv ->
                buktiList.stream()
                    .filter(r -> inv.getArgument(0).equals(r.getOtorisasiRequestId()))
                    .findFirst());

    when(dep(OtorisasiKandidatService.class).isKandidatDenganLimit(eq(OTOR_ID), any(), any()))
        .thenReturn(true);
    when(dep(UserAccountRepository.class).findById(OTOR_ID)).thenReturn(Optional.of(user(OTOR_ID)));
    when(dep(OtorisasiRequestRepository.class).save(any(OtorisasiRequest.class)))
        .thenAnswer(
            inv -> {
              setId(inv.getArgument(0), 500L);
              return inv.getArgument(0);
            });
  }

  private boolean memblokir(
      String sourceTable, Long sourceId, Collection<String> statuses, Long kecualiId) {
    return buktiList.stream()
        .anyMatch(
            r ->
                r.getSourceTable().equals(sourceTable)
                    && r.getSourceId().equals(sourceId)
                    && statuses.contains(r.getStatus())
                    && !r.getId().equals(kecualiId));
  }

  private void limitReversal(String limit) {
    when(dep(HakLimitService.class).resolveLimits(USER_ID))
        .thenReturn(
            new UserLimitsDto(
                null, null, null, null, null, null, null, new BigDecimal(limit), null, null, null));
  }

  private static List<Long> coaIds(List<JurnalService.MultiLineSpec> specs) {
    return specs.stream().map(JurnalService.MultiLineSpec::coaId).toList();
  }

  @SuppressWarnings("unchecked")
  private <T> T dep(Class<T> type) {
    return (T) deps.computeIfAbsent(type, t -> mock(t));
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
