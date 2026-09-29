package com.motokredit.master.parameter.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.master.parameter.service.ParameterService;
import com.motokredit.master.parameter.web.dto.AutoDebetResponse;
import com.motokredit.master.parameter.web.dto.HariLiburResponse;
import com.motokredit.master.parameter.web.dto.JtoResponse;
import com.motokredit.master.parameter.web.dto.KolektibilitasResponse;
import com.motokredit.master.parameter.web.dto.ParameterMutationResponse;
import com.motokredit.master.parameter.web.dto.PelunasanResponse;
import com.motokredit.master.parameter.web.dto.UpdateAutoDebetRequest;
import com.motokredit.master.parameter.web.dto.UpdateHariLiburRequest;
import com.motokredit.master.parameter.web.dto.UpdateJtoRequest;
import com.motokredit.master.parameter.web.dto.UpdateKolektibilitasRequest;
import com.motokredit.master.parameter.web.dto.UpdatePelunasanRequest;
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
  private final MenuAccessService menuAccessService;

  public ParameterController(ParameterService parameterService, MenuAccessService menuAccessService) {
    this.parameterService = parameterService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping("/auto-debet")
  public ResponseEntity<AutoDebetResponse> getAutoDebet(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_AUTO_DEBET);
    return ResponseEntity.ok(parameterService.getAutoDebet());
  }

  @PutMapping("/auto-debet")
  public ResponseEntity<ParameterMutationResponse> putAutoDebet(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateAutoDebetRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_AUTO_DEBET);
    AutoDebetResponse data = parameterService.updateAutoDebet(request);
    return ResponseEntity.ok(new ParameterMutationResponse(
        "Pengaturan auto debet disimpan. Berlaku untuk kredit yang disetujui setelah ini.",
        data));
  }

  @GetMapping("/jto")
  public ResponseEntity<JtoResponse> getJto(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_JADWAL_KREDIT);
    return ResponseEntity.ok(parameterService.getJto());
  }

  @PutMapping("/jto")
  public ResponseEntity<ParameterMutationResponse> putJto(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateJtoRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_JADWAL_KREDIT);
    JtoResponse data = parameterService.updateJto(request);
    return ResponseEntity.ok(new ParameterMutationResponse("Pengaturan JTO disimpan.", data));
  }

  @GetMapping("/hari-libur")
  public ResponseEntity<HariLiburResponse> getHariLibur(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_HARI_LIBUR);
    return ResponseEntity.ok(parameterService.getHariLibur());
  }

  @PutMapping("/hari-libur")
  public ResponseEntity<ParameterMutationResponse> putHariLibur(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateHariLiburRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_HARI_LIBUR);
    HariLiburResponse data = parameterService.updateHariLibur(request);
    return ResponseEntity.ok(new ParameterMutationResponse(
        "Pengaturan hari libur disimpan.", data));
  }

  @GetMapping("/kolektibilitas")
  public ResponseEntity<KolektibilitasResponse> getKolek(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KOLEKTIBILITAS);
    return ResponseEntity.ok(parameterService.getKolektibilitas());
  }

  @PutMapping("/kolektibilitas")
  public ResponseEntity<ParameterMutationResponse> putKolek(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateKolektibilitasRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_KOLEKTIBILITAS);
    KolektibilitasResponse data = parameterService.updateKolektibilitas(request);
    return ResponseEntity.ok(new ParameterMutationResponse(
        "Pengaturan kolektibilitas disimpan. Berlaku segera untuk semua kontrak.",
        data));
  }

  @GetMapping("/pelunasan-dipercepat")
  public ResponseEntity<PelunasanResponse> getPelunasan(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PELUNASAN);
    return ResponseEntity.ok(parameterService.getPelunasan());
  }

  @PutMapping("/pelunasan-dipercepat")
  public ResponseEntity<ParameterMutationResponse> putPelunasan(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdatePelunasanRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.MASTER_PELUNASAN);
    PelunasanResponse data = parameterService.updatePelunasan(request);
    return ResponseEntity.ok(new ParameterMutationResponse(
        "Pengaturan pelunasan dipercepat disimpan.", data));
  }
}
