package com.motokredit.edge.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.edge.service.EdgeConnectionService;
import com.motokredit.edge.web.dto.EdgeConnectionSettingsResponse;
import com.motokredit.edge.web.dto.UpdateEdgeConnectionRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/edge/connection")
public class EdgeConnectionController {

  private final EdgeConnectionService service;

  public EdgeConnectionController(EdgeConnectionService service) {
    this.service = service;
  }

  @GetMapping
  public ResponseEntity<EdgeConnectionSettingsResponse> get(
      @AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.get(principal.getUser()));
  }

  @PutMapping
  public ResponseEntity<EdgeConnectionSettingsResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody UpdateEdgeConnectionRequest request) {
    return ResponseEntity.ok(service.update(principal.getUser(), request));
  }

  @PostMapping("/run-now")
  public ResponseEntity<EdgeConnectionSettingsResponse> runNow(
      @AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.runNow(principal.getUser()));
  }
}
