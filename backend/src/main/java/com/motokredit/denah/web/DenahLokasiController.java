package com.motokredit.denah.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.common.web.ImageMediaTypes;
import com.motokredit.denah.domain.DenahJenis;
import com.motokredit.denah.service.DenahLokasiService;
import com.motokredit.denah.web.dto.DenahDtos.AktifRequest;
import com.motokredit.denah.web.dto.DenahDtos.Detail;
import com.motokredit.denah.web.dto.DenahDtos.GenerateResult;
import com.motokredit.denah.web.dto.DenahDtos.ListItem;
import com.motokredit.denah.web.dto.DenahDtos.TambahanRequest;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/pengajuan/denah")
public class DenahLokasiController {

  private final DenahLokasiService service;
  private final ObjectMapper objectMapper;

  public DenahLokasiController(DenahLokasiService service, ObjectMapper objectMapper) {
    this.service = service;
    this.objectMapper = objectMapper;
  }

  @GetMapping
  public ResponseEntity<List<ListItem>> list(
      @AuthenticationPrincipal AppUserDetails principal, @RequestParam(required = false) String q) {
    return ResponseEntity.ok(service.list(principal.getUser(), q));
  }

  @GetMapping("/{debiturId}")
  public ResponseEntity<Detail> detail(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long debiturId) {
    return ResponseEntity.ok(service.detail(principal.getUser(), debiturId));
  }

  @PutMapping("/{debiturId}/slot/{jenis}/aktif")
  public ResponseEntity<Detail> setSlotAktif(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long debiturId,
      @PathVariable String jenis,
      @RequestBody AktifRequest request) {
    if (request == null || request.aktif() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Field aktif wajib diisi.");
    }
    return ResponseEntity.ok(
        service.setSlotAktif(principal.getUser(), debiturId, parseJenis(jenis), request.aktif()));
  }

  @PostMapping(path = "/{debiturId}/tambahan", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<Detail> createTambahanJson(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long debiturId,
      @RequestBody TambahanRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(service.createTambahan(principal.getUser(), debiturId, request, null));
  }

  @PostMapping(path = "/{debiturId}/tambahan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<Detail> createTambahanMultipart(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long debiturId,
      @RequestPart("data") String dataJson,
      @RequestPart(value = "foto", required = false) MultipartFile foto) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(
            service.createTambahan(
                principal.getUser(), debiturId, parseTambahan(dataJson), foto));
  }

  @PutMapping(path = "/tambahan/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<Detail> updateTambahanJson(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long id,
      @RequestBody TambahanRequest request) {
    return ResponseEntity.ok(service.updateTambahan(principal.getUser(), id, request, null));
  }

  @PutMapping(path = "/tambahan/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<Detail> updateTambahanMultipart(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long id,
      @RequestPart("data") String dataJson,
      @RequestPart(value = "foto", required = false) MultipartFile foto) {
    return ResponseEntity.ok(
        service.updateTambahan(principal.getUser(), id, parseTambahan(dataJson), foto));
  }

  @PostMapping("/titik/{id}/buang-map")
  public ResponseEntity<Detail> buangMap(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long id) {
    return ResponseEntity.ok(service.buangMap(principal.getUser(), id));
  }

  @PostMapping("/{debiturId}/generate")
  public ResponseEntity<GenerateResult> generate(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long debiturId) {
    return ResponseEntity.ok(service.generate(principal.getUser(), debiturId));
  }

  @GetMapping("/{debiturId}/pdf")
  public ResponseEntity<byte[]> pdf(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long debiturId) {
    byte[] bytes = service.pdf(principal.getUser(), debiturId);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"denah-lokasi.pdf\"")
        .contentType(MediaType.APPLICATION_PDF)
        .body(bytes);
  }

  @GetMapping("/{debiturId}/slot/{jenis}/foto")
  public ResponseEntity<byte[]> fotoSlot(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long debiturId,
      @PathVariable String jenis) {
    byte[] bytes = service.fotoSlot(principal.getUser(), debiturId, parseJenis(jenis));
    return ResponseEntity.ok()
        .contentType(ImageMediaTypes.fromPathOrFilename(jenis + ".jpg"))
        .body(bytes);
  }

  @GetMapping("/tambahan/{id}/foto")
  public ResponseEntity<byte[]> fotoTambahan(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long id) {
    byte[] bytes = service.fotoTambahan(principal.getUser(), id);
    return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).body(bytes);
  }

  @GetMapping("/titik/{id}/map")
  public ResponseEntity<byte[]> map(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long id) {
    return ResponseEntity.ok()
        .contentType(MediaType.IMAGE_PNG)
        .body(service.map(principal.getUser(), id));
  }

  private TambahanRequest parseTambahan(String dataJson) {
    try {
      return objectMapper.readValue(dataJson, TambahanRequest.class);
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Payload alamat tambahan tidak valid.");
    }
  }

  private static DenahJenis parseJenis(String raw) {
    try {
      return DenahJenis.valueOf(raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Slot denah tidak valid.");
    }
  }
}
