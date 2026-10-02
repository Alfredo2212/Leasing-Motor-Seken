package com.motokredit.audit.web;

import com.motokredit.audit.service.InterfaceAuditService;
import com.motokredit.audit.web.dto.InterfaceAuditRequest;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.web.dto.MessageResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint tulis audit interface. Semua user terautentikasi boleh menulis; melihat log tetap
 * digate menu {@code AUDIT_LOG_INTERFACE}.
 */
@RestController
@RequestMapping("/api/audit")
public class InterfaceAuditController {

  private final InterfaceAuditService interfaceAuditService;

  public InterfaceAuditController(InterfaceAuditService interfaceAuditService) {
    this.interfaceAuditService = interfaceAuditService;
  }

  @PostMapping("/interface")
  public ResponseEntity<MessageResponse> record(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody InterfaceAuditRequest request) {
    interfaceAuditService.record(principal, request);
    return ResponseEntity.ok(new MessageResponse("OK"));
  }
}
