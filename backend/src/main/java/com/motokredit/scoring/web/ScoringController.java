package com.motokredit.scoring.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.scoring.model.ScoringInput;
import com.motokredit.scoring.service.ScoringPdfService;
import com.motokredit.scoring.service.ScoringPdfService.ScoringPdf;
import com.motokredit.scoring.service.ScoringService;
import com.motokredit.scoring.web.dto.ScoringDtos.Detail;
import com.motokredit.scoring.web.dto.ScoringDtos.HitungResponse;
import com.motokredit.scoring.web.dto.ScoringDtos.PageResponse;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pengajuan/scoring")
public class ScoringController {

  private final ScoringService service;
  private final ScoringPdfService pdfService;

  public ScoringController(ScoringService service, ScoringPdfService pdfService) {
    this.service = service;
    this.pdfService = pdfService;
  }

  @GetMapping
  public ResponseEntity<PageResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return ResponseEntity.ok(
        service.list(principal.getUser(), q, status, from, to, page, size));
  }

  @GetMapping("/{id}")
  public ResponseEntity<Detail> get(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long id) {
    return ResponseEntity.ok(service.get(principal.getUser(), id));
  }

  @PostMapping
  public ResponseEntity<Detail> create(
      @AuthenticationPrincipal AppUserDetails principal, @RequestBody ScoringInput input) {
    return ResponseEntity.ok(service.create(principal.getUser(), input));
  }

  @PutMapping("/{id}")
  public ResponseEntity<Detail> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long id,
      @RequestBody ScoringInput input) {
    return ResponseEntity.ok(service.update(principal.getUser(), id, input));
  }

  @PostMapping("/{id}/final")
  public ResponseEntity<Detail> finalkan(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long id) {
    return ResponseEntity.ok(service.finalkan(principal.getUser(), id));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long id) {
    service.delete(principal.getUser(), id);
    return ResponseEntity.noContent().build();
  }

  /** {@code id} opsional: hitung dengan parameter snapshot record itu. */
  @PostMapping("/hitung")
  public ResponseEntity<HitungResponse> hitung(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) Long id,
      @RequestBody(required = false) ScoringInput input) {
    return ResponseEntity.ok(service.hitung(principal.getUser(), input, id));
  }

  /** {@code jenis}: nilai-agunan | konsumsi | rekap-5c. */
  @GetMapping("/{id}/pdf/{jenis}")
  public ResponseEntity<byte[]> pdf(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long id,
      @PathVariable String jenis) {
    ScoringPdf pdf = pdfService.pdf(principal.getUser(), id, jenis);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + pdf.filename() + "\"")
        .contentType(MediaType.APPLICATION_PDF)
        .body(pdf.isi());
  }
}
