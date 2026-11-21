package com.motokredit.kehadiran.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.cabang.domain.MasterCabang;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.common.web.ApiException;
import com.motokredit.edge.sync.EdgeKehadiranPushTrigger;
import com.motokredit.kehadiran.domain.KehadiranPoint;
import com.motokredit.kehadiran.repo.KehadiranPointRepository;
import com.motokredit.kehadiran.web.dto.UpdateKehadiranPointRequest;
import java.lang.reflect.Proxy;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class KehadiranPointServiceTest {

  private final Map<String, KehadiranPoint> points = new HashMap<>();
  private final Map<String, MasterCabang> cabang = new HashMap<>();
  private final AtomicInteger pushCount = new AtomicInteger();
  private KehadiranPointService service;
  private UserAccount actor;

  @BeforeEach
  void setUp() {
    points.clear();
    cabang.clear();
    pushCount.set(0);
    cabang.put("001", new MasterCabang("001", "Pusat", true));
    cabang.put("002", new MasterCabang("002", "Cabang Dua", true));
    cabang.put("003", new MasterCabang("003", "Cabang Tiga", false));

    KehadiranPointRepository repository =
        proxy(
            KehadiranPointRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findById".equals(name)) {
                return Optional.ofNullable(points.get((String) args[0]));
              }
              if ("existsById".equals(name)) {
                return points.containsKey((String) args[0]);
              }
              if ("save".equals(name)) {
                KehadiranPoint p = (KehadiranPoint) args[0];
                points.put(p.getKodeCabang(), p);
                return p;
              }
              if ("findByAktifTrueOrderByKodeCabangAsc".equals(name)) {
                return points.values().stream()
                    .filter(KehadiranPoint::isAktif)
                    .sorted((a, b) -> a.getKodeCabang().compareTo(b.getKodeCabang()))
                    .toList();
              }
              throw new UnsupportedOperationException(name);
            });

    MasterCabangService masterCabangService =
        new MasterCabangService(
            proxy(
                com.motokredit.cabang.repo.MasterCabangRepository.class,
                (method, args) -> {
                  String name = method.getName();
                  if ("findById".equals(name)) {
                    return Optional.ofNullable(cabang.get((String) args[0]));
                  }
                  if ("findAllByOrderByKodeCabangAsc".equals(name)) {
                    return cabang.values().stream()
                        .sorted((a, b) -> a.getKodeCabang().compareTo(b.getKodeCabang()))
                        .toList();
                  }
                  throw new UnsupportedOperationException(name);
                }));

    MenuAccessService menuAccess =
        new MenuAccessService(null, null) {
          @Override
          public void requireMenu(UserAccount user, String menuCode) {
            // no-op for unit test
          }
        };

    EdgeKehadiranPushTrigger pushTrigger =
        new EdgeKehadiranPushTrigger(null, null) {
          @Override
          public void requestPushSoon() {
            pushCount.incrementAndGet();
          }
        };

    service = new KehadiranPointService(repository, menuAccess, masterCabangService, pushTrigger);
    actor = new UserAccount();

    KehadiranPoint p1 = new KehadiranPoint("001");
    p1.setLat(-6.2);
    p1.setLng(106.8);
    p1.setAktif(true);
    points.put("001", p1);

    KehadiranPoint p2 = new KehadiranPoint("002");
    p2.setLat(-6.3);
    p2.setLng(106.9);
    p2.setAktif(true);
    points.put("002", p2);

    KehadiranPoint p3 = new KehadiranPoint("003");
    p3.setLat(-6.4);
    p3.setLng(107.0);
    p3.setAktif(false);
    points.put("003", p3);
  }

  @Test
  void listPushableHanyaAktifCabangBerkoordinat() {
    List<KehadiranPoint> pushable = service.listPushable();
    assertEquals(2, pushable.size());
    assertEquals("001", pushable.get(0).getKodeCabang());
    assertEquals("002", pushable.get(1).getKodeCabang());
  }

  @Test
  void listPushableSkipTanpaKoordinat() {
    points.get("002").setLat(null);
    points.get("002").setLng(null);
    List<KehadiranPoint> pushable = service.listPushable();
    assertEquals(1, pushable.size());
    assertEquals("001", pushable.get(0).getKodeCabang());
  }

  @Test
  void listHanyaCabangAktif() {
    var list = service.list(actor);
    assertEquals(2, list.size());
    assertEquals("001", list.get(0).kodeCabang());
    assertEquals("002", list.get(1).kodeCabang());
  }

  @Test
  void getCabangNonaktifDitolak() {
    ApiException ex = assertThrows(ApiException.class, () -> service.get(actor, "003"));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().contains("nonaktif"));
  }

  @Test
  void onBranchSlotCreatedSeedDefaultNonaktif() {
    service.onBranchSlotCreated("004");
    KehadiranPoint seeded = points.get("004");
    assertFalse(seeded.isAktif());
    assertEquals(LocalTime.of(8, 0), seeded.getJamMasuk());
    assertEquals(LocalTime.of(17, 0), seeded.getJamPulang());
    assertEquals(100, seeded.getRadiusM());
    assertFalse(seeded.hasCoordinates());
  }

  @Test
  void onCabangAktifChangedNonaktifMatikanTitikDanPush() {
    service.onCabangAktifChanged("002", false);
    assertFalse(points.get("002").isAktif());
    assertEquals(1, pushCount.get());
    assertEquals(1, service.listPushable().size());
  }

  @Test
  void onCabangAktifChangedAktifHidupkanTitik() {
    points.get("002").setAktif(false);
    service.onCabangAktifChanged("002", true);
    assertTrue(points.get("002").isAktif());
    assertEquals(1, pushCount.get());
  }

  @Test
  void updateTitikTriggerPush() {
    service.update(
        actor,
        "002",
        new UpdateKehadiranPointRequest(
            LocalTime.of(9, 0), LocalTime.of(18, 0), -6.31, 106.91, 150, true));
    assertEquals(LocalTime.of(9, 0), points.get("002").getJamMasuk());
    assertEquals(150, points.get("002").getRadiusM());
    assertEquals(1, pushCount.get());
  }

  @Test
  void updateCabangNonaktifDitolakTanpaPush() {
    ApiException ex =
        assertThrows(
            ApiException.class,
            () ->
                service.update(
                    actor,
                    "003",
                    new UpdateKehadiranPointRequest(
                        LocalTime.of(8, 0), LocalTime.of(17, 0), -6.4, 107.0, 100, true)));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertEquals(0, pushCount.get());
  }

  private interface Invoker {
    Object invoke(java.lang.reflect.Method method, Object[] args) throws Throwable;
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> type, Invoker invoker) {
    return (T)
        Proxy.newProxyInstance(
            type.getClassLoader(),
            new Class<?>[] {type},
            (p, method, args) -> {
              if (method.getDeclaringClass() == Object.class) {
                return method.invoke(p, args);
              }
              return invoker.invoke(method, args == null ? new Object[0] : args);
            });
  }
}
