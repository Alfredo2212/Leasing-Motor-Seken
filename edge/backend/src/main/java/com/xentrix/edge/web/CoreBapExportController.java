package com.xentrix.edge.web;

import com.xentrix.edge.service.EdgeBapExportService;
import com.xentrix.edge.web.dto.EdgeBapAckRequest;
import com.xentrix.edge.web.dto.EdgeBapExportResponse;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Bridge CORE pull BAP (API key). */
@RestController
@RequestMapping("/api/core/bap")
public class CoreBapExportController {

  private final EdgeBapExportService exportService;

  public CoreBapExportController(EdgeBapExportService exportService) {
    this.exportService = exportService;
  }

  @GetMapping("/export")
  public ResponseEntity<EdgeBapExportResponse> export(
      @RequestParam(name = "manual", defaultValue = "false") boolean manual) {
    return ResponseEntity.ok(exportService.export(manual));
  }

  @GetMapping("/{bapId}/files/{fileId}")
  public ResponseEntity<byte[]> file(@PathVariable long bapId, @PathVariable long fileId) {
    return ResponseEntity.ok()
        .contentType(MediaType.IMAGE_JPEG)
        .body(exportService.readFile(bapId, fileId));
  }

  @PostMapping("/ack")
  public ResponseEntity<Map<String, Object>> ack(@RequestBody EdgeBapAckRequest request) {
    int updated = exportService.acknowledge(request);
    return ResponseEntity.ok(
        Map.of("ok", true, "updated", updated, "message", "Ack BAP diterima (" + updated + ")."));
  }
}
