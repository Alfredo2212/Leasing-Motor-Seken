package com.motokredit.eod.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.eod.service.SystemDateService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Saat hari CLOSED: tolak mutasi transaksi / kredit (dropping) / otorisasi (putusan jurnal).
 * Saat cascade EOD ({@code isEodBusy}): tolak mutasi yang sama + SOD HTTP (jendela OPEN singkat
 * di hari libur tidak boleh menerima transaksi konkuren).
 * Laporan, master, setting, dan GET tetap boleh.
 */
@Component
public class BusinessDayGateInterceptor implements HandlerInterceptor {

  private static final Set<String> MUTATING =
      Set.of(
          HttpMethod.POST.name(),
          HttpMethod.PUT.name(),
          HttpMethod.PATCH.name(),
          HttpMethod.DELETE.name());

  private final SystemDateService systemDateService;
  private final ObjectMapper objectMapper;

  public BusinessDayGateInterceptor(
      SystemDateService systemDateService, ObjectMapper objectMapper) {
    this.systemDateService = systemDateService;
    this.objectMapper = objectMapper;
  }

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
      throws Exception {
    String method = request.getMethod();
    if (!MUTATING.contains(method)) {
      return true;
    }

    String path = request.getRequestURI();
    if (path == null) {
      return true;
    }

    boolean sodPath = path.equals("/api/eod/sod") || path.endsWith("/api/eod/sod");

    // Cascade EOD: blokir mutasi (termasuk SOD HTTP) selama pipeline berjalan
    if (systemDateService.isEodBusy() && (sodPath || isGatedPath(path))) {
      response.setStatus(HttpServletResponse.SC_CONFLICT);
      response.setContentType(MediaType.APPLICATION_JSON_VALUE);
      objectMapper.writeValue(
          response.getOutputStream(), Map.of("message", SystemDateService.MSG_EOD_BUSY));
      return false;
    }

    // SOD selalu diizinkan (membuka hari) kecuali saat EOD busy di atas
    if (sodPath) {
      return true;
    }

    if (!isGatedPath(path)) {
      return true;
    }

    if (systemDateService.isOpen()) {
      return true;
    }

    response.setStatus(HttpServletResponse.SC_CONFLICT);
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    objectMapper.writeValue(
        response.getOutputStream(), Map.of("message", SystemDateService.MSG_DAY_CLOSED));
    return false;
  }

  private static boolean isGatedPath(String path) {
    return path.startsWith("/api/transaksi/")
        || path.equals("/api/transaksi")
        || path.startsWith("/api/kredit/")
        || path.equals("/api/kredit")
        || path.startsWith("/api/otorisasi/")
        || path.equals("/api/otorisasi")
        || path.equals("/api/eod/run")
        || path.endsWith("/api/eod/run");
  }
}
