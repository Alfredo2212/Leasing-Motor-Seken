package com.motokredit.master.kredit.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.web.dto.MessageResponse;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.kredit.service.MasterKreditJenisBiayaService;
import com.motokredit.master.kredit.web.dto.MasterKreditJenisBiayaMutationResponse;
import com.motokredit.master.kredit.web.dto.MasterKreditJenisBiayaResponse;
import com.motokredit.master.kredit.web.dto.SetJenisBiayaAktifRequest;
import com.motokredit.master.kredit.web.dto.UpsertMasterKreditJenisBiayaRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/master/kredit")
public class MasterKreditController {

  private final MasterKreditJenisBiayaService jenisBiayaService;
  private final MenuAccessService menuAccessService;

  public MasterKreditController(
      MasterKreditJenisBiayaService jenisBiayaService, MenuAccessService menuAccessService) {
    this.jenisBiayaService = jenisBiayaService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/jenis-biaya")
  public ResponseEntity<List<MasterKreditJenisBiayaResponse>> listJenis(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(value = "aktif", required = false) Boolean aktif) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.MASTER_KREDIT, MenuCodes.KREDIT);
    boolean aktifOnly = Boolean.TRUE.equals(aktif);
    return ResponseEntity.ok(jenisBiayaService.list(aktifOnly));
  }

  @PostMapping("/jenis-biaya")
  public ResponseEntity<MasterKreditJenisBiayaMutationResponse> createJenis(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody UpsertMasterKreditJenisBiayaRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    MasterKreditJenisBiayaResponse created = jenisBiayaService.create(request);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new MasterKreditJenisBiayaMutationResponse("Jenis biaya berhasil ditambah.", created));
  }

  @PutMapping("/jenis-biaya/{id}")
  public ResponseEntity<MasterKreditJenisBiayaMutationResponse> updateJenis(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody UpsertMasterKreditJenisBiayaRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    MasterKreditJenisBiayaResponse updated = jenisBiayaService.update(id, request);
    return ResponseEntity.ok(
        new MasterKreditJenisBiayaMutationResponse("Jenis biaya berhasil diubah.", updated));
  }

  @PutMapping("/jenis-biaya/{id}/aktif")
  public ResponseEntity<MasterKreditJenisBiayaMutationResponse> setJenisAktif(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable Long id,
      @RequestBody SetJenisBiayaAktifRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    if (request == null || request.aktif() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Status aktif wajib diisi.");
    }
    MasterKreditJenisBiayaResponse updated =
        jenisBiayaService.setAktif(id, request.aktif());
    String msg =
        request.aktif()
            ? "Jenis biaya berhasil diaktifkan kembali."
            : "Jenis biaya berhasil dinonaktifkan.";
    return ResponseEntity.ok(new MasterKreditJenisBiayaMutationResponse(msg, updated));
  }

  @DeleteMapping("/jenis-biaya/{id}")
  public ResponseEntity<MessageResponse> deleteJenis(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    jenisBiayaService.delete(id);
    return ResponseEntity.ok(new MessageResponse("Jenis biaya berhasil dihapus."));
  }
}
