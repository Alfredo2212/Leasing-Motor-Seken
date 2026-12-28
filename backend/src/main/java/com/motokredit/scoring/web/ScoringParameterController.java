package com.motokredit.scoring.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.scoring.model.ScoringParameterData;
import com.motokredit.scoring.service.ScoringParameterService;
import com.motokredit.scoring.web.dto.ScoringDtos.ParameterResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master/scoring-parameter")
public class ScoringParameterController {

  private final ScoringParameterService service;

  public ScoringParameterController(ScoringParameterService service) {
    this.service = service;
  }

  @GetMapping
  public ResponseEntity<ParameterResponse> get(
      @AuthenticationPrincipal AppUserDetails principal) {
    return ResponseEntity.ok(service.get(principal.getUser()));
  }

  @PutMapping
  public ResponseEntity<ParameterResponse> update(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestBody ScoringParameterData data) {
    return ResponseEntity.ok(service.update(principal.getUser(), data));
  }
}
