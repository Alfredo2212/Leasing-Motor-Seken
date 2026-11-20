package com.motokredit.kehadiran.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.kehadiran.service.KehadiranPointService;
import com.motokredit.kehadiran.web.dto.KehadiranPointMutationResponse;
import com.motokredit.kehadiran.web.dto.KehadiranPointResponse;
import com.motokredit.kehadiran.web.dto.UpdateKehadiranPointRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master/kehadiran")
public class KehadiranPointController {

  private final KehadiranPointService service;

  public KehadiranPointController(KehadiranPointService service) {
    this.service = service;
  }

  @GetMapping
  public ResponseEntity<List<KehadiranPointResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.list(principal.getUser()));
  }

  @GetMapping("/default")
  public ResponseEntity<KehadiranPointResponse> getDefault(
      @AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.getDefault(principal.getUser()));
  }

  @PutMapping("/default")
  public ResponseEntity<KehadiranPointMutationResponse> updateDefault(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateKehadiranPointRequest request) {
    return ResponseEntity.ok(service.updateDefault(principal.getUser(), request));
  }
}
