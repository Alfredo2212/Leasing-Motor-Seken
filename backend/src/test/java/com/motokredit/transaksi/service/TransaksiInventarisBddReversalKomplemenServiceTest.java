package com.motokredit.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.EodRun;
import com.motokredit.eod.repo.EodRunRepository;
import com.motokredit.pembukuan.amor.AmorLineStatuses;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.bdd.domain.TransaksiBdd;
import com.motokredit.pembukuan.bdd.domain.TransaksiBddAmorLine;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddAmorLineRepository;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddRepository;
import com.motokredit.pembukuan.inventaris.domain.InventarisPenyelesaianJejak;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventarisAmorLine;
import com.motokredit.pembukuan.inventaris.repo.InventarisPenyelesaianJejakRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisAmorLineRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisRepository;
import com.motokredit.transaksi.domain.TransaksiReversal;
import java.lang.reflect.Field;
import java.math.BigDecimal;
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
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransaksiInventarisBddReversalKomplemenServiceTest {

  private static final long INV_ID = 21L;
  private static final long BDD_ID = 45L;
  private static final long USER_ID = 4L;
  private static final LocalDate HARI_INI = LocalDate.of(2026, 12, 22);

  @Mock private TransaksiInventarisRepository inventarisRepository;
  @Mock private TransaksiInventarisAmorLineRepository inventarisAmorLineRepository;
  @Mock private InventarisPenyelesaianJejakRepository penyelesaianJejakRepository;
  @Mock private TransaksiBddRepository bddRepository;
  @Mock private TransaksiBddAmorLineRepository bddAmorLineRepository;
  @Mock private JournalEntryRepository journalEntryRepository;
  @Mock private EodRunRepository eodRunRepository;

  private TransaksiInventarisBddReversalKomplemenService service;

  @BeforeEach
  void setUp() {
    service =
        new TransaksiInventarisBddReversalKomplemenService(
            inventarisRepository,
            inventarisAmorLineRepository,
            penyelesaianJejakRepository,
            bddRepository,
            bddAmorLineRepository,
            journalEntryRepository,
            eodRunRepository);
    when(inventarisRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(inventarisAmorLineRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(bddRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(bddAmorLineRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(penyelesaianJejakRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(penyelesaianJejakRepository.findFirstByTransaksiInventarisIdAndReversedFalseOrderByIdDesc(
            INV_ID))
        .thenReturn(Optional.empty());
    when(eodRunRepository.existsByBusinessDateAndStatus(HARI_INI, EodRun.STATUS_SUCCESS))
        .thenReturn(false);
  }

  @Test
  void reversePengadaanInventaris_headerReversed_jadwalTidakPending() {
    TransaksiInventaris header = inventarisAktif();
    TransaksiInventarisAmorLine pending = invLine(11L, AmorLineStatuses.PENDING);
    stubInventaris(header, List.of(pending));
    stubPair1Inventaris();

    assertNull(
        service.alasanTidakDapatDiundo(TransaksiReversal.SRC_TRANSAKSI_INVENTARIS, INV_ID));
    service.undo(TransaksiReversal.SRC_TRANSAKSI_INVENTARIS, INV_ID);

    assertEquals(TransaksiAmorStatuses.REVERSED, header.getStatus());
    assertEquals(AmorLineStatuses.CANCELLED, pending.getStatus());
  }

  @Test
  void pengadaanInventarisSudahAmortisasiEod_ditolak() {
    TransaksiInventaris header = inventarisAktif();
    stubInventaris(
        header,
        List.of(invLine(11L, AmorLineStatuses.POSTED), invLine(12L, AmorLineStatuses.PENDING)));

    String alasan =
        service.alasanTidakDapatDiundo(TransaksiReversal.SRC_TRANSAKSI_INVENTARIS, INV_ID);

    assertEquals(TransaksiInventarisBddReversalKomplemenService.MSG_EOD_AMORT, alasan);
    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.undo(TransaksiReversal.SRC_TRANSAKSI_INVENTARIS, INV_ID));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(TransaksiAmorStatuses.AKTIF, header.getStatus());
  }

  @Test
  void pengadaanInventarisMasihSelesai_ditolakReversePenyelesaianDulu() {
    TransaksiInventaris header = inventarisAktif();
    header.setStatus(TransaksiAmorStatuses.SELESAI);
    stubInventaris(header, List.of(invLine(11L, AmorLineStatuses.CANCELLED)));

    String alasan =
        service.alasanTidakDapatDiundo(TransaksiReversal.SRC_TRANSAKSI_INVENTARIS, INV_ID);

    assertEquals(TransaksiInventarisBddReversalKomplemenService.MSG_SETTLE_HIDUP, alasan);
  }

  @Test
  void reversePenyelesaian_headerAktif_barisCancelledKembaliPending() {
    TransaksiInventaris header = inventarisSelesai();
    TransaksiInventarisAmorLine posted = invLine(11L, AmorLineStatuses.POSTED);
    TransaksiInventarisAmorLine cancelled = invLine(12L, AmorLineStatuses.CANCELLED);
    stubInventaris(header, List.of(posted, cancelled));
    stubSettleJournals();
    InventarisPenyelesaianJejak jejak = jejakSettle("12");
    when(penyelesaianJejakRepository.findFirstByTransaksiInventarisIdAndReversedFalseOrderByIdDesc(
            INV_ID))
        .thenReturn(Optional.of(jejak));

    assertNull(service.alasanTidakDapatDiundo(TransaksiReversal.SRC_INVENTARIS_SETTLE, INV_ID));
    List<JournalEntry> journals =
        service.loadJournals(TransaksiReversal.SRC_INVENTARIS_SETTLE, INV_ID);
    assertEquals(2, journals.size());
    service.undo(TransaksiReversal.SRC_INVENTARIS_SETTLE, INV_ID);

    assertEquals(TransaksiAmorStatuses.AKTIF, header.getStatus());
    assertEquals(AmorLineStatuses.POSTED, posted.getStatus());
    assertEquals(AmorLineStatuses.PENDING, cancelled.getStatus());
    assertTrue(jejak.isReversed());
  }

  @Test
  void reversePenyelesaianTanpaJejak_ditolak() {
    TransaksiInventaris header = inventarisSelesai();
    stubInventaris(header, List.of(invLine(12L, AmorLineStatuses.CANCELLED)));
    stubSettleJournals();

    String alasan =
        service.alasanTidakDapatDiundo(TransaksiReversal.SRC_INVENTARIS_SETTLE, INV_ID);

    assertEquals(
        TransaksiInventarisBddReversalKomplemenService.MSG_JEJAK_SETTLE_HILANG, alasan);
    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.undo(TransaksiReversal.SRC_INVENTARIS_SETTLE, INV_ID));
    assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    assertEquals(TransaksiAmorStatuses.SELESAI, header.getStatus());
  }

  @Test
  void reversePenyelesaianSetelahEod_ditolak() {
    TransaksiInventaris header = inventarisSelesai();
    stubInventaris(header, List.of(invLine(12L, AmorLineStatuses.CANCELLED)));
    stubSettleJournals();
    when(penyelesaianJejakRepository.findFirstByTransaksiInventarisIdAndReversedFalseOrderByIdDesc(
            INV_ID))
        .thenReturn(Optional.of(jejakSettle("12")));
    when(eodRunRepository.existsByBusinessDateAndStatus(HARI_INI, EodRun.STATUS_SUCCESS))
        .thenReturn(true);

    String alasan =
        service.alasanTidakDapatDiundo(TransaksiReversal.SRC_INVENTARIS_SETTLE, INV_ID);

    assertEquals(TransaksiInventarisBddReversalKomplemenService.MSG_EOD_SETELAH_SETTLE, alasan);
  }

  @Test
  void reversePengadaanBdd_headerReversed_jadwalTidakPending() {
    TransaksiBdd header = bddAktif();
    TransaksiBddAmorLine pending = bddLine(51L, AmorLineStatuses.PENDING);
    stubBdd(header, List.of(pending));
    stubPair1Bdd();

    assertNull(service.alasanTidakDapatDiundo(TransaksiReversal.SRC_TRANSAKSI_BDD, BDD_ID));
    service.undo(TransaksiReversal.SRC_TRANSAKSI_BDD, BDD_ID);

    assertEquals(TransaksiAmorStatuses.REVERSED, header.getStatus());
    assertEquals(AmorLineStatuses.CANCELLED, pending.getStatus());
  }

  @Test
  void pengadaanBddSudahAmortisasiEod_ditolak() {
    TransaksiBdd header = bddAktif();
    stubBdd(header, List.of(bddLine(51L, AmorLineStatuses.POSTED)));

    String alasan = service.alasanTidakDapatDiundo(TransaksiReversal.SRC_TRANSAKSI_BDD, BDD_ID);

    assertEquals(TransaksiInventarisBddReversalKomplemenService.MSG_EOD_AMORT, alasan);
  }

  private void stubInventaris(TransaksiInventaris header, List<TransaksiInventarisAmorLine> lines) {
    when(inventarisRepository.findById(INV_ID)).thenReturn(Optional.of(header));
    when(inventarisRepository.findByNomorInventaris("INV00021")).thenReturn(Optional.of(header));
    when(inventarisAmorLineRepository.findByTransaksiInventarisIdOrderByNoBulanAsc(INV_ID))
        .thenReturn(lines);
  }

  private void stubBdd(TransaksiBdd header, List<TransaksiBddAmorLine> lines) {
    when(bddRepository.findById(BDD_ID)).thenReturn(Optional.of(header));
    when(bddAmorLineRepository.findByTransaksiBddIdOrderByNoBulanAsc(BDD_ID)).thenReturn(lines);
  }

  private void stubPair1Inventaris() {
    JournalEntry journal = journal(200L, JournalEventTypes.SRC_TRANSAKSI_INVENTARIS, INV_ID);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_INVENTARIS, INV_ID))
        .thenReturn(List.of(journal));
  }

  private void stubPair1Bdd() {
    JournalEntry journal = journal(210L, JournalEventTypes.SRC_TRANSAKSI_BDD, BDD_ID);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_BDD, BDD_ID))
        .thenReturn(List.of(journal));
  }

  private void stubSettleJournals() {
    JournalEntry pair2 = journal(301L, JournalEventTypes.SRC_INVENTARIS_SETTLE_PAIR2, INV_ID);
    JournalEntry special = journal(302L, JournalEventTypes.SRC_INVENTARIS_SETTLE, INV_ID);
    when(journalEntryRepository.findById(301L)).thenReturn(Optional.of(pair2));
    when(journalEntryRepository.findById(302L)).thenReturn(Optional.of(special));
  }

  private TransaksiInventaris inventarisAktif() {
    TransaksiInventaris h = new TransaksiInventaris();
    setId(h, INV_ID);
    h.setNomorInventaris("INV00021");
    h.setUserTransaksiId(USER_ID);
    h.setNominal(new BigDecimal("100000.00"));
    h.setTanggalSet(HARI_INI);
    h.setStatus(TransaksiAmorStatuses.AKTIF);
    return h;
  }

  private TransaksiInventaris inventarisSelesai() {
    TransaksiInventaris h = inventarisAktif();
    h.setStatus(TransaksiAmorStatuses.SELESAI);
    h.setTanggalPenyelesaian(HARI_INI);
    h.setUserPenyelesaianId(USER_ID);
    h.setSettlePair2JournalEntryId(301L);
    h.setSettleSpecialJournalEntryId(302L);
    return h;
  }

  private TransaksiBdd bddAktif() {
    TransaksiBdd h = new TransaksiBdd();
    setId(h, BDD_ID);
    h.setUserTransaksiId(USER_ID);
    h.setNominal(new BigDecimal("50000.00"));
    h.setTanggalSet(HARI_INI);
    h.setStatus(TransaksiAmorStatuses.AKTIF);
    return h;
  }

  private TransaksiInventarisAmorLine invLine(long id, String status) {
    TransaksiInventarisAmorLine line = new TransaksiInventarisAmorLine();
    setId(line, id);
    line.setTransaksiInventarisId(INV_ID);
    line.setNoBulan((int) (id - 10));
    line.setTglJatuhTempo(HARI_INI.plusMonths(1));
    line.setNominal(new BigDecimal("10000.00"));
    line.setStatus(status);
    return line;
  }

  private TransaksiBddAmorLine bddLine(long id, String status) {
    TransaksiBddAmorLine line = new TransaksiBddAmorLine();
    setId(line, id);
    line.setTransaksiBddId(BDD_ID);
    line.setNoBulan(1);
    line.setTglJatuhTempo(HARI_INI.plusMonths(1));
    line.setNominal(new BigDecimal("50000.00"));
    line.setStatus(status);
    return line;
  }

  private InventarisPenyelesaianJejak jejakSettle(String cancelledIds) {
    InventarisPenyelesaianJejak jejak = new InventarisPenyelesaianJejak();
    setId(jejak, 9L);
    jejak.setTransaksiInventarisId(INV_ID);
    jejak.setUserId(USER_ID);
    jejak.setTanggal(HARI_INI);
    jejak.setCancelledLineIds(cancelledIds);
    jejak.setSettlePair2JournalEntryId(301L);
    jejak.setSettleSpecialJournalEntryId(302L);
    jejak.setReversed(false);
    return jejak;
  }

  private static JournalEntry journal(long id, String sourceType, long sourceId) {
    JournalEntry entry = new JournalEntry();
    setId(entry, id);
    entry.setSourceType(sourceType);
    entry.setSourceId(sourceId);
    entry.setBusinessDate(HARI_INI);
    entry.setCreatedByUserId(USER_ID);
    return entry;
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
