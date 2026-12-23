package com.motokredit.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.agunan.domain.Agunan;
import com.motokredit.agunan.domain.AgunanFoto;
import com.motokredit.agunan.domain.AgunanStatus;
import com.motokredit.agunan.repo.AgunanFotoRepository;
import com.motokredit.agunan.repo.AgunanRepository;
import com.motokredit.agunan.service.AgunanFileStorageService;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.repo.AgunanEodSnapshotRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.pembukuan.persediaan.domain.PersediaanConvertJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanMutasiJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanPengkinianJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.PersediaanConvertJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.PersediaanMutasiJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.PersediaanPengkinianJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalLineRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalRepository;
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
class TransaksiPersediaanReversalKomplemenServiceTest {

  private static final long UNIT_ID = 12L;
  private static final long USER_ID = 4L;
  private static final LocalDate HARI_INI = LocalDate.of(2026, 12, 22);
  private static final Instant WAKTU_AWAL = Instant.parse("2026-12-22T03:00:00Z");

  @Mock private TransaksiPersediaanRepository persediaanRepository;
  @Mock private PersediaanPengkinianJejakRepository pengkinianRepository;
  @Mock private PersediaanMutasiJejakRepository mutasiRepository;
  @Mock private PersediaanConvertJejakRepository convertRepository;
  @Mock private JournalEntryRepository journalEntryRepository;
  @Mock private JournalLineRepository journalLineRepository;
  @Mock private OtorisasiRequestRepository otorisasiRequestRepository;
  @Mock private TransaksiLedgerLokalLineRepository ledgerLineRepository;
  @Mock private TransaksiLedgerLokalRepository ledgerRepository;
  @Mock private PersediaanJualMenungguQuery jualMenungguQuery;
  @Mock private AgunanRepository agunanRepository;
  @Mock private AgunanFotoRepository agunanFotoRepository;
  @Mock private AgunanFileStorageService agunanFileStorage;
  @Mock private AgunanEodSnapshotRepository agunanEodSnapshotRepository;
  @Mock private LoanContractRepository loanContractRepository;
  @Mock private ContractBalanceRepository balanceRepository;
  @Mock private TransaksiReversalTurunanService turunanService;
  @Mock private SystemDateService systemDateService;

  private TransaksiPersediaanReversalKomplemenService service;

  @BeforeEach
  void setUp() {
    service =
        new TransaksiPersediaanReversalKomplemenService(
            persediaanRepository,
            pengkinianRepository,
            mutasiRepository,
            convertRepository,
            journalEntryRepository,
            journalLineRepository,
            otorisasiRequestRepository,
            ledgerLineRepository,
            ledgerRepository,
            jualMenungguQuery,
            agunanRepository,
            agunanFotoRepository,
            agunanFileStorage,
            agunanEodSnapshotRepository,
            loanContractRepository,
            balanceRepository,
            turunanService,
            systemDateService,
            new ObjectMapper());
    when(systemDateService.current()).thenReturn(HARI_INI);
    when(pengkinianRepository.findByPersediaanIdOrderByIdAsc(UNIT_ID)).thenReturn(List.of());
    when(mutasiRepository.findByPersediaanIdOrderByIdAsc(UNIT_ID)).thenReturn(List.of());
    when(convertRepository.findByPersediaanIdOrderByIdDesc(UNIT_ID)).thenReturn(List.of());
    when(ledgerLineRepository.findByPersediaanId(UNIT_ID)).thenReturn(List.of());
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(any(), anyLong()))
        .thenReturn(List.of());
    when(persediaanRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(pengkinianRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(mutasiRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    when(convertRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
  }

  @Test
  void reversePengadaan_unitJadiReversedDanBukanAktif() {
    TransaksiPersediaan unit = unitAktif();
    stubUnit(unit);
    stubCreateJournal();

    assertNull(service.alasanTidakDapatDiundo(TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN, UNIT_ID));
    service.undo(TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN, UNIT_ID);

    assertEquals(PersediaanStatus.REVERSED, unit.getStatus());
  }

  @Test
  void pengadaanLaluJual_reversePengadaanDitolak() {
    TransaksiPersediaan unit = unitAktif();
    unit.setStatus(PersediaanStatus.TERJUAL);
    stubUnit(unit);

    String alasan = service.alasanTidakDapatDiundo(TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN, UNIT_ID);

    assertTrue(alasan.contains("Jual kendaraan via Ledger"));
  }

  @Test
  void pengadaanLaluConvert_reversePengadaanDitolak() {
    TransaksiPersediaan unit = unitAktif();
    unit.setStatus(PersediaanStatus.DIPINDAHKAN_AGUNAN);
    stubUnit(unit);

    String alasan = service.alasanTidakDapatDiundo(TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN, UNIT_ID);

    assertTrue(alasan.contains("Convert persediaan ke agunan"));
  }

  @Test
  void pengadaanLaluAdjust_reversePengadaanDitolak() {
    stubUnit(unitAktif());
    PersediaanPengkinianJejak jejak = pengkinian(21L, 301L, false);
    when(pengkinianRepository.findByPersediaanIdOrderByIdAsc(UNIT_ID)).thenReturn(List.of(jejak));

    String alasan = service.alasanTidakDapatDiundo(TransaksiReversal.SRC_TRANSAKSI_PERSEDIAAN, UNIT_ID);

    assertTrue(alasan.contains("Pengkinian harga"));
  }

  @Test
  void convertLaluReverse_unitAktifAgunanDihapusTitipanKembali() {
    TransaksiPersediaan unit = unitAktif();
    unit.setStatus(PersediaanStatus.DIPINDAHKAN_AGUNAN);
    stubUnit(unit);
    PersediaanConvertJejak jejak = convertJejak(31L, 88L, true);
    when(convertRepository.findById(31L)).thenReturn(Optional.of(jejak));
    Agunan agunan = agunan(88L);
    when(agunanRepository.findById(88L)).thenReturn(Optional.of(agunan));
    LoanContract loan = new LoanContract();
    setId(loan, 5L);
    loan.setStatus(LoanContractStatus.ACTIVE);
    when(loanContractRepository.findById(5L)).thenReturn(Optional.of(loan));
    ContractBalance bal = new ContractBalance();
    bal.setSaldoTitipan(new BigDecimal("1000.00"));
    when(balanceRepository.findById(5L)).thenReturn(Optional.of(bal));
    when(turunanService.alasanTitipanSetelah(5L, jejak.getCreatedAt())).thenReturn(null);
    AgunanFoto foto = new AgunanFoto();
    foto.setFilePath("agunan/88/a.jpg");
    when(agunanFotoRepository.findByAgunanIdOrderByUrutanAscIdAsc(88L)).thenReturn(List.of(foto));

    assertNull(service.alasanTidakDapatDiundo(TransaksiReversal.SRC_PERSEDIAAN_CONVERT, 31L));
    service.undo(TransaksiReversal.SRC_PERSEDIAAN_CONVERT, 31L);

    assertEquals(PersediaanStatus.AKTIF, unit.getStatus());
    assertEquals(new BigDecimal("11000.00"), bal.getSaldoTitipan());
    assertTrue(jejak.isReversed());
    verify(agunanFileStorage).deleteFotoFile("agunan/88/a.jpg");
    verify(agunanRepository).deleteById(88L);
  }

  @Test
  void convertTanpaJejakAgunan_ditolak() {
    TransaksiPersediaan unit = unitAktif();
    unit.setStatus(PersediaanStatus.DIPINDAHKAN_AGUNAN);
    stubUnit(unit);

    var src = service.resolveJenis(TransaksiReversal.JENIS_PERSEDIAAN_CONVERT, "12");
    String alasan =
        service.alasanTidakDapatDiundo(src.sourceTable(), src.sourceId());

    assertEquals(TransaksiPersediaanReversalKomplemenService.MSG_CONVERT_TANPA_JEJAK, alasan);
  }

  @Test
  void mutasiTerakhir_qtyHargaKembali_mutasiLamaDitolak() {
    TransaksiPersediaan unit = unitAktif();
    unit.setKuantitas(8);
    unit.setHarga(new BigDecimal("80.00"));
    stubUnit(unit);
    PersediaanMutasiJejak lama = mutasi(41L, 401L, 10, "100.00", 12, "130.00");
    PersediaanMutasiJejak baru = mutasi(42L, 402L, 12, "130.00", 8, "80.00");
    when(mutasiRepository.findById(41L)).thenReturn(Optional.of(lama));
    when(mutasiRepository.findById(42L)).thenReturn(Optional.of(baru));
    when(mutasiRepository.findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(UNIT_ID))
        .thenReturn(Optional.of(baru));

    assertEquals(
        TransaksiPersediaanReversalKomplemenService.MSG_MUTASI_BUKAN_TERAKHIR,
        service.alasanTidakDapatDiundo(TransaksiReversal.SRC_PERSEDIAAN_MUTASI, 41L));
    assertNull(service.alasanTidakDapatDiundo(TransaksiReversal.SRC_PERSEDIAAN_MUTASI, 42L));

    service.undo(TransaksiReversal.SRC_PERSEDIAAN_MUTASI, 42L);

    assertEquals(12, unit.getKuantitas());
    assertEquals(new BigDecimal("130.00"), unit.getHarga());
    assertTrue(baru.isReversed());
  }

  @Test
  void adjustTanpaJejakHargaLama_ditolak() {
    stubUnit(unitAktif());
    when(pengkinianRepository.findByPersediaanIdOrderByIdAsc(UNIT_ID)).thenReturn(List.of());

    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.resolveJenis(TransaksiReversal.JENIS_PERSEDIAAN_PENGKINIAN, "12"));

    assertEquals(TransaksiPersediaanReversalKomplemenService.MSG_HARGA_LAMA_HILANG, ex.getMessage());
  }

  @Test
  void adjustTerakhir_mengembalikanHargaDanField() {
    TransaksiPersediaan unit = unitAktif();
    unit.setHarga(new BigDecimal("12000.00"));
    unit.setMerk("Baru");
    stubUnit(unit);
    PersediaanPengkinianJejak jejak = pengkinian(21L, 301L, false);
    jejak.setHargaLama(new BigDecimal("10000.00"));
    jejak.setHargaBaru(new BigDecimal("12000.00"));
    jejak.setFieldSebelumJson("{\"merk\":\"Lama\"}");
    when(pengkinianRepository.findById(21L)).thenReturn(Optional.of(jejak));
    when(pengkinianRepository.findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(UNIT_ID))
        .thenReturn(Optional.of(jejak));

    assertNull(service.alasanTidakDapatDiundo(TransaksiReversal.SRC_PERSEDIAAN_ADJUST, 21L));
    service.undo(TransaksiReversal.SRC_PERSEDIAAN_ADJUST, 21L);

    assertEquals(new BigDecimal("10000.00"), unit.getHarga());
    assertEquals("Lama", unit.getMerk());
    assertTrue(jejak.isReversed());
  }

  @Test
  void adjustLaluJual_alasanMenyebutPenjualan() {
    TransaksiPersediaan unit = unitAktif();
    unit.setStatus(PersediaanStatus.TERJUAL);
    stubUnit(unit);
    PersediaanPengkinianJejak jejak = pengkinian(21L, 301L, false);
    when(pengkinianRepository.findById(21L)).thenReturn(Optional.of(jejak));

    assertEquals(
        "Tidak dapat di-reversal karena masih ada transaksi lanjutan: "
            + "Jual kendaraan via Ledger (#12). Reverse dulu transaksi lanjutan.",
        service.alasanTidakDapatDiundo(TransaksiReversal.SRC_PERSEDIAAN_ADJUST, 21L));
  }

  @Test
  void mutasiLaluPengkinian_pengkinianBisaDireverseDanHargaKembali() {
    TransaksiPersediaan unit = unitSetelahMutasiDanPengkinian();
    PersediaanMutasiJejak mutasi = stubMutasi(WAKTU_AWAL);
    PersediaanPengkinianJejak pengkinian = stubPengkinian(WAKTU_AWAL.plusSeconds(60));

    assertNull(service.alasanTidakDapatDiundo(TransaksiReversal.SRC_PERSEDIAAN_ADJUST, 21L));
    service.undo(TransaksiReversal.SRC_PERSEDIAAN_ADJUST, 21L);

    assertEquals(new BigDecimal("10000.00"), unit.getHarga());
    assertEquals(8, unit.getKuantitas());
    assertTrue(pengkinian.isReversed());
    assertFalse(mutasi.isReversed());
  }

  @Test
  void mutasiLaluPengkinian_mutasiDitolakSampaiPengkinianDireverse() {
    TransaksiPersediaan unit = unitSetelahMutasiDanPengkinian();
    PersediaanMutasiJejak mutasi = stubMutasi(WAKTU_AWAL);
    stubPengkinian(WAKTU_AWAL.plusSeconds(60));

    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.undo(TransaksiReversal.SRC_PERSEDIAAN_MUTASI, 42L));
    assertEquals(
        "Tidak dapat di-reversal karena masih ada transaksi lanjutan: "
            + "Pengkinian harga (#12). Reverse dulu transaksi lanjutan.",
        ex.getMessage());
    assertFalse(mutasi.isReversed());

    service.undo(TransaksiReversal.SRC_PERSEDIAAN_ADJUST, 21L);
    assertNull(service.alasanTidakDapatDiundo(TransaksiReversal.SRC_PERSEDIAAN_MUTASI, 42L));
    service.undo(TransaksiReversal.SRC_PERSEDIAAN_MUTASI, 42L);

    assertEquals(10, unit.getKuantitas());
    assertEquals(new BigDecimal("12500.00"), unit.getHarga());
    assertTrue(mutasi.isReversed());
  }

  @Test
  void pengkinianLaluMutasi_pengkinianDitolakSelamaMutasiHidup() {
    unitSetelahMutasiDanPengkinian();
    PersediaanMutasiJejak mutasi = stubMutasi(WAKTU_AWAL.plusSeconds(60));
    stubPengkinian(WAKTU_AWAL);

    assertEquals(
        TransaksiPersediaanReversalKomplemenService.MSG_BUKAN_TERAKHIR,
        service.alasanTidakDapatDiundo(TransaksiReversal.SRC_PERSEDIAAN_ADJUST, 21L));

    // Satu-satunya pemblokir adalah mutasi itu.
    mutasi.setReversed(true);
    assertNull(service.alasanTidakDapatDiundo(TransaksiReversal.SRC_PERSEDIAAN_ADJUST, 21L));
  }

  @Test
  void pengkinianDanMutasiWaktuSama_keduanyaDitolak() {
    unitSetelahMutasiDanPengkinian();
    stubMutasi(WAKTU_AWAL);
    stubPengkinian(WAKTU_AWAL);

    assertEquals(
        TransaksiPersediaanReversalKomplemenService.MSG_BUKAN_TERAKHIR,
        service.alasanTidakDapatDiundo(TransaksiReversal.SRC_PERSEDIAAN_ADJUST, 21L));
    assertEquals(
        TransaksiPersediaanReversalKomplemenService.MSG_MUTASI_TIDAK_PASTI,
        service.alasanTidakDapatDiundo(TransaksiReversal.SRC_PERSEDIAAN_MUTASI, 42L));
  }

  @Test
  void pengkinianTanpaJurnalSetelahMutasi_tidakMemblokirMutasi() {
    TransaksiPersediaan unit = unitSetelahMutasiDanPengkinian();
    unit.setHarga(new BigDecimal("10000.00"));
    stubMutasi(WAKTU_AWAL);
    stubPengkinian(WAKTU_AWAL.plusSeconds(60)).setJournalEntryId(null);

    assertNull(service.alasanTidakDapatDiundo(TransaksiReversal.SRC_PERSEDIAAN_MUTASI, 42L));
  }

  @Test
  void loadJurnalMutasi_hanyaJurnalPostingItu() {
    PersediaanMutasiJejak jejak = mutasi(42L, 402L, 12, "130.00", 8, "80.00");
    when(mutasiRepository.findById(42L)).thenReturn(Optional.of(jejak));
    JournalEntry journal = new JournalEntry();
    setId(journal, 402L);
    when(journalEntryRepository.findById(402L)).thenReturn(Optional.of(journal));

    List<JournalEntry> loaded =
        service.loadJournals(TransaksiReversal.SRC_PERSEDIAAN_MUTASI, 42L);

    assertEquals(1, loaded.size());
    assertEquals(402L, loaded.get(0).getId());
    verify(journalEntryRepository, never())
        .findBySourceTypeAndSourceIdOrderByIdAsc(JournalEventTypes.SRC_PERSEDIAAN_MUTASI, UNIT_ID);
  }

  private void stubUnit(TransaksiPersediaan unit) {
    when(persediaanRepository.findById(UNIT_ID)).thenReturn(Optional.of(unit));
  }

  /** Mutasi 10 → 8 unit (12.500 → 10.000), pengkinian harga 10.000 → 12.000. */
  private TransaksiPersediaan unitSetelahMutasiDanPengkinian() {
    TransaksiPersediaan unit = unitAktif();
    unit.setKuantitas(8);
    unit.setHarga(new BigDecimal("12000.00"));
    stubUnit(unit);
    return unit;
  }

  private PersediaanMutasiJejak stubMutasi(Instant createdAt) {
    PersediaanMutasiJejak row = mutasi(42L, 402L, 10, "12500.00", 8, "10000.00");
    setCreatedAt(row, createdAt);
    when(mutasiRepository.findById(42L)).thenReturn(Optional.of(row));
    when(mutasiRepository.findByPersediaanIdOrderByIdAsc(UNIT_ID)).thenReturn(List.of(row));
    when(mutasiRepository.existsByPersediaanIdAndReversedFalse(UNIT_ID))
        .thenAnswer(inv -> !row.isReversed());
    when(mutasiRepository.findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(UNIT_ID))
        .thenAnswer(inv -> row.isReversed() ? Optional.empty() : Optional.of(row));
    return row;
  }

  private PersediaanPengkinianJejak stubPengkinian(Instant createdAt) {
    PersediaanPengkinianJejak row = pengkinian(21L, 301L, false);
    setCreatedAt(row, createdAt);
    when(pengkinianRepository.findById(21L)).thenReturn(Optional.of(row));
    when(pengkinianRepository.findByPersediaanIdOrderByIdAsc(UNIT_ID)).thenReturn(List.of(row));
    when(pengkinianRepository.findFirstByPersediaanIdAndReversedFalseOrderByIdDesc(UNIT_ID))
        .thenAnswer(inv -> row.isReversed() ? Optional.empty() : Optional.of(row));
    return row;
  }

  private void stubCreateJournal() {
    JournalEntry journal = new JournalEntry();
    setId(journal, 200L);
    journal.setBusinessDate(HARI_INI);
    when(journalEntryRepository.findBySourceTypeAndSourceIdOrderByIdAsc(
            JournalEventTypes.SRC_TRANSAKSI_PERSEDIAAN, UNIT_ID))
        .thenReturn(List.of(journal));
  }

  private TransaksiPersediaan unitAktif() {
    TransaksiPersediaan unit = new TransaksiPersediaan();
    setId(unit, UNIT_ID);
    unit.setStatus(PersediaanStatus.AKTIF);
    unit.setUserTransaksiId(USER_ID);
    unit.setHarga(new BigDecimal("10000.00"));
    unit.setTanggalSet(HARI_INI);
    unit.setMerk("Lama");
    return unit;
  }

  private PersediaanPengkinianJejak pengkinian(long id, long journalId, boolean reversed) {
    PersediaanPengkinianJejak row = new PersediaanPengkinianJejak();
    setId(row, id);
    row.setPersediaanId(UNIT_ID);
    row.setJournalEntryId(journalId);
    row.setUserId(USER_ID);
    row.setTanggal(HARI_INI);
    row.setHargaLama(new BigDecimal("10000.00"));
    row.setHargaBaru(new BigDecimal("12000.00"));
    row.setFieldSebelumJson("{}");
    row.setReversed(reversed);
    return row;
  }

  private PersediaanMutasiJejak mutasi(
      long id, long journalId, int qtySebelum, String hargaSebelum, int qtySesudah, String hargaSesudah) {
    PersediaanMutasiJejak row = new PersediaanMutasiJejak();
    setId(row, id);
    row.setPersediaanId(UNIT_ID);
    row.setJournalEntryId(journalId);
    row.setUserId(USER_ID);
    row.setTanggal(HARI_INI);
    row.setQtySebelum(qtySebelum);
    row.setHargaSebelum(new BigDecimal(hargaSebelum));
    row.setQtySesudah(qtySesudah);
    row.setHargaSesudah(new BigDecimal(hargaSesudah));
    row.setHargaTotal(new BigDecimal("50.00"));
    row.setArah("JUAL");
    row.setQtyDelta(1);
    row.setReversed(false);
    return row;
  }

  private PersediaanConvertJejak convertJejak(long id, long agunanId, boolean titipan) {
    PersediaanConvertJejak row = new PersediaanConvertJejak();
    setId(row, id);
    row.setPersediaanId(UNIT_ID);
    row.setAgunanId(agunanId);
    row.setJalurTitipan(titipan);
    row.setLoanContractId(5L);
    row.setHarga(new BigDecimal("10000.00"));
    row.setJournalEntryId(501L);
    row.setUserId(USER_ID);
    row.setTanggal(HARI_INI);
    row.setReversed(false);
    setCreatedAt(row, Instant.parse("2026-12-22T03:00:00Z"));
    return row;
  }

  private Agunan agunan(long id) {
    Agunan agunan = new Agunan();
    setId(agunan, id);
    agunan.setStatus(AgunanStatus.COMPLETE);
    agunan.setLoanContractId(5L);
    setUpdatedAt(agunan, Instant.parse("2026-12-22T03:00:00Z"));
    return agunan;
  }

  private static void setId(Object target, long id) {
    set(target, "id", id);
  }

  private static void setCreatedAt(Object target, Instant value) {
    set(target, "createdAt", value);
  }

  private static void setUpdatedAt(Object target, Instant value) {
    set(target, "updatedAt", value);
  }

  private static void set(Object target, String field, Object value) {
    try {
      Field f = target.getClass().getDeclaredField(field);
      f.setAccessible(true);
      f.set(target, value);
    } catch (ReflectiveOperationException ex) {
      throw new IllegalStateException(ex);
    }
  }
}
