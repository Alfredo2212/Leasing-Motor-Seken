package com.xentrix.edge.web;

import com.xentrix.edge.service.EdgeAbsensiService;
import com.xentrix.edge.web.dto.AbsensiGpsRequest;
import com.xentrix.edge.web.dto.AbsensiMutationResponse;
import com.xentrix.edge.web.dto.AbsensiTodayResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/absensi")
public class AbsensiController {

  private final EdgeAbsensiService absensiService;

  public AbsensiController(EdgeAbsensiService absensiService) {
    this.absensiService = absensiService;
  }

  @GetMapping("/today")
  public ResponseEntity<AbsensiTodayResponse> today(HttpServletRequest request) {
    return ResponseEntity.ok(absensiService.today(request));
  }

  @PostMapping("/masuk")
  public ResponseEntity<AbsensiMutationResponse> masuk(
      @RequestBody AbsensiGpsRequest body, HttpServletRequest request) {
    return ResponseEntity.ok(absensiService.masuk(body, request));
  }

  @PostMapping("/pulang")
  public ResponseEntity<AbsensiMutationResponse> pulang(
      @RequestBody AbsensiGpsRequest body, HttpServletRequest request) {
    return ResponseEntity.ok(absensiService.pulang(body, request));
  }
}
