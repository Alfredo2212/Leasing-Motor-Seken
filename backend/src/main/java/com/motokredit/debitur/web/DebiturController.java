package com.motokredit.debitur.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.common.web.ImageMediaTypes;
import com.motokredit.debitur.service.DebiturService;
import com.motokredit.debitur.web.dto.CheckNikResponse;
import com.motokredit.debitur.web.dto.CreateDebiturRequest;
import com.motokredit.debitur.web.dto.DebiturListItemResponse;
import com.motokredit.debitur.web.dto.DebiturMutationResponse;
import com.motokredit.debitur.web.dto.DebiturResponse;
import com.motokredit.debitur.web.dto.SetAktifRequest;
import com.motokredit.debitur.web.dto.UpdateDebiturRequest;
import java.util.List;
import org.springframework.core.io.Resource;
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
@RequestMapping("/api/debitur")
public class DebiturController {

  private final DebiturService debiturService;
  private final MenuAccessService menuAccessService;
  private final ObjectMapper objectMapper;

  public DebiturController(
      DebiturService debiturService,
      MenuAccessService menuAccessService,
      ObjectMapper objectMapper) {
    this.debiturService = debiturService;
    this.menuAccessService = menuAccessService;
    this.objectMapper = objectMapper;
  }

  @GetMapping
  public ResponseEntity<List<DebiturListItemResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.NASABAH);
    return ResponseEntity.ok(debiturService.list());
  }

  /**
   * Picker nasabah untuk Module 3. Hak: NASABAH atau KREDIT.
   * Query: {@code q} (CIF/NIK/nama), {@code aktifOnly} default true.
   */
  @GetMapping("/lookup")
  public ResponseEntity<List<DebiturListItemResponse>> lookup(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String q,
      @RequestParam(defaultValue = "true") boolean aktifOnly) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.NASABAH, MenuCodes.KREDIT);
    return ResponseEntity.ok(debiturService.lookup(q, aktifOnly));
  }

  /** Cek NIK unik — dipanggil real-time dari form. Harus sebelum /{id}. */
  @GetMapping("/check-nik")
  public ResponseEntity<CheckNikResponse> checkNik(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam String nik,
      @RequestParam(required = false) Long excludeId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.NASABAH);
    return ResponseEntity.ok(debiturService.checkNik(nik, excludeId));
  }

  @GetMapping("/{id}")
  public ResponseEntity<DebiturResponse> get(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.NASABAH, MenuCodes.KREDIT);
    return ResponseEntity.ok(debiturService.get(id));
  }

  /** Binary foto nasabah/ktp/npwp untuk preview di UI. */
  @GetMapping("/{id}/foto/{jenis}")
  public ResponseEntity<Resource> getFoto(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @PathVariable String jenis) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.NASABAH, MenuCodes.KREDIT);
    String path = debiturService.resolveFotoPath(id, jenis);
    Resource resource = debiturService.loadFotoResource(id, jenis);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + jenis + "\"")
        .contentType(ImageMediaTypes.fromPathOrFilename(path))
        .body(resource);
  }

  /** Create tanpa file (smoke / API). {@code asDraft=true} → status DRAFT. */
  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<DebiturMutationResponse> createJson(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(defaultValue = "false") boolean asDraft,
      @RequestBody CreateDebiturRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.NASABAH);
    DebiturResponse created =
        debiturService.create(request, null, null, null, null, null, null, asDraft, actor(principal));
    String msg =
        asDraft
            ? "Draft nasabah disimpan. CIF: " + created.cif()
            : "Debitur berhasil ditambahkan. CIF: " + created.cif();
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new DebiturMutationResponse(msg, created));
  }

  /** Create + upload foto (wizard UI). */
  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<DebiturMutationResponse> createMultipart(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(defaultValue = "false") boolean asDraft,
      @RequestPart("data") String dataJson,
      @RequestPart(value = "fotoNasabah", required = false) MultipartFile fotoNasabah,
      @RequestPart(value = "fotoKtp", required = false) MultipartFile fotoKtp,
      @RequestPart(value = "fotoNpwp", required = false) MultipartFile fotoNpwp,
      @RequestPart(value = "fotoLokasiKtp", required = false) MultipartFile fotoLokasiKtp,
      @RequestPart(value = "fotoLokasiDom", required = false) MultipartFile fotoLokasiDom,
      @RequestPart(value = "fotoLokasiKantor", required = false) MultipartFile fotoLokasiKantor) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.NASABAH);
    CreateDebiturRequest request = parseCreate(dataJson);
    DebiturResponse created =
        debiturService.create(
            request,
            fotoNasabah,
            fotoKtp,
            fotoNpwp,
            fotoLokasiKtp,
            fotoLokasiDom,
            fotoLokasiKantor,
            asDraft,
            actor(principal));
    String msg =
        asDraft
            ? "Draft nasabah disimpan. CIF: " + created.cif()
            : "Debitur berhasil ditambahkan. CIF: " + created.cif();
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new DebiturMutationResponse(msg, created));
  }

  /** Update tanpa file. */
  @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<DebiturMutationResponse> updateJson(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestParam(defaultValue = "false") boolean asDraft,
      @RequestBody UpdateDebiturRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.NASABAH);
    return ResponseEntity.ok(
        debiturService.update(id, request, null, null, null, null, null, null, asDraft, actor(principal)));
  }

  /** Update + ganti foto (opsional). */
  @PutMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<DebiturMutationResponse> updateMultipart(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestParam(defaultValue = "false") boolean asDraft,
      @RequestPart("data") String dataJson,
      @RequestPart(value = "fotoNasabah", required = false) MultipartFile fotoNasabah,
      @RequestPart(value = "fotoKtp", required = false) MultipartFile fotoKtp,
      @RequestPart(value = "fotoNpwp", required = false) MultipartFile fotoNpwp,
      @RequestPart(value = "fotoLokasiKtp", required = false) MultipartFile fotoLokasiKtp,
      @RequestPart(value = "fotoLokasiDom", required = false) MultipartFile fotoLokasiDom,
      @RequestPart(value = "fotoLokasiKantor", required = false) MultipartFile fotoLokasiKantor) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.NASABAH);
    UpdateDebiturRequest request = parseUpdate(dataJson);
    return ResponseEntity.ok(
        debiturService.update(
            id,
            request,
            fotoNasabah,
            fotoKtp,
            fotoNpwp,
            fotoLokasiKtp,
            fotoLokasiDom,
            fotoLokasiKantor,
            asDraft,
            actor(principal)));
  }

  /** Soft nonaktif / aktifkan kembali — data tetap di DB. */
  @PutMapping("/{id}/aktif")
  public ResponseEntity<DebiturMutationResponse> setAktif(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody SetAktifRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.NASABAH);
    if (request.aktif() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Field aktif wajib diisi.");
    }
    DebiturResponse updated = debiturService.setAktif(id, request.aktif());
    String msg = request.aktif() ? "Debitur diaktifkan kembali." : "Debitur dinonaktifkan.";
    return ResponseEntity.ok(new DebiturMutationResponse(msg, updated));
  }

  private static UserAccount actor(AppUserDetails principal) {
    if (principal == null || principal.getUser() == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Sesi login tidak valid.");
    }
    return principal.getUser();
  }

  private CreateDebiturRequest parseCreate(String dataJson) {
    try {
      return objectMapper.readValue(dataJson, CreateDebiturRequest.class);
    } catch (Exception e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Payload data tidak valid.");
    }
  }

  private UpdateDebiturRequest parseUpdate(String dataJson) {
    try {
      return objectMapper.readValue(dataJson, UpdateDebiturRequest.class);
    } catch (Exception e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Payload data tidak valid.");
    }
  }
}
