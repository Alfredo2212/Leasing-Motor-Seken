package com.motokredit.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.pembukuan.service.MasterPembukuanService;
import com.motokredit.master.pembukuan.web.dto.MasterPembukuanPersediaanResponse;
import com.motokredit.pembukuan.persediaan.domain.PersediaanJenis;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.pembukuan.rincianaba.domain.RincianAba;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaJenis;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaStatus;
import com.motokredit.pembukuan.rincianaba.service.RincianAbaService;
import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import com.motokredit.transaksi.domain.TransaksiLedgerLokalLine;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalLineRepository;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransaksiLedgerLokalReversalKomplemenServiceTest {

  private static final long LEDGER_ID = 15L;
  private static final long COA_STOK = 10L;
  private static final long COA_TABUNGAN = 30L;
  private static final long COA_DEPOSITO = 40L;
  private static final long UNIT_ID = 7L;
  private static final long ABA_ID = 80L;

  @Mock private TransaksiLedgerLokalLineRepository lineRepository;
  @Mock private TransaksiPersediaanRepository persediaanRepository;
  @Mock private RincianAbaService rincianAbaService;
  @Mock private MasterPembukuanService masterPembukuanService;
  @Mock private CoaService coaService;

  private final Map<Long, TransaksiPersediaan> units = new HashMap<>();
  private final Map<Long, RincianAba> abaRows = new HashMap<>();
  private TransaksiLedgerLokalReversalKomplemenService service;

  @BeforeEach
  void setUp() {
    service =
        new TransaksiLedgerLokalReversalKomplemenService(
            lineRepository, persediaanRepository, rincianAbaService, masterPembukuanService, coaService);
    lenient()
        .when(masterPembukuanService.getPersediaan())
        .thenReturn(new MasterPembukuanPersediaanResponse(100L, "P", null, null, true, false, null));
    lenient().when(coaService.collectSelfAndDescendantIds(100L)).thenReturn(Set.of(100L, COA_STOK));
    lenient()
        .when(persediaanRepository.findById(anyLong()))
        .thenAnswer(inv -> Optional.ofNullable(units.get(inv.getArgument(0))));
    lenient()
        .when(persediaanRepository.save(any(TransaksiPersediaan.class)))
        .thenAnswer(inv -> inv.getArgument(0));
    lenient()
        .when(rincianAbaService.requireById(anyLong()))
        .thenAnswer(
            inv -> {
              RincianAba row = abaRows.get(inv.getArgument(0));
              if (row == null) {
                throw new ApiException(
                    org.springframework.http.HttpStatus.CONFLICT, "Rincian ABA tidak ditemukan.");
              }
              return row;
            });
    lenient()
        .when(rincianAbaService.nonaktifkanPembukaanDariReversal(any(), any()))
        .thenAnswer(
            inv -> {
              RincianAba row = inv.getArgument(0);
              row.setStatus(RincianAbaStatus.NONAKTIF);
              row.setNominal(BigDecimal.ZERO);
              return row;
            });
    lenient()
        .when(rincianAbaService.aktifkanKembaliDariReversalPenutupan(any(), any()))
        .thenAnswer(
            inv -> {
              RincianAba row = inv.getArgument(0);
              row.setStatus(RincianAbaStatus.AKTIF);
              return row;
            });
    lenient()
        .when(rincianAbaService.nonaktifkanDepositoDariReversal(any(), any()))
        .thenAnswer(
            inv -> {
              RincianAba row = inv.getArgument(0);
              row.setStatus(RincianAbaStatus.NONAKTIF);
              return row;
            });
    lenient()
        .when(rincianAbaService.aktifkanDepositoDariReversal(any(), any()))
        .thenAnswer(
            inv -> {
              RincianAba row = inv.getArgument(0);
              row.setStatus(RincianAbaStatus.AKTIF);
              return row;
            });
    lenient()
        .when(lineRepository.findPostedLaterLinesOnCoa(anyLong(), anyLong(), any()))
        .thenReturn(List.of());
    lenient().when(rincianAbaService.findByLedgerSource(LEDGER_ID)).thenReturn(List.of());
    lenient().when(rincianAbaService.resolveDemandJenis(any())).thenReturn(null);
    lenient().when(rincianAbaService.isLeafUnderDeposito(any())).thenReturn(false);
  }

  @Test
  void ledgerTanpaKomplemen_bolehDiundo() {
    TransaksiLedgerLokal ledger = ledger(true);
    stubLines(plainLine(1, "D", 20L, "100.00"), plainLine(2, "C", 21L, "100.00"));

    assertNull(service.alasanTidakDapatDiundo(ledger));
    assertEquals(List.of(), service.undo(ledger, 4L));
  }

  @Test
  void jualKendaraan_reverseMengembalikanAktif() {
    TransaksiPersediaan unit = unit(PersediaanStatus.TERJUAL);
    units.put(UNIT_ID, unit);
    TransaksiLedgerLokal ledger = ledger(true);
    TransaksiLedgerLokalLine kredit = plainLine(2, "C", COA_STOK, "1000000.00");
    kredit.setPersediaanId(UNIT_ID);
    stubLines(plainLine(1, "D", 20L, "1000000.00"), kredit);

    service.undo(ledger, 4L);

    assertEquals(PersediaanStatus.AKTIF, unit.getStatus());
  }

  @Test
  void jualJejakTidakCukup_ditolak() {
    TransaksiLedgerLokal ledger = ledger(true);
    stubLines(plainLine(1, "D", 20L, "1000000.00"), plainLine(2, "C", COA_STOK, "1000000.00"));

    ApiException ex = assertThrows(ApiException.class, () -> service.undo(ledger, 4L));
    assertEquals(TransaksiLedgerLokalReversalKomplemenService.MSG_JEJAK_JUAL_TIDAK_CUKUP, ex.getMessage());
  }

  @Test
  void bukaTabungan_reverseMenjadiNonaktif() {
    RincianAba row = aba(ABA_ID, RincianAbaJenis.TABUNGAN, RincianAbaStatus.AKTIF, "500.00");
    abaRows.put(ABA_ID, row);
    when(rincianAbaService.resolveDemandJenis(COA_TABUNGAN)).thenReturn(RincianAbaJenis.TABUNGAN);
    TransaksiLedgerLokal ledger = ledger(true);
    TransaksiLedgerLokalLine debit = plainLine(1, "D", COA_TABUNGAN, "500.00");
    debit.setPembukaanRekening(true);
    debit.setRincianAbaId(ABA_ID);
    debit.setAbaJenis(RincianAbaJenis.TABUNGAN);
    debit.setNomorRekening("TAB-1");
    stubLines(debit, plainLine(2, "C", 20L, "500.00"));

    service.undo(ledger, 4L);

    assertEquals(RincianAbaStatus.NONAKTIF, row.getStatus());
  }

  @Test
  void tutupTabungan_reverseKembaliAktif() {
    RincianAba row = aba(ABA_ID, RincianAbaJenis.TABUNGAN, RincianAbaStatus.NONAKTIF, "0.00");
    abaRows.put(ABA_ID, row);
    when(rincianAbaService.hasAktif(COA_TABUNGAN, RincianAbaJenis.TABUNGAN)).thenReturn(false);
    TransaksiLedgerLokal ledger = ledger(true);
    TransaksiLedgerLokalLine kredit = plainLine(2, "C", COA_TABUNGAN, "500.00");
    kredit.setPenutupanRekening(true);
    kredit.setRincianAbaId(ABA_ID);
    kredit.setAbaJenis(RincianAbaJenis.TABUNGAN);
    stubLines(plainLine(1, "D", 20L, "500.00"), kredit);

    List<Long> coaTutup = service.undo(ledger, 4L);

    assertEquals(RincianAbaStatus.AKTIF, row.getStatus());
    assertEquals(List.of(COA_TABUNGAN), coaTutup);
  }

  @Test
  void penempatanDeposito_reverseMenjadiNonaktif() {
    RincianAba row = aba(ABA_ID, RincianAbaJenis.DEPOSITO, RincianAbaStatus.AKTIF, "1000.00");
    abaRows.put(ABA_ID, row);
    when(rincianAbaService.isLeafUnderDeposito(COA_DEPOSITO)).thenReturn(true);
    TransaksiLedgerLokal ledger = ledger(true);
    TransaksiLedgerLokalLine debit = plainLine(1, "D", COA_DEPOSITO, "1000.00");
    debit.setPenempatanDeposito(true);
    debit.setRincianAbaId(ABA_ID);
    debit.setAbaJenis(RincianAbaJenis.DEPOSITO);
    stubLines(debit, plainLine(2, "C", 20L, "1000.00"));

    service.undo(ledger, 4L);

    assertEquals(RincianAbaStatus.NONAKTIF, row.getStatus());
    assertEquals(new BigDecimal("1000.00"), row.getNominal());
  }

  @Test
  void pencairanDeposito_reverseKembaliAktifNominalSemula() {
    RincianAba row = aba(ABA_ID, RincianAbaJenis.DEPOSITO, RincianAbaStatus.NONAKTIF, "1000.00");
    abaRows.put(ABA_ID, row);
    TransaksiLedgerLokal ledger = ledger(true);
    TransaksiLedgerLokalLine kredit = plainLine(2, "C", COA_DEPOSITO, "1000.00");
    kredit.setPencairanDeposito(true);
    kredit.setRincianAbaId(ABA_ID);
    kredit.setAbaJenis(RincianAbaJenis.DEPOSITO);
    stubLines(plainLine(1, "D", 20L, "1000.00"), kredit);

    service.undo(ledger, 4L);

    assertEquals(RincianAbaStatus.AKTIF, row.getStatus());
    assertEquals(new BigDecimal("1000.00"), row.getNominal());
  }

  @Test
  void dataLamaJualTidakUnik_ditolak() {
    TransaksiLedgerLokal ledger = ledger(false);
    stubLines(plainLine(1, "D", 20L, "1000000.00"), plainLine(2, "C", COA_STOK, "1000000.00"));
    TransaksiPersediaan a = unit(PersediaanStatus.TERJUAL);
    TransaksiPersediaan b = unit(PersediaanStatus.TERJUAL);
    setId(b, 8L);
    when(persediaanRepository.findByJenisAndStatusAndCoaDebetIdAndHarga(
            PersediaanJenis.KENDARAAN.name(),
            PersediaanStatus.TERJUAL,
            COA_STOK,
            new BigDecimal("1000000.00")))
        .thenReturn(List.of(a, b));

    ApiException ex = assertThrows(ApiException.class, () -> service.undo(ledger, 4L));
    assertEquals(TransaksiLedgerLokalReversalKomplemenService.MSG_JEJAK_JUAL_TIDAK_CUKUP, ex.getMessage());
  }

  @Test
  void unitTidakTerjual_ditolak() {
    units.put(UNIT_ID, unit(PersediaanStatus.AKTIF));
    TransaksiLedgerLokal ledger = ledger(true);
    TransaksiLedgerLokalLine kredit = plainLine(2, "C", COA_STOK, "1000000.00");
    kredit.setPersediaanId(UNIT_ID);
    stubLines(plainLine(1, "D", 20L, "1000000.00"), kredit);

    ApiException ex = assertThrows(ApiException.class, () -> service.undo(ledger, 4L));
    assertEquals(TransaksiLedgerLokalReversalKomplemenService.MSG_UNIT_TIDAK_TERJUAL, ex.getMessage());
  }

  private void stubLines(TransaksiLedgerLokalLine... lines) {
    when(lineRepository.findByLedgerIdOrderByLineNoAsc(LEDGER_ID)).thenReturn(List.of(lines));
  }

  private static TransaksiLedgerLokal ledger(boolean jejak) {
    TransaksiLedgerLokal row = new TransaksiLedgerLokal();
    setId(row, LEDGER_ID);
    row.setKomplemenJejakTersimpan(jejak);
    row.setStatus(TransaksiLedgerLokal.STATUS_POSTED);
    return row;
  }

  private static TransaksiLedgerLokalLine plainLine(int no, String side, long coaId, String nominal) {
    TransaksiLedgerLokalLine line = new TransaksiLedgerLokalLine();
    line.setLedgerId(LEDGER_ID);
    line.setLineNo(no);
    line.setSide(side);
    line.setCoaId(coaId);
    line.setNominal(new BigDecimal(nominal));
    line.setKeterangan("ket");
    return line;
  }

  private static TransaksiPersediaan unit(String status) {
    TransaksiPersediaan unit = new TransaksiPersediaan();
    setId(unit, UNIT_ID);
    unit.setJenis(PersediaanJenis.KENDARAAN.name());
    unit.setStatus(status);
    unit.setCoaDebetId(COA_STOK);
    unit.setHarga(new BigDecimal("1000000.00"));
    return unit;
  }

  private static RincianAba aba(long id, String jenis, String status, String nominal) {
    RincianAba row = new RincianAba();
    setId(row, id);
    row.setJenis(jenis);
    row.setStatus(status);
    row.setCoaId(RincianAbaJenis.DEPOSITO.equals(jenis) ? COA_DEPOSITO : COA_TABUNGAN);
    row.setNomorRekening(RincianAbaJenis.DEPOSITO.equals(jenis) ? "DEP-1" : "TAB-1");
    row.setNominal(new BigDecimal(nominal));
    row.setSourceTxnType("TRANSAKSI_LEDGER_LOKAL");
    row.setSourceTxnId(LEDGER_ID);
    return row;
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
