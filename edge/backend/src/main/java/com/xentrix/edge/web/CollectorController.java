package com.xentrix.edge.web;

import com.xentrix.edge.service.EdgeCollectorService;
import com.xentrix.edge.service.EdgeCollectorService.AngsuranView;
import com.xentrix.edge.service.EdgeCollectorService.CifDetail;
import com.xentrix.edge.service.EdgeCollectorService.DenahPoint;
import com.xentrix.edge.service.EdgeCollectorService.PantauFlags;
import com.xentrix.edge.service.EdgeCollectorService.PantauRow;
import com.xentrix.edge.service.EdgeCollectorService.PoolListItem;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/collector")
public class CollectorController {

  private final EdgeCollectorService service;

  public CollectorController(EdgeCollectorService service) {
    this.service = service;
  }

  @GetMapping("/pool")
  public ResponseEntity<List<PoolListItem>> pool(
      HttpServletRequest request, @RequestParam(required = false) String q) {
    return ResponseEntity.ok(service.listPool(request, q));
  }

  @GetMapping("/cif/{cif}")
  public ResponseEntity<CifDetail> detail(HttpServletRequest request, @PathVariable String cif) {
    return ResponseEntity.ok(service.detail(request, cif));
  }

  @PostMapping(value = "/cif/{cif}/feedback", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<Map<String, String>> submit(
      HttpServletRequest request,
      @PathVariable String cif,
      @RequestPart("jenis") String jenis,
      @RequestPart("keterangan") String keterangan,
      @RequestPart(value = "foto", required = false) MultipartFile foto) {
    service.submit(request, cif, jenis, keterangan, foto);
    return ResponseEntity.ok(Map.of("message", "Feedback terkirim."));
  }

  @PutMapping("/cif/{cif}/feedback")
  public ResponseEntity<Void> rejectPut(HttpServletRequest request, @PathVariable String cif) {
    service.rejectUpdate(request);
    return ResponseEntity.status(409).build();
  }

  @PatchMapping("/cif/{cif}/feedback")
  public ResponseEntity<Void> rejectPatch(HttpServletRequest request, @PathVariable String cif) {
    service.rejectUpdate(request);
    return ResponseEntity.status(409).build();
  }

  @GetMapping("/cif/{cif}/denah")
  public ResponseEntity<List<DenahPoint>> denah(HttpServletRequest request, @PathVariable String cif) {
    return ResponseEntity.ok(service.denah(request, cif));
  }

  @GetMapping(value = "/cif/{cif}/denah/foto", produces = MediaType.IMAGE_JPEG_VALUE)
  public ResponseEntity<byte[]> denahFoto(
      HttpServletRequest request, @PathVariable String cif, @RequestParam String label) {
    return ResponseEntity.ok(service.denahFoto(request, cif, label));
  }

  @GetMapping(value = "/cif/{cif}/feedback/latest-foto", produces = MediaType.IMAGE_JPEG_VALUE)
  public ResponseEntity<byte[]> latestFoto(HttpServletRequest request, @PathVariable String cif) {
    return ResponseEntity.ok(service.latestFoto(request, cif));
  }

  @GetMapping("/cif/{cif}/angsuran")
  public ResponseEntity<AngsuranView> angsuran(HttpServletRequest request, @PathVariable String cif) {
    return ResponseEntity.ok(service.angsuran(request, cif));
  }

  @GetMapping("/pantau/flags")
  public ResponseEntity<PantauFlags> pantauFlags(HttpServletRequest request) {
    return ResponseEntity.ok(service.pantauFlags(request));
  }

  @GetMapping("/pantau")
  public ResponseEntity<List<PantauRow>> pantau(
      HttpServletRequest request, @RequestParam String mode) {
    return ResponseEntity.ok(service.pantau(request, mode));
  }
}
