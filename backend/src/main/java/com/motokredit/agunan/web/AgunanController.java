package com.motokredit.agunan.web;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.agunan.service.AgunanService;
import com.motokredit.agunan.web.dto.AgunanGandaCheckResponse;
import com.motokredit.agunan.web.dto.AgunanListItemResponse;
import com.motokredit.agunan.web.dto.AgunanMutationResponse;
import com.motokredit.agunan.web.dto.AgunanResponse;
import com.motokredit.agunan.web.dto.CreateAgunanRequest;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.common.web.ImageMediaTypes;
import java.util.Collections;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/agunan")
public class AgunanController {

  private final AgunanService agunanService;
  private final MenuAccessService menuAccessService;
  private final ObjectMapper objectMapper;
  private final LaporanScopeService laporanScopeService;

  public AgunanController(
      AgunanService agunanService,
      MenuAccessService menuAccessService,
      ObjectMapper objectMapper,
      LaporanScopeService laporanScopeService) {
    this.agunanService = agunanService;
    this.menuAccessService = menuAccessService;
    this.objectMapper = objectMapper;
    this.laporanScopeService = laporanScopeService;
  }

  @GetMapping
  public ResponseEntity<List<AgunanListItemResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) Long loanContractId,
      @RequestParam(required = false) String cabang) {
    UserAccount user = principal.getUser();
    menuAccessService.requireAnyMenu(user, MenuCodes.AGUNAN, MenuCodes.KREDIT);
    List<String> scope = laporanScopeService.resolveScope(user);
    String filter = scope.isEmpty() ? null : resolveCabangFilter(user, cabang, scope);
    return ResponseEntity.ok(agunanService.list(loanContractId, filter, scope));
  }

  /**
   * Cek agunan ganda sebelum simpan. Tidak mengubah data dan tidak menolak simpan.
   * {@code excludeId} mengabaikan agunan yang sedang diedit.
   */
  @GetMapping("/cek-ganda")
  public ResponseEntity<AgunanGandaCheckResponse> cekGanda(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String nomorRangka,
      @RequestParam(required = false) String nomorMesin,
      @RequestParam(required = false) String bpkbNomor,
      @RequestParam(required = false) Long excludeId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.AGUNAN);
    return ResponseEntity.ok(
        agunanService.cekGanda(nomorRangka, nomorMesin, bpkbNomor, excludeId));
  }

  @GetMapping("/{id}")
  public ResponseEntity<AgunanResponse> get(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.AGUNAN, MenuCodes.KREDIT);
    return ResponseEntity.ok(agunanService.get(id));
  }

  /** Create tanpa foto (smoke / API). {@code asDraft=true} → status DRAFT. */
  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<AgunanMutationResponse> createJson(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody CreateAgunanRequest request,
      @RequestParam(defaultValue = "false") boolean asDraft) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.AGUNAN);
    AgunanResponse created = agunanService.create(request, null, asDraft, principal.getUser());
    String msg = asDraft ? "Draft agunan disimpan." : "Agunan berhasil ditambahkan.";
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new AgunanMutationResponse(msg, created));
  }

  /** Create + upload foto (UI) — tanpa GPS. */
  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<AgunanMutationResponse> createMultipart(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestPart("data") String dataJson,
      @RequestPart(value = "foto", required = false) MultipartFile[] foto,
      @RequestParam(defaultValue = "false") boolean asDraft) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.AGUNAN);
    CreateAgunanRequest request = parseCreate(dataJson);
    AgunanResponse created = agunanService.create(request, foto, asDraft, principal.getUser());
    String msg = asDraft ? "Draft agunan disimpan." : "Agunan berhasil ditambahkan.";
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new AgunanMutationResponse(msg, created));
  }

  /** Update tanpa foto baru (JSON). */
  @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<AgunanMutationResponse> updateJson(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody CreateAgunanRequest request,
      @RequestParam(defaultValue = "false") boolean asDraft) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.AGUNAN);
    return ResponseEntity.ok(
        agunanService.update(id, request, null, null, asDraft, actor(principal)));
  }

  /** Update + foto foto baru + hapus foto (opsional). */
  @PutMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<AgunanMutationResponse> updateMultipart(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestPart("data") String dataJson,
      @RequestPart(value = "foto", required = false) MultipartFile[] foto,
      @RequestPart(value = "hapusFotoIds", required = false) String hapusFotoIdsJson,
      @RequestParam(defaultValue = "false") boolean asDraft) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.AGUNAN);
    CreateAgunanRequest request = parseCreate(dataJson);
    List<Long> hapusIds = parseHapusFotoIds(hapusFotoIdsJson);
    return ResponseEntity.ok(
        agunanService.update(id, request, foto, hapusIds, asDraft, actor(principal)));
  }

  private static UserAccount actor(AppUserDetails principal) {
    if (principal == null || principal.getUser() == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Sesi login tidak valid.");
    }
    return principal.getUser();
  }

  @DeleteMapping("/{id}/foto/{fotoId}")
  public ResponseEntity<Void> deleteFoto(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @PathVariable Long fotoId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.AGUNAN);
    agunanService.deleteFoto(id, fotoId);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}/foto/{fotoId}")
  public ResponseEntity<Resource> getFoto(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @PathVariable Long fotoId) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.AGUNAN, MenuCodes.KREDIT);
    Resource resource = agunanService.loadFotoResource(id, fotoId);
    String filename = agunanService.fotoOriginalFilename(id, fotoId);
    String storedPath = agunanService.fotoFilePath(id, fotoId);
    return ResponseEntity.ok()
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            "inline; filename=\"" + (filename != null ? filename : "foto") + "\"")
        .contentType(ImageMediaTypes.fromPathOrFilename(storedPath != null ? storedPath : filename))
        .body(resource);
  }

  private CreateAgunanRequest parseCreate(String dataJson) {
    try {
      return objectMapper.readValue(dataJson, CreateAgunanRequest.class);
    } catch (Exception e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Payload data tidak valid.");
    }
  }

  private String resolveCabangFilter(UserAccount user, String cabang, List<String> scope) {
    if (cabang == null || cabang.isBlank()) {
      String def = laporanScopeService.defaultFilterCabang(user);
      return def != null ? def : scope.get(0);
    }
    String kode = cabang.trim();
    if (LaporanScopeService.KODE_KONSOL.equals(kode)) {
      if (!laporanScopeService.hasKonsol000(user)) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Mode 000 tidak ada di scope Master Laporan.");
      }
      return kode;
    }
    if (!laporanScopeService.inScope(user, kode)) {
      throw new ApiException(HttpStatus.FORBIDDEN, "Cabang di luar scope Master Laporan.");
    }
    return kode;
  }

  private List<Long> parseHapusFotoIds(String json) {
    if (json == null || json.isBlank()) {
      return Collections.emptyList();
    }
    try {
      return objectMapper.readValue(json, new TypeReference<List<Long>>() {});
    } catch (Exception e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "hapusFotoIds tidak valid.");
    }
  }
}
