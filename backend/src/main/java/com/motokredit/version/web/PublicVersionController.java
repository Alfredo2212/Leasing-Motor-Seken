package com.motokredit.version.web;

import com.motokredit.version.AppVersionService;
import com.motokredit.version.web.dto.AppVersionResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/version")
public class PublicVersionController {

  private final AppVersionService appVersionService;

  public PublicVersionController(AppVersionService appVersionService) {
    this.appVersionService = appVersionService;
  }

  @GetMapping
  public ResponseEntity<AppVersionResponse> get() {
    return ResponseEntity.ok(
        new AppVersionResponse(appVersionService.product(), appVersionService.version()));
  }
}
