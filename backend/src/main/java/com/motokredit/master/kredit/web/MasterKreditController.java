package com.motokredit.master.kredit.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.web.dto.MessageResponse;
import com.motokredit.master.kredit.service.MasterKreditJenisBiayaService;
import com.motokredit.master.kredit.service.MasterKreditPpkaService;
import com.motokredit.master.kredit.web.dto.MasterKreditJenisBiayaMutationResponse;
import com.motokredit.master.kredit.web.dto.MasterKreditJenisBiayaResponse;
import com.motokredit.master.kredit.web.dto.MasterKreditPpkaMutationResponse;
import com.motokredit.master.kredit.web.dto.MasterKreditPpkaResponse;
import com.motokredit.master.kredit.web.dto.UpdateMasterKreditPpkaRequest;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master/kredit")
public class MasterKreditController {

  private final MasterKreditPpkaService ppkaService;
  private final MasterKreditJenisBiayaService jenisBiayaService;
  private final MenuAccessService menuAccessService;

  public MasterKreditController(
      MasterKreditPpkaService ppkaService,
      MasterKreditJenisBiayaService jenisBiayaService,
      MenuAccessService menuAccessService) {
    this.ppkaService = ppkaService;
    this.jenisBiayaService = jenisBiayaService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/jenis-biaya")
  public ResponseEntity<List<MasterKreditJenisBiayaResponse>> listJenis(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireAnyMenu(
        principal.getUser(), MenuCodes.MASTER_KREDIT, MenuCodes.KREDIT);
    return ResponseEntity.ok(jenisBiayaService.list());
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

  @DeleteMapping("/jenis-biaya/{id}")
  public ResponseEntity<MessageResponse> deleteJenis(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable Long id) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    jenisBiayaService.delete(id);
    return ResponseEntity.ok(new MessageResponse("Jenis biaya berhasil dihapus."));
  }

  /** Mapping PPKA 3 leaf — §12.15 G. */
  @GetMapping("/ppka")
  public ResponseEntity<MasterKreditPpkaResponse> getPpka(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    return ResponseEntity.ok(ppkaService.get());
  }

  @PutMapping("/ppka")
  public ResponseEntity<MasterKreditPpkaMutationResponse> updatePpka(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody UpdateMasterKreditPpkaRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    MasterKreditPpkaResponse updated = ppkaService.update(request);
    return ResponseEntity.ok(
        new MasterKreditPpkaMutationResponse("Mapping PPKA berhasil disimpan.", updated));
  }
}
