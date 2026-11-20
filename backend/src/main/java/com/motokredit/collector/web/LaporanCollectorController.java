package com.motokredit.collector.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.collector.service.LaporanCollectorService;
import com.motokredit.collector.web.dto.CollectorSubmitterOption;
import com.motokredit.collector.web.dto.LaporanCollectorDetailResponse;
import com.motokredit.collector.web.dto.LaporanCollectorListItem;
import com.motokredit.common.web.ApiException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pelaporan/collector")
public class LaporanCollectorController {

  private final MenuAccessService menuAccessService;
  private final LaporanScopeService laporanScopeService;
  private final LaporanCollectorService service;

  public LaporanCollectorController(
      MenuAccessService menuAccessService,
      LaporanScopeService laporanScopeService,
      LaporanCollectorService service) {
    this.menuAccessService = menuAccessService;
    this.laporanScopeService = laporanScopeService;
    this.service = service;
  }

  @GetMapping
  public ResponseEntity<List<LaporanCollectorListItem>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) Long submitterId,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_COLLECTOR);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(service.list(user, q, from, to, submitterId, filter, scope));
  }

  @GetMapping("/submitters")
  public ResponseEntity<List<CollectorSubmitterOption>> submitters(
      @AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.submitters(principal.getUser()));
  }

  @GetMapping("/export.xlsx")
  public ResponseEntity<byte[]> exportExcel(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) Long submitterId,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_COLLECTOR);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    byte[] body = service.exportExcel(user, q, from, to, submitterId, filter, scope);
    String cab = filter == null ? "000" : filter;
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=laporan-collector-" + cab + ".xlsx")
        .contentType(
            MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
        .body(body);
  }

  @GetMapping("/export.pdf")
  public ResponseEntity<byte[]> exportPdfList(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) Long submitterId,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_COLLECTOR);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    byte[] body = service.exportPdfList(user, q, from, to, submitterId, filter, scope);
    String cab = filter == null ? "000" : filter;
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=laporan-collector-" + cab + ".pdf")
        .contentType(MediaType.APPLICATION_PDF)
        .body(body);
  }

  @GetMapping("/foto/{id}")
  public ResponseEntity<byte[]> foto(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long id) {
    return ResponseEntity.ok()
        .contentType(MediaType.IMAGE_JPEG)
        .body(service.foto(principal.getUser(), id));
  }

  @GetMapping("/cif/{cif}")
  public ResponseEntity<LaporanCollectorDetailResponse> detail(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable String cif) {
    return ResponseEntity.ok(service.detail(principal.getUser(), cif));
  }

  @GetMapping("/cif/{cif}/export.pdf")
  public ResponseEntity<byte[]> exportPdfDetail(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable String cif) {
    byte[] body = service.exportPdfDetail(principal.getUser(), cif);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=laporan-collector-" + cif + ".pdf")
        .contentType(MediaType.APPLICATION_PDF)
        .body(body);
  }

  private String resolveCabangFilter(UserAccount user, String cabang, List<String> scope) {
    if (cabang == null || cabang.isBlank()) {
      String def = laporanScopeService.defaultFilterCabang(user);
      return def != null ? def : scope.get(0);
    }
    String kode = cabang.trim();
    if (LaporanScopeService.KODE_KONSOL.equals(kode)) {
      if (!laporanScopeService.hasKonsol000(user)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Mode 000 tidak tersedia untuk scope Anda.");
      }
      return kode;
    }
    if (!scope.contains(kode)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Cabang " + kode + " di luar scope laporan.");
    }
    return kode;
  }
}