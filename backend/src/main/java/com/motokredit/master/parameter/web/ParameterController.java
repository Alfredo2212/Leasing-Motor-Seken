package com.motokredit.master.parameter.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.parameter.service.KolektibilitasPpkaService;
import com.motokredit.master.parameter.service.ParameterService;
import com.motokredit.master.parameter.web.dto.AutoDebetResponse;
import com.motokredit.master.parameter.web.dto.HariLiburResponse;
import com.motokredit.master.parameter.web.dto.JtoResponse;
import com.motokredit.master.parameter.web.dto.KolektibilitasPpkaMutationResponse;
import com.motokredit.master.parameter.web.dto.KolektibilitasPpkaResponse;
import com.motokredit.master.parameter.web.dto.KolektibilitasResponse;
import com.motokredit.master.parameter.web.dto.ParameterMutationResponse;
import com.motokredit.master.parameter.web.dto.PelunasanResponse;
import com.motokredit.master.parameter.web.dto.PeringatanKreditResponse;
import com.motokredit.master.parameter.web.dto.UpdateAutoDebetRequest;
import com.motokredit.master.parameter.web.dto.UpdateHariLiburRequest;
import com.motokredit.master.parameter.web.dto.UpdateJtoRequest;
import com.motokredit.master.parameter.web.dto.UpdateKolektibilitasPpkaRequest;
import com.motokredit.master.parameter.web.dto.UpdateKolektibilitasRequest;
import com.motokredit.master.parameter.web.dto.UpdatePelunasanRequest;
import com.motokredit.master.parameter.web.dto.UpdatePeringatanKreditRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master/parameter")
public class ParameterController {

  private final ParameterService parameterService;
  private final KolektibilitasPpkaService ppkaService;
  private final MenuAccessService menuAccessService;

  public ParameterController(
      ParameterService parameterService,
      KolektibilitasPpkaService ppkaService,
      MenuAccessService menuAccessService) {
    this.parameterService = parameterService;
    this.ppkaService = ppkaService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/auto-debet")
  public ResponseEntity<AutoDebetResponse> getAutoDebet(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    return ResponseEntity.ok(parameterService.getAutoDebet());
  }

  @PutMapping("/auto-debet")
  public ResponseEntity<ParameterMutationResponse> putAutoDebet(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateAutoDebetRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    AutoDebetResponse data = parameterService.updateAutoDebet(request);
    return ResponseEntity.ok(new ParameterMutationResponse(
        "Pengaturan auto debet disimpan. Berlaku untuk kredit yang disetujui setelah ini.",
        data));
  }

  @GetMapping("/jto")
  public ResponseEntity<JtoResponse> getJto(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    return ResponseEntity.ok(parameterService.getJto());
  }

  @PutMapping("/jto")
  public ResponseEntity<ParameterMutationResponse> putJto(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateJtoRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    JtoResponse data = parameterService.updateJto(request);
    return ResponseEntity.ok(new ParameterMutationResponse("Pengaturan JTO disimpan.", data));
  }

  @GetMapping("/hari-libur")
  public ResponseEntity<HariLiburResponse> getHariLibur(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_OPERASIONAL);
    return ResponseEntity.ok(parameterService.getHariLibur());
  }

  @PutMapping("/hari-libur")
  public ResponseEntity<ParameterMutationResponse> putHariLibur(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateHariLiburRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_OPERASIONAL);
    HariLiburResponse data = parameterService.updateHariLibur(request);
    return ResponseEntity.ok(new ParameterMutationResponse(
        "Pengaturan hari libur disimpan.", data));
  }

  @GetMapping("/kolektibilitas")
  public ResponseEntity<KolektibilitasResponse> getKolek(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    return ResponseEntity.ok(parameterService.getKolektibilitas());
  }

  @PutMapping("/kolektibilitas")
  public ResponseEntity<ParameterMutationResponse> putKolek(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateKolektibilitasRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    KolektibilitasResponse data = parameterService.updateKolektibilitas(request);
    return ResponseEntity.ok(new ParameterMutationResponse(
        "Pengaturan kolektibilitas disimpan. Berlaku segera untuk semua kontrak.",
        data));
  }

  /** Mapping PPKA 3 leaf — sub-resource Kolektabilitas. */
  @GetMapping("/kolektibilitas/ppka")
  public ResponseEntity<KolektibilitasPpkaResponse> getPpka(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    return ResponseEntity.ok(ppkaService.get());
  }

  @PutMapping("/kolektibilitas/ppka")
  public ResponseEntity<KolektibilitasPpkaMutationResponse> updatePpka(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody UpdateKolektibilitasPpkaRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    KolektibilitasPpkaResponse updated = ppkaService.update(request);
    return ResponseEntity.ok(
        new KolektibilitasPpkaMutationResponse("Mapping PPKA berhasil disimpan.", updated));
  }

  @GetMapping("/pelunasan-dipercepat")
  public ResponseEntity<PelunasanResponse> getPelunasan(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    return ResponseEntity.ok(parameterService.getPelunasan());
  }

  @PutMapping("/pelunasan-dipercepat")
  public ResponseEntity<ParameterMutationResponse> putPelunasan(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdatePelunasanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    PelunasanResponse data = parameterService.updatePelunasan(request);
    return ResponseEntity.ok(new ParameterMutationResponse(
        "Pengaturan pelunasan dipercepat disimpan.", data));
  }

  @GetMapping("/peringatan-kredit")
  public ResponseEntity<PeringatanKreditResponse> getPeringatanKredit(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    return ResponseEntity.ok(parameterService.getPeringatanKredit());
  }

  @PutMapping("/peringatan-kredit")
  public ResponseEntity<ParameterMutationResponse> putPeringatanKredit(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdatePeringatanKreditRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KREDIT);
    PeringatanKreditResponse data = parameterService.updatePeringatanKredit(request);
    return ResponseEntity.ok(new ParameterMutationResponse(
        "Pengaturan peringatan kredit disimpan.", data));
  }
}
