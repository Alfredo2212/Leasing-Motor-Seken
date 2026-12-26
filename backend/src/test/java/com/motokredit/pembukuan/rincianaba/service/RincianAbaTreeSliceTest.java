package com.motokredit.pembukuan.rincianaba.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.transaksi.domain.MasterTransaksiGlobal;
import com.motokredit.master.transaksi.repo.MasterTransaksiGlobalRepository;
import com.motokredit.pembukuan.rincianaba.domain.RincianAba;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaJenis;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaStatus;
import com.motokredit.pembukuan.rincianaba.repo.RincianAbaRepository;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoLeafResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaDepositoTreeResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaTabunganLeafResponse;
import com.motokredit.pembukuan.rincianaba.web.dto.RincianAbaTabunganTreeResponse;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RincianAbaTreeSliceTest {

  private static final Long GIRO_PARENT = 10L;
  private static final Long GIRO_BCA = 11L;
  private static final Long GIRO_BNI = 12L;
  private static final Long DEP_PARENT = 20L;
  private static final Long DEP_LEAF = 21L;

  private final List<RincianAba> abaRows = new ArrayList<>();
  private final List<Object[]> journalSlices = new ArrayList<>();
  private final Map<Long, ChartOfAccount> coas = new HashMap<>();
  private RincianAbaService service;

  @BeforeEach
  void setUp() {
    abaRows.clear();
    journalSlices.clear();
    coas.clear();

    putCoa(GIRO_PARENT, "112000", "GIRO");
    putCoa(GIRO_BCA, "112101", "GIRO BCA");
    putCoa(GIRO_BNI, "112102", "GIRO BNI");
    putCoa(DEP_PARENT, "113000", "DEPOSITO");
    putCoa(DEP_LEAF, "113101", "DEPOSITO BCA");

    MasterTransaksiGlobal global = new MasterTransaksiGlobal();
    global.setId(MasterTransaksiGlobal.SINGLETON_ID);
    global.setNonTunaiGiroCoaId(GIRO_PARENT);
    global.setNonTunaiDepositoCoaId(DEP_PARENT);

    abaRows.add(giro(1L, GIRO_BNI, "BNI-001", "001", RincianAbaStatus.AKTIF, "999999.00"));
    abaRows.add(deposito(2L, DEP_LEAF, "DEP-001", "001", RincianAbaStatus.AKTIF, "500000.00"));
    abaRows.add(deposito(3L, DEP_LEAF, "DEP-002", "002", RincianAbaStatus.AKTIF, "300000.00"));

    journalSlices.add(slice(GIRO_BCA, "001", "100000.00", "0"));
    journalSlices.add(slice(GIRO_BNI, "001", "1500000.00", "0"));
    journalSlices.add(slice(GIRO_BNI, "002", "400000.00", "0"));
    journalSlices.add(slice(DEP_LEAF, "001", "500000.00", "0"));
    journalSlices.add(slice(DEP_LEAF, "002", "300000.00", "0"));

    StubCoaService coaService = new StubCoaService();
    coaService.put(
        GIRO_PARENT,
        List.of(leafNode(GIRO_BCA, "112101", "GIRO BCA"), leafNode(GIRO_BNI, "112102", "GIRO BNI")));
    coaService.put(DEP_PARENT, List.of(leafNode(DEP_LEAF, "113101", "DEPOSITO BCA")));

    service =
        new RincianAbaService(
            abaRepo(),
            null,
            globalRepo(global),
            null,
            coaService,
            coaRepo(),
            null,
            null,
            null,
            journalRepo());
  }

  @Test
  void giroFilter001HidesEmptyLeafAndSlicesSaldo() {
    RincianAbaTabunganTreeResponse tree = service.listGiroTree("001", List.of("001", "002"));
    assertEquals(1, tree.leaves().size());
    RincianAbaTabunganLeafResponse leaf = tree.leaves().get(0);
    assertEquals("GIRO BNI", leaf.coaNama());
    assertEquals(0, new BigDecimal("1500000.00").compareTo(leaf.coaSaldo()));
    assertEquals(1, leaf.rows().size());
    assertEquals(0, new BigDecimal("1500000.00").compareTo(leaf.rows().get(0).nominal()));
    assertTrue(Boolean.TRUE.equals(leaf.balance()));
  }

  @Test
  void giroMode000SumsInScopeTags() {
    RincianAbaTabunganTreeResponse tree = service.listGiroTree("000", List.of("001", "002"));
    RincianAbaTabunganLeafResponse bni =
        tree.leaves().stream().filter(l -> GIRO_BNI.equals(l.coaId())).findFirst().orElseThrow();
    assertEquals(0, new BigDecimal("1900000.00").compareTo(bni.coaSaldo()));
    assertEquals(0, new BigDecimal("1900000.00").compareTo(bni.rows().get(0).nominal()));
    assertFalse(tree.leaves().stream().anyMatch(l -> GIRO_BCA.equals(l.coaId())));
  }

  @Test
  void depositoBalanceUsesSameCabangSlice() {
    RincianAbaDepositoTreeResponse only001 = service.listDepositoTree("001", List.of("001", "002"));
    assertEquals(1, only001.leaves().size());
    RincianAbaDepositoLeafResponse leaf001 = only001.leaves().get(0);
    assertEquals(1, leaf001.rows().size());
    assertEquals("DEP-001", leaf001.rows().get(0).nomorRekening());
    assertEquals(0, new BigDecimal("500000.00").compareTo(leaf001.coaSaldo()));
    assertTrue(Boolean.TRUE.equals(leaf001.balance()));

    RincianAbaDepositoTreeResponse all = service.listDepositoTree("000", List.of("001", "002"));
    RincianAbaDepositoLeafResponse leafAll = all.leaves().get(0);
    assertEquals(2, leafAll.rows().size());
    assertEquals(0, new BigDecimal("800000.00").compareTo(leafAll.coaSaldo()));
    assertTrue(Boolean.TRUE.equals(leafAll.balance()));
  }

  private RincianAba giro(
      Long id, Long coaId, String norek, String cabang, String status, String nominal) {
    return aba(id, coaId, RincianAbaJenis.GIRO, norek, cabang, status, nominal);
  }

  private RincianAba deposito(
      Long id, Long coaId, String norek, String cabang, String status, String nominal) {
    return aba(id, coaId, RincianAbaJenis.DEPOSITO, norek, cabang, status, nominal);
  }

  private static RincianAba aba(
      Long id,
      Long coaId,
      String jenis,
      String norek,
      String cabang,
      String status,
      String nominal) {
    RincianAba row = new RincianAba();
    setId(row, id);
    row.setCoaId(coaId);
    row.setJenis(jenis);
    row.setNomorRekening(norek);
    row.setKodeCabang(cabang);
    row.setStatus(status);
    row.setNominal(new BigDecimal(nominal));
    row.setBungaPa(new BigDecimal("1.5"));
    row.setTanggalBuka(LocalDate.of(2026, 1, 1));
    return row;
  }

  private void putCoa(Long id, String kode, String nama) {
    ChartOfAccount c = new ChartOfAccount();
    setCoaId(c, id);
    c.setKode(kode);
    c.setNama(nama);
    coas.put(id, c);
  }

  private static CoaNodeResponse leafNode(Long id, String kode, String nama) {
    return new CoaNodeResponse(
        id, kode, nama, null, (short) 5, null, false, false, false, false, false, false, null, false,
        false, false, true);
  }

  private static Object[] slice(Long coaId, String cabang, String debet, String kredit) {
    return new Object[] {coaId, cabang, new BigDecimal(debet), new BigDecimal(kredit)};
  }

  private RincianAbaRepository abaRepo() {
    return proxy(
        RincianAbaRepository.class,
        (p, method, args) -> {
          if ("findByJenisAndCoaIdInOrderByTanggalBukaDescIdDesc".equals(method.getName())) {
            String jenis = (String) args[0];
            @SuppressWarnings("unchecked")
            Collection<Long> ids = (Collection<Long>) args[1];
            return abaRows.stream()
                .filter(r -> jenis.equals(r.getJenis()) && ids.contains(r.getCoaId()))
                .toList();
          }
          return defaultValue(method);
        });
  }

  private MasterTransaksiGlobalRepository globalRepo(MasterTransaksiGlobal global) {
    return proxy(
        MasterTransaksiGlobalRepository.class,
        (p, method, args) -> {
          if ("findById".equals(method.getName())) {
            return Optional.of(global);
          }
          return defaultValue(method);
        });
  }

  private ChartOfAccountRepository coaRepo() {
    return proxy(
        ChartOfAccountRepository.class,
        (p, method, args) -> {
          if ("findById".equals(method.getName())) {
            return Optional.ofNullable(coas.get((Long) args[0]));
          }
          return defaultValue(method);
        });
  }

  private JournalLineRepository journalRepo() {
    return proxy(
        JournalLineRepository.class,
        (p, method, args) -> {
          if ("sumDebetKreditByCoaAndCabang".equals(method.getName())) {
            return journalSlices;
          }
          return defaultValue(method);
        });
  }

  private static final class StubCoaService extends CoaService {
    private final Map<Long, List<CoaNodeResponse>> leaves = new HashMap<>();

    StubCoaService() {
      super(null);
    }

    void put(Long parentId, List<CoaNodeResponse> nodes) {
      leaves.put(parentId, nodes);
    }

    @Override
    public List<CoaNodeResponse> listDescendantLeavesForTransaksi(Long ancestorId) {
      return leaves.getOrDefault(ancestorId, List.of());
    }
  }

  private static void setId(RincianAba row, Long id) {
    try {
      Field f = RincianAba.class.getDeclaredField("id");
      f.setAccessible(true);
      f.set(row, id);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }

  private static void setCoaId(ChartOfAccount c, Long id) {
    try {
      Field f = ChartOfAccount.class.getDeclaredField("id");
      f.setAccessible(true);
      f.set(c, id);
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
