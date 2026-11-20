package com.motokredit.bap.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.bap.service.BapLaporanService;
import com.motokredit.bap.web.dto.BapDtos.Detail;
import com.motokredit.bap.web.dto.BapDtos.ListItem;
import com.motokredit.bap.web.dto.BapDtos.PageResponse;
import com.motokredit.bap.web.dto.BapDtos.UserOption;
import com.motokredit.bap.web.dto.BapFormRequest;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pengajuan/bap")
public class BapLaporanController {

  private final BapLaporanService service;

  public BapLaporanController(BapLaporanService service) {
    this.service = service;
  }

  @GetMapping
  public ResponseEntity<PageResponse> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) Long submitterId,
      @RequestParam(defaultValue = "false") boolean tampilkanNonaktif,
      @RequestParam(required = false) String cetak,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return ResponseEntity.ok(
        service.list(
            principal.getUser(), q, from, to, submitterId, tampilkanNonaktif, cetak, page, size));
  }

  @GetMapping("/export")
  public ResponseEntity<List<ListItem>> export(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
      @RequestParam(required = false) Long submitterId,
      @RequestParam(defaultValue = "false") boolean tampilkanNonaktif,
      @RequestParam(required = false) String cetak) {
    return ResponseEntity.ok(
        service.export(principal.getUser(), q, from, to, submitterId, tampilkanNonaktif, cetak));
  }

  @GetMapping("/submitters")
  public ResponseEntity<List<UserOption>> submitters(
      @AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.submitters(principal.getUser()));
  }

  @GetMapping("/{id}")
  public ResponseEntity<Detail> get(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long id) {
    return ResponseEntity.ok(service.get(principal.getUser(), id));
  }

  @PostMapping
  public ResponseEntity<Detail> create(
      @AuthenticationPrincipal AppUserDetails principal, @RequestBody BapFormRequest request) {
    return ResponseEntity.ok(service.create(principal.getUser(), request));
  }

  @PutMapping("/{id}")
  public ResponseEntity<Detail> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long id,
      @RequestBody BapFormRequest request) {
    return ResponseEntity.ok(service.update(principal.getUser(), id, request));
  }

  @PatchMapping("/{id}/aktif")
  public ResponseEntity<Detail> aktif(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long id,
      @RequestBody Map<String, Boolean> body) {
    boolean aktif = body != null && Boolean.TRUE.equals(body.get("aktif"));
    return ResponseEntity.ok(service.setAktif(principal.getUser(), id, aktif));
  }

  @GetMapping("/{id}/pdf")
  public ResponseEntity<byte[]> pdf(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long id) {
    byte[] bytes = service.print(principal.getUser(), id);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"laporan-bap.pdf\"")
        .contentType(MediaType.APPLICATION_PDF)
        .body(bytes);
  }
}
