package com.motokredit.agunan.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.agunan.service.AgunanService;
import com.motokredit.agunan.web.dto.AgunanListItemResponse;
import com.motokredit.agunan.web.dto.AgunanMutationResponse;
import com.motokredit.agunan.web.dto.AgunanResponse;
import com.motokredit.agunan.web.dto.CreateAgunanRequest;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.common.web.ApiException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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

  public AgunanController(
      AgunanService agunanService,
      MenuAccessService menuAccessService,
      ObjectMapper objectMapper) {
    this.agunanService = agunanService;
    this.menuAccessService = menuAccessService;
    this.objectMapper = objectMapper;
  }

  @GetMapping
  public ResponseEntity<List<AgunanListItemResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) Long loanContractId) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.AGUNAN, MenuCodes.KREDIT);
    return ResponseEntity.ok(agunanService.list(loanContractId));
  }

  @GetMapping("/{id}")
  public ResponseEntity<AgunanResponse> get(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.AGUNAN, MenuCodes.KREDIT);
    return ResponseEntity.ok(agunanService.get(id));
  }

  /** Create tanpa foto (smoke / API). */
  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<AgunanMutationResponse> createJson(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody CreateAgunanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.AGUNAN);
    AgunanResponse created = agunanService.create(request, null);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new AgunanMutationResponse("Agunan berhasil ditambahkan.", created));
  }

  /** Create + upload foto (UI) — tanpa GPS. */
  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<AgunanMutationResponse> createMultipart(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestPart("data") String dataJson,
      @RequestPart(value = "foto", required = false) MultipartFile[] foto) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.AGUNAN);
    CreateAgunanRequest request = parseCreate(dataJson);
    AgunanResponse created = agunanService.create(request, foto);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new AgunanMutationResponse("Agunan berhasil ditambahkan.", created));
  }

  private CreateAgunanRequest parseCreate(String dataJson) {
    try {
      return objectMapper.readValue(dataJson, CreateAgunanRequest.class);
    } catch (Exception e) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Payload data tidak valid.");
    }
  }
}
