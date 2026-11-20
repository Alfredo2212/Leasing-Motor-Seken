package com.motokredit.collector.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.collector.service.LaporanCollectorService;
import com.motokredit.collector.web.dto.CollectorSubmitterOption;
import com.motokredit.collector.web.dto.LaporanCollectorDetailResponse;
import com.motokredit.collector.web.dto.LaporanCollectorListItem;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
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

  private final LaporanCollectorService service;

  public LaporanCollectorController(LaporanCollectorService service) {
    this.service = service;
  }

  @GetMapping
  public ResponseEntity<List<LaporanCollectorListItem>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) Long submitterId) {
    return ResponseEntity.ok(service.list(principal.getUser(), q, from, to, submitterId));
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
      @RequestParam(required = false) Long submitterId) {
    byte[] body = service.exportExcel(principal.getUser(), q, from, to, submitterId);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=laporan-collector.xlsx")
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
      @RequestParam(required = false) Long submitterId) {
    byte[] body = service.exportPdfList(principal.getUser(), q, from, to, submitterId);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=laporan-collector.pdf")
        .contentType(MediaType.APPLICATION_PDF)
        .body(body);
  }

  @GetMapping("/foto/{id}")
  public ResponseEntity<byte[]> foto(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long id) {
    byte[] body = service.foto(principal.getUser(), id);
    return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).body(body);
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
}
