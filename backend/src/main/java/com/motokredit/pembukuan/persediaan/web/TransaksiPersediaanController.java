package com.motokredit.pembukuan.persediaan.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import com.motokredit.common.web.ImageMediaTypes;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.pembukuan.persediaan.service.TransaksiPersediaanService;
import com.motokredit.pembukuan.persediaan.web.dto.ConvertPersediaanRequest;
import com.motokredit.pembukuan.persediaan.web.dto.CreatePersediaanRequest;
import com.motokredit.pembukuan.persediaan.web.dto.PostPersediaanMutasiRequest;
import com.motokredit.pembukuan.persediaan.web.dto.PersediaanConvertTitipanResponse;
import com.motokredit.pembukuan.persediaan.web.dto.PersediaanIndukResponse;
import com.motokredit.pembukuan.persediaan.web.dto.PersediaanListItemResponse;
import com.motokredit.pembukuan.persediaan.web.dto.PersediaanMutationResponse;
import com.motokredit.pembukuan.persediaan.web.dto.TransaksiPersediaanResponse;
import com.motokredit.pembukuan.persediaan.web.dto.UpdatePersediaanRequest;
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
@RequestMapping("/api/pembukuan/persediaan")
public class TransaksiPersediaanController {

  private final TransaksiPersediaanService persediaanService;
  private final MenuAccessService menuAccessService;
  private final ObjectMapper objectMapper;

  public TransaksiPersediaanController(
      TransaksiPersediaanService persediaanService,
      MenuAccessService menuAccessService,
      ObjectMapper objectMapper) {
    this.persediaanService = persediaanService;
    this.menuAccessService = menuAccessService;
    this.objectMapper = objectMapper;
  }

  /** Status induk COA yang sudah disimpan. Cukup menu transaksi, bukan menu Master Pembukuan. */
  @GetMapping("/induk")
  public ResponseEntity<PersediaanIndukResponse> induk(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
    return ResponseEntity.ok(persediaanService.indukStatus());
  }

  @GetMapping("/debet-options")
  public ResponseEntity<List<CoaNodeResponse>> debetOptions(
      @AuthenticationPrincipal AppUserDetails principal, @RequestParam String jenis) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
    return ResponseEntity.ok(persediaanService.listDebetOptions(jenis));
  }

  @GetMapping("/kredit-options")
  public ResponseEntity<List<CoaNodeResponse>> kreditOptions(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
    return ResponseEntity.ok(persediaanService.listKreditOptions());
  }

  @GetMapping
  public ResponseEntity<List<PersediaanListItemResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) String jenis,
      @RequestParam(required = false) String status) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
    return ResponseEntity.ok(persediaanService.list(jenis, status));
  }

  @GetMapping("/convert-titipan")
  public ResponseEntity<PersediaanConvertTitipanResponse> convertTitipan(
      @AuthenticationPrincipal AppUserDetails principal, @RequestParam Long loanContractId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
    return ResponseEntity.ok(persediaanService.lookupConvertTitipan(loanContractId));
  }

  @GetMapping("/{id}")
  public ResponseEntity<TransaksiPersediaanResponse> get(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
    return ResponseEntity.ok(persediaanService.get(id));
  }

  @GetMapping("/{id}/foto/{fotoId}")
  public ResponseEntity<Resource> foto(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @PathVariable Long fotoId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
    Resource resource = persediaanService.loadFoto(id, fotoId);
    return ResponseEntity.ok()
        .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
        .contentType(ImageMediaTypes.fromPathOrFilename(resource.getFilename()))
        .body(resource);
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<PersediaanMutationResponse> createJson(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody CreatePersediaanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(persediaanService.create(principal.getUser(), request, null));
  }

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<PersediaanMutationResponse> createMultipart(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestPart("data") String dataJson,
      @RequestPart(value = "foto", required = false) MultipartFile[] foto) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
    CreatePersediaanRequest request = parseCreate(dataJson);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(persediaanService.create(principal.getUser(), request, foto));
  }

  @PutMapping(path = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<PersediaanMutationResponse> updateJson(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody UpdatePersediaanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
    return ResponseEntity.ok(persediaanService.update(principal.getUser(), id, request, null));
  }

  @PutMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<PersediaanMutationResponse> updateMultipart(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestPart("data") String dataJson,
      @RequestPart(value = "foto", required = false) MultipartFile[] foto) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
    UpdatePersediaanRequest request = parseUpdate(dataJson);
    return ResponseEntity.ok(persediaanService.update(principal.getUser(), id, request, foto));
  }

  @PostMapping(path = "/{id}/mutasi", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<PersediaanMutationResponse> mutasi(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody PostPersediaanMutasiRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
    return ResponseEntity.ok(persediaanService.postMutasi(principal.getUser(), id, request));
  }

  @PostMapping(path = "/{id}/convert", consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<PersediaanMutationResponse> convert(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody ConvertPersediaanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.PEMBUKUAN_PERSEDIAAN);
    return ResponseEntity.ok(persediaanService.convert(principal.getUser(), id, request));
  }

  private CreatePersediaanRequest parseCreate(String dataJson) {
    try {
      return objectMapper.readValue(dataJson, CreatePersediaanRequest.class);
    } catch (Exception e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Data Persediaan tidak valid.");
    }
  }

  private UpdatePersediaanRequest parseUpdate(String dataJson) {
    try {
      return objectMapper.readValue(dataJson, UpdatePersediaanRequest.class);
    } catch (Exception e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Data pengkinian Persediaan tidak valid.");
    }
  }
}
