package com.motokredit.kehadiran.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.kehadiran.service.AbsensiCalendarService;
import com.motokredit.kehadiran.web.dto.AbsensiAppealMutationResponse;
import com.motokredit.kehadiran.web.dto.CalendarAbsensiResponse;
import com.motokredit.kehadiran.web.dto.UpdateAbsensiAppealRequest;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me/absensi")
public class MeAbsensiController {

  private final AbsensiCalendarService service;

  public MeAbsensiController(AbsensiCalendarService service) {
    this.service = service;
  }

  @GetMapping("/calendar")
  public ResponseEntity<CalendarAbsensiResponse> calendar(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    return ResponseEntity.ok(service.listMine(principal.getUser(), from, to));
  }

  @PutMapping("/appeal/{date}")
  public ResponseEntity<AbsensiAppealMutationResponse> appeal(
      @AuthenticationPrincipal AppUserDetails principal,
      @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
      @Valid @RequestBody UpdateAbsensiAppealRequest request) {
    return ResponseEntity.ok(service.saveAppeal(principal.getUser(), date, request));
  }
}
