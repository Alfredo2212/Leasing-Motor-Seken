package com.motokredit.bap.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.bap.service.FotoAgunanService;
import com.motokredit.bap.web.dto.FotoAgunanDtos.Detail;
import com.motokredit.bap.web.dto.FotoAgunanDtos.PageResponse;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/pengajuan/bap/foto")
public class FotoAgunanController {

  private final FotoAgunanService service;

  public FotoAgunanController(FotoAgunanService service) {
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
      @RequestParam(required = false) String klasifikasi,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return ResponseEntity.ok(
        service.list(
            principal.getUser(),
            q,
            from,
            to,
            submitterId,
            tampilkanNonaktif,
            klasifikasi,
            page,
            size));
  }

  @GetMapping("/{bapId}")
  public ResponseEntity<Detail> detail(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long bapId) {
    return ResponseEntity.ok(service.detail(principal.getUser(), bapId));
  }

  @PostMapping(value = "/{bapId}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<Detail> add(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long bapId,
      @RequestPart("file") MultipartFile file,
      @RequestParam(required = false) String folder) {
    return ResponseEntity.ok(service.add(principal.getUser(), bapId, file, folder));
  }

  @PatchMapping("/{bapId}/files/{fileId}")
  public ResponseEntity<Detail> move(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long bapId,
      @PathVariable long fileId,
      @RequestParam String folder) {
    return ResponseEntity.ok(service.move(principal.getUser(), bapId, fileId, folder));
  }

  @DeleteMapping("/{bapId}/files/{fileId}")
  public ResponseEntity<Detail> delete(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long bapId,
      @PathVariable long fileId) {
    return ResponseEntity.ok(service.delete(principal.getUser(), bapId, fileId));
  }

  @GetMapping("/{bapId}/files/{fileId}/content")
  public ResponseEntity<byte[]> content(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long bapId,
      @PathVariable long fileId) {
    byte[] bytes = service.content(principal.getUser(), bapId, fileId);
    MediaType type = bytes.length >= 4 && (bytes[0] & 0xFF) == 0x89 ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
    return ResponseEntity.ok().contentType(type).body(bytes);
  }

  @GetMapping("/{bapId}/pdf")
  public ResponseEntity<byte[]> pdf(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long bapId) {
    byte[] bytes = service.pdf(principal.getUser(), bapId);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"foto-agunan.pdf\"")
        .contentType(MediaType.APPLICATION_PDF)
        .body(bytes);
  }
}
