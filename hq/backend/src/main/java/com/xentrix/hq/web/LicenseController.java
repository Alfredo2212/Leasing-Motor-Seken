package com.xentrix.hq.web;

import com.xentrix.hq.service.HqAddonCatalog;
import com.xentrix.hq.service.HqLicenseIssueService;
import com.xentrix.hq.web.dto.HqBranchSeatResponse;
import com.xentrix.hq.web.dto.HqLicenseIssueRequest;
import com.xentrix.hq.web.dto.HqLicenseIssueResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/licenses")
public class LicenseController {

  private final HqLicenseIssueService licenseService;

  public LicenseController(HqLicenseIssueService licenseService) {
    this.licenseService = licenseService;
  }

  @PostMapping("/issue")
  public ResponseEntity<HqLicenseIssueResponse> issue(
      HttpServletRequest request, @RequestBody HqLicenseIssueRequest body) {
    return ResponseEntity.ok(licenseService.issue(request, body));
  }

  @GetMapping
  public ResponseEntity<List<HqLicenseIssueResponse>> list(
      HttpServletRequest request,
      @RequestParam(required = false) Long companyId,
      @RequestParam(required = false) String kind,
      @RequestParam(required = false) String mid,
      @RequestParam(required = false) Integer seat,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          OffsetDateTime fromAt,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          OffsetDateTime toAt) {
    return ResponseEntity.ok(
        licenseService.list(request, companyId, kind, mid, seat, fromAt, toAt));
  }

  @GetMapping("/addon-fitur")
  public ResponseEntity<List<HqAddonCatalog.Fitur>> addonFitur(
      HttpServletRequest request) {
    return ResponseEntity.ok(licenseService.addonFitur(request));
  }

  @GetMapping("/branch-seats")
  public ResponseEntity<HqBranchSeatResponse> branchSeats(
      HttpServletRequest request,
      @RequestParam Long companyId,
      @RequestParam String mid) {
    return ResponseEntity.ok(licenseService.branchSeats(request, companyId, mid));
  }

  @GetMapping("/export")
  public ResponseEntity<byte[]> export(
      HttpServletRequest request,
      @RequestParam(required = false) Long companyId,
      @RequestParam(required = false) String kind,
      @RequestParam(required = false) String mid,
      @RequestParam(required = false) Integer seat,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          OffsetDateTime fromAt,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          OffsetDateTime toAt) {
    byte[] csv = licenseService.exportCsv(request, companyId, kind, mid, seat, fromAt, toAt);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"hq-license-issues.csv\"")
        .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
        .body(csv);
  }
}
