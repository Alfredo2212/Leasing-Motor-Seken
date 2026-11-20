package com.xentrix.edge.web;

import com.xentrix.edge.service.EdgeOtorisasiService;
import com.xentrix.edge.service.EdgeOtorisasiService.PendingItem;
import com.xentrix.edge.service.EdgeOtorisasiService.PutusanResult;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/otorisasi")
public class OtorisasiController {

  private final EdgeOtorisasiService service;

  public OtorisasiController(EdgeOtorisasiService service) {
    this.service = service;
  }

  @GetMapping("/pending")
  public ResponseEntity<List<PendingItem>> pending(HttpServletRequest request) {
    return ResponseEntity.ok(service.listPending(request));
  }

  @GetMapping("/pending/{coreRequestId}")
  public ResponseEntity<PendingItem> detail(
      HttpServletRequest request, @PathVariable long coreRequestId) {
    return ResponseEntity.ok(service.detail(request, coreRequestId));
  }

  @PostMapping("/pending/{coreRequestId}/putusan")
  public ResponseEntity<PutusanResult> putusan(
      HttpServletRequest request,
      @PathVariable long coreRequestId,
      @RequestBody Map<String, String> body) {
    String aksi = body == null ? null : body.get("aksi");
    String password = body == null ? null : body.get("password");
    String keterangan = body == null ? null : body.get("keterangan");
    return ResponseEntity.ok(service.putusan(request, coreRequestId, aksi, password, keterangan));
  }
}
