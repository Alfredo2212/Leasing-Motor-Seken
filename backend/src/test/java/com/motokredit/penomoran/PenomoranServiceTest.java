package com.motokredit.penomoran;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.motokredit.common.web.ApiException;
import com.motokredit.penomoran.domain.PenomoranSettings;
import com.motokredit.penomoran.repo.PenomoranSettingsRepository;
import com.motokredit.penomoran.service.PenomoranService;
import com.motokredit.penomoran.web.dto.PenomoranResponse;
import com.motokredit.penomoran.web.dto.UpdatePenomoranRequest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.time.Year;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class PenomoranServiceTest {

  private PenomoranSettings settings;
  private PenomoranService service;
  private final AtomicLong nextSeq = new AtomicLong(1);

  @BeforeEach
  void setUp() throws Exception {
    settings = new PenomoranSettings();
    settings.setKodeTengahKontrak("KRD");
    settings.setPrefixRekening("01");
    nextSeq.set(1);

    PenomoranSettingsRepository repository =
        proxy(
            PenomoranSettingsRepository.class,
            (method, args) -> {
              String name = method.getName();
              if ("findById".equals(name)) {
                return Optional.of(settings);
              }
              if ("save".equals(name)) {
                return args[0];
              }
              throw new UnsupportedOperationException(name);
            });

    final Query[] holder = new Query[1];
    holder[0] =
        proxy(
            Query.class,
            (method, args) -> {
              String name = method.getName();
              if ("setParameter".equals(name)) {
                return holder[0];
              }
              if ("executeUpdate".equals(name)) {
                return 1;
              }
              if ("getSingleResult".equals(name)) {
                return nextSeq.getAndIncrement();
              }
              throw new UnsupportedOperationException(name);
            });

    EntityManager em =
        proxy(
            EntityManager.class,
            (method, args) -> {
              String name = method.getName();
              if ("createNativeQuery".equals(name)) {
                return holder[0];
              }
              if ("flush".equals(name)) {
                return null;
              }
              throw new UnsupportedOperationException(name);
            });

    service = new PenomoranService(repository);
    Field field = PenomoranService.class.getDeclaredField("entityManager");
    field.setAccessible(true);
    field.set(service, em);
  }

  @Test
  void previewMenampilkanSlotKodeCabang() {
    int year = Year.now().getValue();
    assertEquals("0001/KRD/001/" + year, PenomoranService.previewKontrak("KRD", year));
    assertEquals("0010100001", PenomoranService.previewRekening("01"));
    assertEquals("00100001", PenomoranService.previewRekening(""));
  }

  @Test
  void generateKontrakMenyisipkanKodeCabang() {
    nextSeq.set(1);
    String nomor = service.generateNomorKontrak("001");
    assertEquals("0001/KRD/001/" + Year.now().getValue(), nomor);
    assertTrue(settings.isKontrakPernahTerbit());
  }

  @Test
  void generateRekeningDiawaliKodeCabang() {
    nextSeq.set(17);
    assertEquals("0020100017", service.generateNomorRekening("002"));
  }

  @Test
  void generateRekeningPrefixKosong() {
    settings.setPrefixRekening("");
    nextSeq.set(8);
    assertEquals("00100008", service.generateNomorRekening("001"));
  }

  @Test
  void kodeCabangTidakValidDitolak() {
    ApiException ex = assertThrows(ApiException.class, () -> service.generateNomorKontrak("1"));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
  }

  @Test
  void updateIzinkanPrefixKosong() {
    PenomoranResponse response = service.update(new UpdatePenomoranRequest("KRD", ""));
    assertEquals("", settings.getPrefixRekening());
    assertEquals("00100001", response.previewRekening());
  }

  @Test
  void updateTolakPrefixHuruf() {
    ApiException ex =
        assertThrows(
            ApiException.class, () -> service.update(new UpdatePenomoranRequest("KRD", "AB")));
    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    assertTrue(ex.getMessage().toLowerCase().contains("digit"));
  }

  @Test
  void getPreviewSesuaiPolaCabang() {
    PenomoranResponse response = service.get();
    int year = Year.now().getValue();
    assertEquals("0001/KRD/001/" + year, response.previewKontrak());
    assertEquals("0010100001", response.previewRekening());
  }

  @FunctionalInterface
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
                return switch (method.getName()) {
                  case "toString" -> "proxy:" + type.getSimpleName();
                  case "hashCode" -> System.identityHashCode(p);
                  case "equals" -> p == args[0];
                  default -> null;
                };
              }
              return invoker.invoke(method, args);
            });
  }
}
