package com.xentrix.hq.web;

import com.xentrix.hq.service.HqPackageService;
import com.xentrix.hq.service.HqPackageService.PackageDownload;
import com.xentrix.hq.web.dto.HqPackageCatalogResponse;
import com.xentrix.hq.web.dto.HqPackageHistoryResponse;
import com.xentrix.hq.web.dto.HqPackageRequestDto;
import jakarta.servlet.http.HttpServletRequest;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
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
@RequestMapping("/api/packages")
public class PackageController {

  private final HqPackageService packageService;

  public PackageController(HqPackageService packageService) {
    this.packageService = packageService;
  }

  @GetMapping("/catalog")
  public ResponseEntity<HqPackageCatalogResponse> catalog(HttpServletRequest request) {
    return ResponseEntity.ok(packageService.catalog(request));
  }

  @GetMapping("/instruction-full")
  public ResponseEntity<Map<String, String>> fullInstruction(HttpServletRequest request) {
    return ResponseEntity.ok(Map.of("message", HqPackageService.FULL_INSTRUCTION));
  }

  @PostMapping("/download")
  public ResponseEntity<byte[]> download(
      HttpServletRequest request, @RequestBody HqPackageRequestDto body) {
    PackageDownload dl = packageService.download(request, body);
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + dl.filename() + "\"")
        .header("X-HQ-Package-Request-Id", String.valueOf(dl.requestId()))
        .header("X-HQ-Package-Kind", body.kind() == null ? "" : body.kind().trim().toUpperCase())
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .body(dl.bytes());
  }

  @GetMapping
  public ResponseEntity<List<HqPackageHistoryResponse>> history(
      HttpServletRequest request,
      @RequestParam(required = false) Long companyId,
      @RequestParam(required = false) String kind,
      @RequestParam(required = false) String versionLabel,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          OffsetDateTime fromAt,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          OffsetDateTime toAt) {
    return ResponseEntity.ok(
        packageService.history(request, companyId, kind, versionLabel, fromAt, toAt));
  }
}
