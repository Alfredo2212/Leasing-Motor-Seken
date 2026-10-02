package com.motokredit.audit.web;

import com.motokredit.access.service.MenuAccessService;
import com.motokredit.audit.AuditLogKind;
import com.motokredit.audit.service.AuditLogFileService;
import com.motokredit.audit.web.dto.AuditLogContentResponse;
import com.motokredit.auth.security.AppUserDetails;
import java.time.LocalDate;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit/logs")
public class AuditLogController {

  private final MenuAccessService menuAccessService;
  private final AuditLogFileService auditLogFileService;

  public AuditLogController(
      MenuAccessService menuAccessService, AuditLogFileService auditLogFileService) {
    this.menuAccessService = menuAccessService;
    this.auditLogFileService = auditLogFileService;
  }

  @GetMapping
  public ResponseEntity<AuditLogContentResponse> read(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("kind") String kindParam,
      @RequestParam(value = "date", required = false) String dateParam) {
    AuditLogKind kind = AuditLogKind.fromParam(kindParam);
    menuAccessService.requireMenu(principal.getUser(), kind.menuCode());
    LocalDate date = AuditLogFileService.parseDate(dateParam);
    return ResponseEntity.ok(auditLogFileService.readFile(kind, date));
  }

  @GetMapping("/download")
  public ResponseEntity<Resource> download(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam("kind") String kindParam,
      @RequestParam(value = "date", required = false) String dateParam) {
    AuditLogKind kind = AuditLogKind.fromParam(kindParam);
    menuAccessService.requireMenu(principal.getUser(), kind.menuCode());
    LocalDate date = AuditLogFileService.parseDate(dateParam);
    Resource resource = auditLogFileService.download(kind, date);
    String filename = kind.folder() + "-" + date + ".txt";
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
        .contentType(MediaType.TEXT_PLAIN)
        .body(resource);
  }
}
