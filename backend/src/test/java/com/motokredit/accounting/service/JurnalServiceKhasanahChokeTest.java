package com.motokredit.accounting.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.GlBalanceRepository;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.pembukuan.rincianaba.repo.RincianAbaRepository;
import com.motokredit.pembukuan.rincianaba.service.RincianAbaService;
import com.motokredit.transaksi.domain.TransaksiReversal;
import com.motokredit.transaksi.repo.TransaksiReversalRepository;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class JurnalServiceKhasanahChokeTest {

  private static final Long KHASANAH_ID = 15L;
  private static final Long TELLER_ID = 38L;
  private static final Long LAIN_ID = 99L;

  private final Map<Long, ChartOfAccount> coas = new HashMap<>();
  private final Map<Long, TransaksiReversal> reversals = new HashMap<>();
  private JurnalService service;

  @BeforeEach
  void setUp() {
    coas.clear();
    reversals.clear();
    ChartOfAccount khasanah = leaf(KHASANAH_ID, "111101");
    khasanah.setKhasanah(true);
    coas.put(KHASANAH_ID, khasanah);
    coas.put(TELLER_ID, leaf(TELLER_ID, "112101"));
    coas.put(LAIN_ID, leaf(LAIN_ID, "411101"));

    ChartOfAccountRepository coaRepo =
        proxy(
            ChartOfAccountRepository.class,
            (p, method, args) -> {
              if ("findById".equals(method.getName())) {
                return Optional.ofNullable(coas.get((Long) args[0]));
              }
              if ("save".equals(method.getName()) || "saveAndFlush".equals(method.getName())) {
                ChartOfAccount c = (ChartOfAccount) args[0];
                coas.put(c.getId(), c);
                return c;
              }
              return defaultValue(method);
            });
    JournalLineRepository journalRepo =
        proxy(
            JournalLineRepository.class,
            (p, method, args) -> {
              if ("save".equals(method.getName())) {
                return args[0];
              }
              return defaultValue(method);
            });
    CoaService coaService = new CoaService(coaRepo, journalRepo, null);

    JournalEntryRepository entryRepo =
        proxy(
            JournalEntryRepository.class,
            (p, method, args) -> {
              if ("save".equals(method.getName())) {
                JournalEntry e = (JournalEntry) args[0];
                setId(e, 1L);
                return e;
              }
              return defaultValue(method);
            });
    GlBalanceRepository glRepo =
        proxy(
            GlBalanceRepository.class,
            (p, method, args) -> {
              if ("findById".equals(method.getName())) {
                return Optional.empty();
              }
              if ("save".equals(method.getName())) {
                return args[0];
              }
              return defaultValue(method);
            });
    TransaksiReversalRepository reversalRepo =
        proxy(
            TransaksiReversalRepository.class,
            (p, method, args) -> {
              if ("findById".equals(method.getName())) {
                return Optional.ofNullable(reversals.get((Long) args[0]));
              }
              return defaultValue(method);
            });
    RincianAbaRepository abaRepo =
        proxy(RincianAbaRepository.class, (p, method, args) -> defaultValue(method));
    RincianAbaService rincianAbaService =
        new RincianAbaService(abaRepo, null, null, null, null, null, null, null, null, null);

    service =
        new JurnalService(
            entryRepo, journalRepo, glRepo, coaService, rincianAbaService, null, reversalRepo);
  }

  @Test
  void kasKasanahBolehMenjurnalLeafKhasanah() {
    JournalEntry saved =
        service.postPair(
            LocalDate.of(2026, 12, 20),
            JournalEventTypes.TRANSAKSI_KAS_KASANAH,
            "Pengembalian Kas Kasanah",
            "setor",
            KHASANAH_ID,
            TELLER_ID,
            new BigDecimal("2000"),
            JournalEventTypes.SRC_TRANSAKSI_KAS_KASANAH,
            7L,
            null,
            null,
            1L,
            null,
            false,
            "001");
    assertNotNull(saved);
    assertEquals(JournalEventTypes.TRANSAKSI_KAS_KASANAH, saved.getEventType());
  }

  @Test
  void jurnalNonKasKasanahKeLeafKhasanahDitolak() {
    ApiException pair =
        assertThrows(
            ApiException.class,
            () ->
                service.postPair(
                    LocalDate.of(2026, 12, 20),
                    JournalEventTypes.TRANSAKSI_INCOME,
                    "Pendapatan",
                    "x",
                    TELLER_ID,
                    KHASANAH_ID,
                    new BigDecimal("2000"),
                    JournalEventTypes.SRC_TRANSAKSI_INCOME,
                    3L,
                    null,
                    null,
                    1L,
                    null,
                    false,
                    "001"));
    assertEquals(HttpStatus.BAD_REQUEST, pair.getStatus());
    assertEquals(JurnalService.MSG_KHASANAH_HANYA_KAS_KASANAH, pair.getMessage());

    ApiException multi =
        assertThrows(
            ApiException.class,
            () ->
                service.postMulti(
                    LocalDate.of(2026, 12, 20),
                    JournalEventTypes.TRANSAKSI_LEDGER_LOKAL,
                    "Ledger Lokal",
                    null,
                    List.of(
                        new JurnalService.MultiLineSpec(
                            KHASANAH_ID,
                            JournalLine.SIDE_DEBET,
                            new BigDecimal("2000"),
                            "Ledger Lokal",
                            null,
                            "001"),
                        new JurnalService.MultiLineSpec(
                            LAIN_ID,
                            JournalLine.SIDE_KREDIT,
                            new BigDecimal("2000"),
                            "Ledger Lokal",
                            null,
                            "001")),
                    JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL,
                    4L,
                    null,
                    null,
                    1L,
                    null,
                    false,
                    "001"));
    assertEquals(JurnalService.MSG_KHASANAH_HANYA_KAS_KASANAH, multi.getMessage());
  }

  @Test
  void reversalKasKasanahLolosChoke() {
    TransaksiReversal rev = new TransaksiReversal();
    rev.setSourceTable(TransaksiReversal.SRC_KAS_KASANAH);
    reversals.put(9L, rev);

    JournalEntry saved =
        service.postMulti(
            LocalDate.of(2026, 12, 20),
            JournalEventTypes.TRANSAKSI_REVERSAL,
            "Reversal — Pengembalian Kas Kasanah",
            "salah input",
            List.of(
                new JurnalService.MultiLineSpec(
                    TELLER_ID,
                    JournalLine.SIDE_DEBET,
                    new BigDecimal("2000"),
                    "Reversal",
                    null,
                    "001"),
                new JurnalService.MultiLineSpec(
                    KHASANAH_ID,
                    JournalLine.SIDE_KREDIT,
                    new BigDecimal("2000"),
                    "Reversal",
                    null,
                    "001")),
            JournalEventTypes.SRC_TRANSAKSI_REVERSAL,
            9L,
            null,
            null,
            1L,
            null,
            false,
            "001");
    assertNotNull(saved);
    assertEquals(JournalEventTypes.TRANSAKSI_REVERSAL, saved.getEventType());
  }

  @Test
  void reversalBukanKasKasanahKeLeafKhasanahDitolak() {
    TransaksiReversal rev = new TransaksiReversal();
    rev.setSourceTable(TransaksiReversal.SRC_LEDGER_LOKAL);
    reversals.put(11L, rev);

    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.postMulti(
                    LocalDate.of(2026, 12, 20),
                    JournalEventTypes.TRANSAKSI_REVERSAL,
                    "Reversal — Ledger Lokal",
                    "x",
                    List.of(
                        new JurnalService.MultiLineSpec(
                            KHASANAH_ID,
                            JournalLine.SIDE_DEBET,
                            new BigDecimal("2000"),
                            "Reversal",
                            null,
                            "001"),
                        new JurnalService.MultiLineSpec(
                            LAIN_ID,
                            JournalLine.SIDE_KREDIT,
                            new BigDecimal("2000"),
                            "Reversal",
                            null,
                            "001")),
                    JournalEventTypes.SRC_TRANSAKSI_REVERSAL,
                    11L,
                    null,
                    null,
                    1L,
                    null,
                    false,
                    "001"));
    assertEquals(JurnalService.MSG_KHASANAH_HANYA_KAS_KASANAH, ex.getMessage());
  }

  private static ChartOfAccount leaf(Long id, String kode) {
    ChartOfAccount c = new ChartOfAccount();
    setId(c, id);
    c.setKode(kode);
    c.setNama(kode);
    c.setLevel((short) 5);
    c.setAktif(true);
    return c;
  }

  private static void setId(Object target, Long id) {
    try {
      Field f = target.getClass().getDeclaredField("id");
      f.setAccessible(true);
      f.set(target, id);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
    return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler);
  }

  private static Object defaultValue(Method method) {
    Class<?> rt = method.getReturnType();
    if (rt == boolean.class) {
      return false;
    }
    if (rt == Optional.class) {
      return Optional.empty();
    }
    if (rt == List.class) {
      return List.of();
    }
    return null;
  }
}
