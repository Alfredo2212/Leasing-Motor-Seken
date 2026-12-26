package com.motokredit.accounting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.accounting.service.JurnalService.MultiLineSpec;
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.repo.MasterCabangRepository;
import com.motokredit.cabang.service.CabangJurnalTagProbe;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.cabang.service.RakGateService;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/** PHASE 13.1 — same/lintas Setoran + mirror Penarikan (Cabang §13.1–§13.2). */
class CabangTrxJurnalServiceTest {

  private final Map<String, MasterCabang> cabang = new HashMap<>();
  private final Map<String, ChartOfAccount> rakAktiva = new HashMap<>();
  private final Map<String, ChartOfAccount> rakPassiva = new HashMap<>();
  private CabangTrxJurnalService service;

  @BeforeEach
  void setUp() {
    cabang.clear();
    rakAktiva.clear();
    rakPassiva.clear();
    cabang.put("001", new MasterCabang("001", "Pusat", true));
    cabang.put("002", new MasterCabang("002", "Cabang Satu", true));
    rakAktiva.put("001", leaf(101L, "109901"));
    rakPassiva.put("001", leaf(201L, "209901"));
    rakAktiva.put("002", leaf(102L, "109902"));
    rakPassiva.put("002", leaf(202L, "209902"));

    MasterCabangRepository cabangRepo =
        proxy(
            MasterCabangRepository.class,
            (proxy, method, args) -> {
              if ("findById".equals(method.getName())) {
                return Optional.ofNullable(cabang.get(args[0]));
              }
              if ("findAllByOrderByKodeCabangAsc".equals(method.getName())) {
                return cabang.values().stream()
                    .sorted((a, b) -> a.getKodeCabang().compareTo(b.getKodeCabang()))
                    .toList();
              }
              return defaultValue(method);
            });

    ChartOfAccountRepository coaRepo =
        proxy(
            ChartOfAccountRepository.class,
            (proxy, method, args) -> {
              if ("findFirstByRakTrueAndRakKodeCabangAndAktifTrueAndKodeStartingWith"
                  .equals(method.getName())) {
                String kode = (String) args[0];
                String sisi = (String) args[1];
                ChartOfAccount hit =
                    "1".equals(sisi) ? rakAktiva.get(kode) : rakPassiva.get(kode);
                return Optional.ofNullable(hit);
              }
              return defaultValue(method);
            });

    MasterCabangService masterCabang =
        new MasterCabangService(cabangRepo, new CabangJurnalTagProbe());
    RakGateService rakGate = new RakGateService(cabangRepo, coaRepo);
    // Constructor tes tanpa gate — post* tidak dipanggil di suite ini.
    JurnalService jurnal = new JurnalService(null, null, null, null, null);
    service = new CabangTrxJurnalService(jurnal, masterCabang, rakGate);
  }

  @Test
  void setoranSameOfficeDuaBarisTanpaRak() {
    List<MultiLineSpec> lines =
        service.buildSetoranLines(
            "001", "001", 10L, 20L, new BigDecimal("100000"), "ket", "user");
    assertEquals(2, lines.size());
    assertLine(lines.get(0), 10L, JournalLine.SIDE_DEBET, "001", "100000");
    assertLine(lines.get(1), 20L, JournalLine.SIDE_KREDIT, "001", "100000");
  }

  @Test
  void setoranLintasEmpatBarisDenganRakKonvensi() {
    List<MultiLineSpec> lines =
        service.buildSetoranLines(
            "001", "002", 10L, 20L, new BigDecimal("50000"), "ket", "user");
    assertEquals(4, lines.size());
    // Dr kas @001, Cr RAK passiva 002 (lawan), Dr RAK aktiva 001 (lawan), Cr titipan @002
    assertLine(lines.get(0), 10L, JournalLine.SIDE_DEBET, "001", "50000");
    assertLine(lines.get(1), 202L, JournalLine.SIDE_KREDIT, "001", "50000");
    assertLine(lines.get(2), 101L, JournalLine.SIDE_DEBET, "002", "50000");
    assertLine(lines.get(3), 20L, JournalLine.SIDE_KREDIT, "002", "50000");
  }

  @Test
  void setoranCabangNorekNonaktifDitolak() {
    cabang.put("002", new MasterCabang("002", "Cabang Satu", false));
    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.buildSetoranLines(
                    "001", "002", 10L, 20L, new BigDecimal("1000"), "ket", null));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("nonaktif"));
    assertTrue(ex.getMessage().contains("002"));
  }

  @Test
  void penarikanLintasMirrorSetoran() {
    List<MultiLineSpec> lines =
        service.buildPenarikanLines(
            "001", "002", 10L, 20L, new BigDecimal("50000"), "ket", "user");
    assertEquals(4, lines.size());
    // Dr titipan @002, Cr RAK passiva 001 (lawan), Dr RAK aktiva 002 (lawan), Cr kas @001
    assertLine(lines.get(0), 20L, JournalLine.SIDE_DEBET, "002", "50000");
    assertLine(lines.get(1), 201L, JournalLine.SIDE_KREDIT, "002", "50000");
    assertLine(lines.get(2), 102L, JournalLine.SIDE_DEBET, "001", "50000");
    assertLine(lines.get(3), 10L, JournalLine.SIDE_KREDIT, "001", "50000");
  }

  @Test
  void pemindahbukuanSameOfficeDuaBarisTagSumberTujuanSaja() {
    List<MultiLineSpec> lines =
        service.buildPemindahbukuanLines(
            "001", "001", 20L, new BigDecimal("10000"), "ket", null);
    assertEquals(2, lines.size());
    assertLine(lines.get(0), 20L, JournalLine.SIDE_DEBET, "001", "10000");
    assertLine(lines.get(1), 20L, JournalLine.SIDE_KREDIT, "001", "10000");
  }

  @Test
  void pemindahbukuanLintasTanpaTagHomeTeller() {
    cabang.put("003", new MasterCabang("003", "Cabang Dua", true));
    rakAktiva.put("003", leaf(103L, "109903"));
    rakPassiva.put("003", leaf(203L, "209903"));
    List<MultiLineSpec> lines =
        service.buildPemindahbukuanLines(
            "002", "003", 20L, new BigDecimal("25000"), "ket", null);
    assertEquals(4, lines.size());
    // Dr titipan @002, Cr RAK passiva 003 (lawan), Dr RAK aktiva 002 (lawan), Cr titipan @003
    assertLine(lines.get(0), 20L, JournalLine.SIDE_DEBET, "002", "25000");
    assertLine(lines.get(1), 203L, JournalLine.SIDE_KREDIT, "002", "25000");
    assertLine(lines.get(2), 102L, JournalLine.SIDE_DEBET, "003", "25000");
    assertLine(lines.get(3), 20L, JournalLine.SIDE_KREDIT, "003", "25000");
  }

  @Test
  void pendapatanLintasUangHomeVsPendCabang() {
    List<MultiLineSpec> lines =
        service.buildPendapatanLines(
            "002", "001", 10L, 30L, new BigDecimal("40000"), "ket", null);
    assertEquals(4, lines.size());
    assertLine(lines.get(0), 10L, JournalLine.SIDE_DEBET, "002", "40000");
    assertLine(lines.get(1), 201L, JournalLine.SIDE_KREDIT, "002", "40000");
    assertLine(lines.get(2), 102L, JournalLine.SIDE_DEBET, "001", "40000");
    assertLine(lines.get(3), 30L, JournalLine.SIDE_KREDIT, "001", "40000");
  }

  @Test
  void ledgerLokalSameCabangTanpaRakAuto() {
    List<MultiLineSpec> user =
        List.of(
            spec(10L, JournalLine.SIDE_DEBET, new BigDecimal("100"), "ket", "user", "001"),
            spec(20L, JournalLine.SIDE_KREDIT, new BigDecimal("100"), "ket", "user", "001"));
    List<MultiLineSpec> lines = service.augmentWithNetRakPerCabang(user);
    assertEquals(2, lines.size());
    assertLine(lines.get(0), 10L, JournalLine.SIDE_DEBET, "001", "100");
    assertLine(lines.get(1), 20L, JournalLine.SIDE_KREDIT, "001", "100");
  }

  @Test
  void ledgerLokalDuaCabangNetRak() {
    // BNI @001 → BCA @002: blok Dr–Cr per cabang (konsolidasi mudah dibaca)
    List<MultiLineSpec> user =
        List.of(
            spec(10L, JournalLine.SIDE_DEBET, new BigDecimal("100"), "ket", "user", "001"),
            spec(20L, JournalLine.SIDE_KREDIT, new BigDecimal("100"), "ket", "user", "002"));
    List<MultiLineSpec> lines = service.augmentWithNetRakPerCabang(user);
    assertEquals(4, lines.size());
    // Dr BNI @001, Cr RAK passiva 002 (lawan), Dr RAK aktiva 001 (lawan), Cr BCA @002
    assertLine(lines.get(0), 10L, JournalLine.SIDE_DEBET, "001", "100");
    assertLine(lines.get(1), 202L, JournalLine.SIDE_KREDIT, "001", "100");
    assertLine(lines.get(2), 101L, JournalLine.SIDE_DEBET, "002", "100");
    assertLine(lines.get(3), 20L, JournalLine.SIDE_KREDIT, "002", "100");
    BigDecimal rakDr =
        lines.stream()
            .filter(l -> JournalLine.SIDE_DEBET.equals(l.side()) && l.coaId() >= 100L && l.coaId() < 200L)
            .map(MultiLineSpec::nominal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    BigDecimal rakCr =
        lines.stream()
            .filter(
                l ->
                    JournalLine.SIDE_KREDIT.equals(l.side()) && l.coaId() >= 200L && l.coaId() < 300L)
            .map(MultiLineSpec::nominal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    assertEquals(0, rakDr.compareTo(rakCr));
    assertEquals(0, new BigDecimal("100").compareTo(rakDr));
  }

  @Test
  void ledgerLokalMmBlokPerCabangUrutanKemunculan() {
    cabang.put("003", new MasterCabang("003", "Cabang Dua", true));
    rakAktiva.put("003", leaf(103L, "109903"));
    rakPassiva.put("003", leaf(203L, "209903"));
    // Dr 001 + Dr 002 + Cr 003 — RAK sisip di dalam blok cabang, bukan append ekor
    List<MultiLineSpec> user =
        List.of(
            spec(10L, JournalLine.SIDE_DEBET, new BigDecimal("40"), "ket", null, "001"),
            spec(11L, JournalLine.SIDE_DEBET, new BigDecimal("60"), "ket", null, "002"),
            spec(20L, JournalLine.SIDE_KREDIT, new BigDecimal("100"), "ket", null, "003"));
    List<MultiLineSpec> lines = service.augmentWithNetRakPerCabang(user);
    assertEquals(7, lines.size());
    assertLine(lines.get(0), 10L, JournalLine.SIDE_DEBET, "001", "40");
    assertLine(lines.get(1), 203L, JournalLine.SIDE_KREDIT, "001", "40");
    assertLine(lines.get(2), 11L, JournalLine.SIDE_DEBET, "002", "60");
    assertLine(lines.get(3), 203L, JournalLine.SIDE_KREDIT, "002", "60");
    assertLine(lines.get(4), 101L, JournalLine.SIDE_DEBET, "003", "40");
    assertLine(lines.get(5), 102L, JournalLine.SIDE_DEBET, "003", "60");
    assertLine(lines.get(6), 20L, JournalLine.SIDE_KREDIT, "003", "100");
  }

  private static MultiLineSpec spec(
      Long coaId,
      String side,
      BigDecimal nominal,
      String ketSys,
      String ketUser,
      String tag) {
    return new MultiLineSpec(coaId, side, nominal, ketSys, ketUser, tag);
  }

  @Test
  void reversalMirrorFlipsSidePreservesKodeCabang() {
    List<MultiLineSpec> original =
        List.of(
            spec(10L, JournalLine.SIDE_DEBET, new BigDecimal("100"), "asal", "user", "001"),
            spec(201L, JournalLine.SIDE_KREDIT, new BigDecimal("100"), "asal", "user", "001"),
            spec(102L, JournalLine.SIDE_DEBET, new BigDecimal("100"), "asal", "user", "002"),
            spec(20L, JournalLine.SIDE_KREDIT, new BigDecimal("100"), "asal", "user", "002"));
    List<MultiLineSpec> mirror =
        service.buildReversalMirrorLines(original, "Reversal setoran", "alasan");
    assertEquals(4, mirror.size());
    assertLine(mirror.get(0), 10L, JournalLine.SIDE_KREDIT, "001", "100");
    assertLine(mirror.get(1), 201L, JournalLine.SIDE_DEBET, "001", "100");
    assertLine(mirror.get(2), 102L, JournalLine.SIDE_KREDIT, "002", "100");
    assertLine(mirror.get(3), 20L, JournalLine.SIDE_DEBET, "002", "100");
  }

  @Test
  void biayaLintasMirrorPendapatan() {
    List<MultiLineSpec> lines =
        service.buildBiayaLines(
            "002", "001", 10L, 40L, new BigDecimal("40000"), "ket", null);
    assertEquals(4, lines.size());
    assertLine(lines.get(0), 40L, JournalLine.SIDE_DEBET, "001", "40000");
    assertLine(lines.get(1), 202L, JournalLine.SIDE_KREDIT, "001", "40000");
    assertLine(lines.get(2), 101L, JournalLine.SIDE_DEBET, "002", "40000");
    assertLine(lines.get(3), 10L, JournalLine.SIDE_KREDIT, "002", "40000");
  }

  private static void assertLine(
      MultiLineSpec line, Long coaId, String side, String tag, String nominal) {
    assertEquals(coaId, line.coaId());
    assertEquals(side, line.side());
    assertEquals(tag, line.kodeCabang());
    assertEquals(0, line.nominal().compareTo(new BigDecimal(nominal)));
  }

  private static ChartOfAccount leaf(Long id, String kode) {
    ChartOfAccount c = new ChartOfAccount();
    try {
      var f = ChartOfAccount.class.getDeclaredField("id");
      f.setAccessible(true);
      f.set(c, id);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
    c.setKode(kode);
    c.setLevel((short) 5);
    c.setAktif(true);
    c.setRak(true);
    return c;
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
    return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler);
  }

  private static Object defaultValue(Method method) {
    Class<?> rt = method.getReturnType();
    if (rt == void.class) {
      return null;
    }
    if (rt == boolean.class) {
      return false;
    }
    if (rt.isPrimitive()) {
      return 0;
    }
    return null;
  }
}
