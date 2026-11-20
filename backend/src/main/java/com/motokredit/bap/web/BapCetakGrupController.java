package com.motokredit.bap.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.bap.service.BapCetakGrupService;
import com.motokredit.bap.web.dto.BapDtos.GrupRequest;
import com.motokredit.bap.web.dto.BapDtos.GrupResponse;
import com.motokredit.bap.web.dto.BapDtos.UserOption;
import java.util.List;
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
@RequestMapping("/api/master/pengajuan-kredit")
public class BapCetakGrupController {

  private final BapCetakGrupService service;

  public BapCetakGrupController(BapCetakGrupService service) {
    this.service = service;
  }

  @GetMapping("/users")
  public ResponseEntity<List<UserOption>> users(@AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.users(principal.getUser()));
  }

  @GetMapping("/grup")
  public ResponseEntity<List<GrupResponse>> list(@AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.list(principal.getUser()));
  }

  @PostMapping("/grup")
  public ResponseEntity<GrupResponse> create(
      @AuthenticationPrincipal AppUserDetails principal, @RequestBody GrupRequest request) {
    return ResponseEntity.ok(service.create(principal.getUser(), request));
  }

  @PutMapping("/grup/{id}")
  public ResponseEntity<GrupResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable long id,
      @RequestBody GrupRequest request) {
    return ResponseEntity.ok(service.update(principal.getUser(), id, request));
  }

  @DeleteMapping("/grup/{id}")
  public ResponseEntity<Void> delete(
      @AuthenticationPrincipal AppUserDetails principal, @PathVariable long id) {
    service.delete(principal.getUser(), id);
    return ResponseEntity.noContent().build();
  }
}
