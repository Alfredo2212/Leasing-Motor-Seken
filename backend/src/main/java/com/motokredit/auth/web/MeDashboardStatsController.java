package com.motokredit.auth.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.service.DashboardStatsService;
import com.motokredit.auth.web.dto.DashboardStatsResponse;
import com.motokredit.auth.web.dto.MessageResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class MeDashboardStatsController {

  private final DashboardStatsService dashboardStatsService;

  public MeDashboardStatsController(DashboardStatsService dashboardStatsService) {
    this.dashboardStatsService = dashboardStatsService;
  }

  @GetMapping("/dashboard-stats")
  public ResponseEntity<?> dashboardStats(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) Integer year,
      @RequestParam(required = false) Integer month) {
    if (principal == null || principal.getUser() == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse("Belum login atau sesi berakhir"));
    }
    DashboardStatsResponse data =
        dashboardStatsService.getStats(principal.getUser(), year, month);
    return ResponseEntity.ok(data);
  }
}
