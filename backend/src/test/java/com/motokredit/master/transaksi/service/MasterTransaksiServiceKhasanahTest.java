package com.motokredit.master.transaksi.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.accounting.domain.GlBalance;
import com.motokredit.accounting.repo.GlBalanceRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.transaksi.domain.MasterTransaksiCoaMap;
import com.motokredit.master.transaksi.domain.MasterTransaksiGlobal;
import com.motokredit.master.transaksi.domain.MasterTransaksiMappingCodes;
import com.motokredit.master.transaksi.repo.MasterTransaksiCoaMapRepository;
import com.motokredit.master.transaksi.repo.MasterTransaksiGlobalRepository;
import com.motokredit.master.transaksi.web.dto.KasTellerSaldoResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiMappingItemResponse;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiMappingResponse;
import com.motokredit.master.transaksi.web.dto.UpdateMasterTransaksiMappingItem;
import com.motokredit.master.transaksi.web.dto.UpdateMasterTransaksiMappingRequest;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class MasterTransaksiServiceKhasanahTest {

  private static final Long KHASANAH_ID = 15L;
  private static final Long TELLER_A_ID = 38L;
  private static final Long TELLER_B_ID = 43L;
  private static final Long USER_001 = 1L;
  private static final Long USER_002 = 2L;

  private final Map<Long, ChartOfAccount> coas = new HashMap<>();
  private final Map<Long, UserAccount> users = new HashMap<>();
  private final List<MasterTransaksiCoaMap> maps = new ArrayList<>();
  private final Map<String, BigDecimal[]> sliceByCoaCabang = new HashMap<>();
  private MasterTransaksiService service;

  @BeforeEach
  void setUp() {
    coas.clear();
    users.clear();
    maps.clear();
    sliceByCoaCabang.clear();

    ChartOfAccount khasanah = leaf(KHASANAH_ID, "111101", "KAS KHASANAH");
    khasanah.setKhasanah(true);
    put(khasanah);
    put(leaf(TELLER_A_ID, "112101", "KAS TELLER A"));
    put(leaf(TELLER_B_ID, "112102", "KAS TELLER B"));

    users.put(USER_001, user(USER_001, "teller001", "Teller 001", "001"));
    users.put(USER_002, user(USER_002, "teller002", "Teller 002", "002"));

    maps.add(map(USER_001, MasterTransaksiMappingCodes.KAS_KASANAH, TELLER_A_ID));
    maps.add(map(USER_001, MasterTransaksiMappingCodes.KAS_TELLER, TELLER_A_ID));
    maps.add(map(USER_002, MasterTransaksiMappingCodes.KAS_KASANAH, TELLER_B_ID));
    maps.add(map(USER_002, MasterTransaksiMappingCodes.KAS_TELLER, TELLER_B_ID));

    sliceByCoaCabang.put(sliceKey(KHASANAH_ID, "001"), dk("2000", "0"));
    sliceByCoaCabang.put(sliceKey(KHASANAH_ID, "002"), dk("0", "0"));

    ChartOfAccountRepository coaRepo =
        proxy(
            ChartOfAccountRepository.class,
            (p, method, args) -> {
              String name = method.getName();
              if ("findById".equals(name)) {
                return Optional.ofNullable(coas.get((Long) args[0]));
              }
              if ("findByLevelOrderByKodeAsc".equals(name)) {
                short level = ((Number) args[0]).shortValue();
                return coas.values().stream()
                    .filter(c -> c.getLevel() == level)
                    .sorted((a, b) -> a.getKode().compareTo(b.getKode()))
                    .toList();
              }
              if ("save".equals(name) || "saveAndFlush".equals(name)) {
                ChartOfAccount c = (ChartOfAccount) args[0];
                coas.put(c.getId(), c);
                return c;
              }
              if ("findFirstByKhasanahTrue".equals(name)) {
                return coas.values().stream().filter(ChartOfAccount::isKhasanah).findFirst();
              }
              return defaultValue(method);
            });

    JournalLineRepository journalRepo =
        proxy(
            JournalLineRepository.class,
            (p, method, args) -> {
              if ("sumDebetKreditCurrentForCabang".equals(method.getName())) {
                Long coaId = (Long) args[0];
                String cabang = (String) args[1];
                BigDecimal[] pair =
                    sliceByCoaCabang.getOrDefault(sliceKey(coaId, cabang), dk("0", "0"));
                List<Object[]> rows = new ArrayList<>();
                rows.add(new Object[] {pair[0], pair[1]});
                return rows;
              }
              return defaultValue(method);
            });

    MasterTransaksiCoaMapRepository mapRepo =
        proxy(
            MasterTransaksiCoaMapRepository.class,
            (p, method, args) -> {
              String name = method.getName();
              if ("findByUserIdAndMappingCode".equals(name)) {
                Long userId = (Long) args[0];
                String code = (String) args[1];
                return maps.stream()
                    .filter(m -> userId.equals(m.getUserId()) && code.equals(m.getMappingCode()))
                    .findFirst();
              }
              if ("findByUserIdOrderByMappingCodeAsc".equals(name)) {
                Long userId = (Long) args[0];
                return maps.stream()
                    .filter(m -> userId.equals(m.getUserId()))
                    .sorted((a, b) -> a.getMappingCode().compareTo(b.getMappingCode()))
                    .toList();
              }
              if ("findByMappingCode".equals(name)) {
                String code = (String) args[0];
                return maps.stream().filter(m -> code.equals(m.getMappingCode())).toList();
              }
              if ("save".equals(name)) {
                MasterTransaksiCoaMap row = (MasterTransaksiCoaMap) args[0];
                maps.removeIf(
                    m ->
                        row.getUserId().equals(m.getUserId())
                            && row.getMappingCode().equals(m.getMappingCode()));
                maps.add(row);
                return row;
              }
              return defaultValue(method);
            });

    MasterTransaksiGlobalRepository globalRepo =
        proxy(
            MasterTransaksiGlobalRepository.class,
            (p, method, args) -> {
              if ("findById".equals(method.getName())) {
                MasterTransaksiGlobal g = new MasterTransaksiGlobal();
                g.setId(MasterTransaksiGlobal.SINGLETON_ID);
                return Optional.of(g);
              }
              if ("save".equals(method.getName())) {
                return args[0];
              }
              return defaultValue(method);
            });

    UserAccountRepository userRepo =
        proxy(
            UserAccountRepository.class,
            (p, method, args) -> {
              if ("findById".equals(method.getName())) {
                return Optional.ofNullable(users.get((Long) args[0]));
              }
              return defaultValue(method);
            });

    GlBalanceRepository glRepo =
        proxy(
            GlBalanceRepository.class,
            (p, method, args) -> {
              if ("findById".equals(method.getName())) {
                GlBalance bal = new GlBalance();
                bal.setCoaId((Long) args[0]);
                bal.setSaldoDebet(new BigDecimal("999999"));
                bal.setSaldoKredit(BigDecimal.ZERO);
                return Optional.of(bal);
              }
              return defaultValue(method);
            });

    CoaService coaService = new CoaService(coaRepo, journalRepo, mapRepo);
    service =
        new MasterTransaksiService(
            mapRepo, globalRepo, coaRepo, coaService, userRepo, glRepo, journalRepo);
  }

  @Test
  void requireKasKasanahMemakaiLeafTercentangBukanMappingUser() {
    assertEquals(KHASANAH_ID, service.requireKasKasanahCoaId(USER_001));
    assertEquals(KHASANAH_ID, service.requireKasKasanahCoaId(USER_002));
    assertEquals(KHASANAH_ID, service.kasKasanahCoaIdOrNull(USER_001));
  }

  @Test
  void tanpaLeafKhasanahTolakCoaBelumDiatur() {
    coas.get(KHASANAH_ID).setKhasanah(false);
    ApiException ex =
        assertThrows(ApiException.class, () -> service.requireKasKasanahCoaId(USER_001));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals(MasterTransaksiService.MSG_COA_BELUM_DIATUR, ex.getMessage());
  }

  @Test
  void saldoKhasanahSliceHomeBukanGlBalanceGlobal() {
    KasTellerSaldoResponse s001 = service.getKasKasanahSaldo(USER_001);
    KasTellerSaldoResponse s002 = service.getKasKasanahSaldo(USER_002);
    assertEquals(0, new BigDecimal("2000").compareTo(s001.saldo()));
    assertEquals(0, BigDecimal.ZERO.compareTo(s002.saldo()));
    assertEquals("111101", s001.kode());
  }

  @Test
  void penerimaanTeller002DitolakMeskiSlice001AdaSaldo() {
    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.requireSaldoKasKasanahCukup(USER_002, new BigDecimal("2000")));
    assertTrue(ex.getMessage().contains("Saldo kas kasanah tidak mencukupi"));
    service.requireSaldoKasKasanahCukup(USER_001, new BigDecimal("2000"));
  }

  @Test
  void allowNegativeSaldoMelewatiGateSlice() {
    coas.get(KHASANAH_ID).setTransaksiSaldoNol(true);
    service.requireSaldoKasKasanahCukup(USER_002, new BigDecimal("2000"));
  }

  @Test
  void reservedAmorMemakaiLeafKhasanahTercentang() {
    Set<Long> reserved = service.collectAssignedKasKasanahCoaIds();
    assertEquals(Set.of(KHASANAH_ID), reserved);
    assertTrue(service.collectReservedCoaIdsForAmorFreeSlots().contains(KHASANAH_ID));
    assertTrue(service.collectReservedCoaIdsForAmorFreeSlots().contains(TELLER_A_ID));
  }

  @Test
  void getForUserMenampilkanLeafKhasanahDanSaldoHomeUserTerpilih() {
    MasterTransaksiMappingResponse res002 = service.getForUser(USER_002);
    assertEquals("002", res002.homeBranch());
    assertEquals(0, BigDecimal.ZERO.compareTo(res002.kasKasanahSaldo()));
    assertEquals("111101", res002.kasKasanahKode());
    MasterTransaksiMappingItemResponse kas =
        res002.mappings().stream()
            .filter(m -> MasterTransaksiMappingCodes.KAS_KASANAH.equals(m.mappingCode()))
            .findFirst()
            .orElseThrow();
    assertEquals(KHASANAH_ID, kas.coaDebitId());
    assertTrue(kas.lengkap());
    MasterTransaksiMappingItemResponse teller =
        res002.mappings().stream()
            .filter(m -> MasterTransaksiMappingCodes.KAS_TELLER.equals(m.mappingCode()))
            .findFirst()
            .orElseThrow();
    assertEquals(TELLER_B_ID, teller.coaDebitId());

    MasterTransaksiMappingResponse res001 = service.getForUser(USER_001);
    assertEquals("001", res001.homeBranch());
    assertEquals(0, new BigDecimal("2000").compareTo(res001.kasKasanahSaldo()));
  }

  @Test
  void pickerLedgerLokalDanPendapatanMenolakLeafKhasanah() {
    assertTrue(
        service.listLeavesForTransaksiPicker(USER_001).stream()
            .noneMatch(n -> KHASANAH_ID.equals(n.id())));
    assertTrue(service.isExcludedPendapatanPenempatan(USER_001, TELLER_A_ID, KHASANAH_ID));
    assertTrue(service.isExcludedBiayaSumber(USER_001, TELLER_A_ID, KHASANAH_ID));
    ApiException ex =
        assertThrows(
            ApiException.class,
            () -> service.requirePendapatanPenempatanCoaId(USER_001, TELLER_A_ID, KHASANAH_ID));
    assertEquals(CoaService.MSG_KHASANAH_HANYA_KAS_KASANAH, ex.getMessage());
  }

  @Test
  void updateKasTellerTidakBolehLeafKhasanah() {
    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.update(
                    USER_002,
                    USER_001,
                    new UpdateMasterTransaksiMappingRequest(
                        List.of(
                            new UpdateMasterTransaksiMappingItem(
                                MasterTransaksiMappingCodes.KAS_TELLER, KHASANAH_ID, null)))));
    assertEquals(MasterTransaksiService.MSG_KAS_TELLER_KHASANAH_TERLARANG, ex.getMessage());
  }

  @Test
  void updateMengabaikanMappingKasKasanahKlienLama() {
    service.update(
        USER_002,
        USER_001,
        new UpdateMasterTransaksiMappingRequest(
            List.of(
                new UpdateMasterTransaksiMappingItem(
                    MasterTransaksiMappingCodes.KAS_KASANAH, TELLER_A_ID, null),
                new UpdateMasterTransaksiMappingItem(
                    MasterTransaksiMappingCodes.KAS_TELLER, TELLER_B_ID, null))));
    MasterTransaksiCoaMap leftover =
        maps.stream()
            .filter(
                m ->
                    USER_002.equals(m.getUserId())
                        && MasterTransaksiMappingCodes.KAS_KASANAH.equals(m.getMappingCode()))
            .findFirst()
            .orElseThrow();
    assertEquals(TELLER_B_ID, leftover.getCoaDebitId());
    assertEquals(KHASANAH_ID, service.requireKasKasanahCoaId(USER_002));
    assertFalse(service.kasTellerCoaIdOrNull(USER_002).equals(KHASANAH_ID));
  }

  private void put(ChartOfAccount c) {
    coas.put(c.getId(), c);
  }

  private static ChartOfAccount leaf(Long id, String kode, String nama) {
    ChartOfAccount c = new ChartOfAccount();
    setId(c, id);
    c.setKode(kode);
    c.setNama(nama);
    c.setLevel((short) 5);
    c.setAktif(true);
    return c;
  }

  private static UserAccount user(Long id, String username, String fullName, String home) {
    UserAccount u = new UserAccount();
    setUserId(u, id);
    u.setUsername(username);
    u.setFullName(fullName);
    u.setHomeBranch(home);
    return u;
  }

  private static MasterTransaksiCoaMap map(Long userId, String code, Long coaDebitId) {
    MasterTransaksiCoaMap row = new MasterTransaksiCoaMap();
    row.setUserId(userId);
    row.setMappingCode(code);
    row.setCoaDebitId(coaDebitId);
    return row;
  }

  private static String sliceKey(Long coaId, String cabang) {
    return coaId + "|" + cabang;
  }

  private static BigDecimal[] dk(String debet, String kredit) {
    return new BigDecimal[] {new BigDecimal(debet), new BigDecimal(kredit)};
  }

  private static void setId(ChartOfAccount c, Long id) {
    try {
      Field f = ChartOfAccount.class.getDeclaredField("id");
      f.setAccessible(true);
      f.set(c, id);
    } catch (ReflectiveOperationException e) {
      throw new IllegalStateException(e);
    }
  }

  private static void setUserId(UserAccount u, Long id) {
    try {
      Field f = UserAccount.class.getDeclaredField("id");
      f.setAccessible(true);
      f.set(u, id);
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
