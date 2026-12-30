package com.motokredit.suratpk.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.suratpk.service.SuratPkMappingService;
import com.motokredit.suratpk.web.dto.SuratPkDtos.Mapping;
import com.motokredit.suratpk.web.dto.SuratPkDtos.MappingSimpanRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master/kredit/surat-pk")
public class SuratPkMappingController {

  private final SuratPkMappingService service;

  public SuratPkMappingController(SuratPkMappingService service) {
    this.service = service;
  }

  @GetMapping
  public ResponseEntity<Mapping> baca(@AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.baca(principal.getUser()));
  }

  @PutMapping
  public ResponseEntity<Mapping> simpan(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody MappingSimpanRequest request) {
    return ResponseEntity.ok(service.simpan(principal.getUser(), request));
  }
}
