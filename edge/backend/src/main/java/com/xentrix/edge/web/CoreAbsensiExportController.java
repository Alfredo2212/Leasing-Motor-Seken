package com.xentrix.edge.web;

import com.xentrix.edge.service.EdgeAbsensiExportService;
import com.xentrix.edge.web.dto.EdgeAbsensiAckRequest;
import com.xentrix.edge.web.dto.EdgeAbsensiExportResponse;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Bridge CORE pull absensi (API key). */
@RestController
@RequestMapping("/api/core/absensi")
public class CoreAbsensiExportController {

  private final EdgeAbsensiExportService exportService;

  public CoreAbsensiExportController(EdgeAbsensiExportService exportService) {
    this.exportService = exportService;
  }

  @GetMapping("/export")
  public ResponseEntity<EdgeAbsensiExportResponse> export() {
    return ResponseEntity.ok(exportService.exportPending());
  }

  @PostMapping("/ack")
  public ResponseEntity<Map<String, Object>> ack(@RequestBody EdgeAbsensiAckRequest request) {
    int updated = exportService.acknowledge(request);
    return ResponseEntity.ok(
        Map.of("ok", true, "updated", updated, "message", "Ack absensi diterima (" + updated + ")."));
  }
}
