package com.motokredit.suratpk.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.suratpk.service.SuratPkService;
import com.motokredit.suratpk.service.SuratPkService.Unduhan;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Detail;
import com.motokredit.suratpk.web.dto.SuratPkDtos.HariTanggal;
import com.motokredit.suratpk.web.dto.SuratPkDtos.KreditItem;
import com.motokredit.suratpk.web.dto.SuratPkDtos.RiwayatUnduhan;
import com.motokredit.suratpk.web.dto.SuratPkDtos.SimpanRequest;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pengajuan/surat-pk")
public class SuratPkController {

  private static final MediaType XLSX =
      MediaType.parseMediaType(
          "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

  private final SuratPkService service;

  public SuratPkController(SuratPkService service) {
    this.service = service;
  }

  @GetMapping("/kredit")
  public ResponseEntity<List<KreditItem>> cariKredit(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String cabang) {
    return ResponseEntity.ok(service.cariKredit(principal.getUser(), q, cabang));
  }

  @GetMapping("/kredit/{id}")
  public ResponseEntity<Detail> detail(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestParam(required = false) Long agunanId) {
    return ResponseEntity.ok(service.detail(principal.getUser(), id, agunanId));
  }

  @PutMapping("/kredit/{id}")
  public ResponseEntity<Detail> simpan(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody SimpanRequest request) {
    return ResponseEntity.ok(service.simpan(principal.getUser(), id, request));
  }

  @GetMapping("/hari-tanggal")
  public ResponseEntity<HariTanggal> hariTanggal(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String tanggal) {
    return ResponseEntity.ok(service.hariTanggal(principal.getUser(), tanggal));
  }

  @GetMapping("/kredit/{id}/riwayat")
  public ResponseEntity<List<RiwayatUnduhan>> riwayat(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    return ResponseEntity.ok(service.riwayat(principal.getUser(), id));
  }

  @GetMapping("/kredit/{id}/excel")
  public ResponseEntity<byte[]> unduh(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    Unduhan unduhan = service.unduh(principal.getUser(), id);
    ContentDisposition disposisi =
        ContentDisposition.attachment().filename(unduhan.namaFile(), StandardCharsets.UTF_8).build();
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, disposisi.toString())
        .contentType(XLSX)
        .body(unduhan.isi());
  }
}
