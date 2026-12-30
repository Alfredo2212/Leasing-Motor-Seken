package com.motokredit.addon.web;

import com.motokredit.addon.service.AddonService;
import com.motokredit.addon.web.dto.AddonDtos.AktivasiRequest;
import com.motokredit.addon.web.dto.AddonDtos.Hasil;
import com.motokredit.addon.web.dto.AddonDtos.Ringkasan;
import com.motokredit.auth.security.AppUserDetails;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/setting/addon")
public class AddonController {

  private final AddonService service;

  public AddonController(AddonService service) {
    this.service = service;
  }

  @GetMapping
  public ResponseEntity<Ringkasan> ringkasan(@AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.ringkasan(principal.getUser()));
  }

  @PostMapping("/lisensi")
  public ResponseEntity<Hasil> aktifkan(
      @AuthenticationPrincipal AppUserDetails principal, @RequestBody AktivasiRequest request) {
    return ResponseEntity.ok(service.aktifkan(principal.getUser(), request.token()));
  }

  @PostMapping("/paket")
  public ResponseEntity<Hasil> pasang(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestPart(value = "file", required = false) MultipartFile file) {
    return ResponseEntity.ok(service.pasang(principal.getUser(), file));
  }
}
