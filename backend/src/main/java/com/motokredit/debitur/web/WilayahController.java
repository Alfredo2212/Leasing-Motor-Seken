package com.motokredit.debitur.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.debitur.service.WilayahService;
import com.motokredit.debitur.web.dto.WilayahResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/wilayah")
public class WilayahController {

  private final WilayahService wilayahService;
  private final MenuAccessService menuAccessService;

  public WilayahController(WilayahService wilayahService, MenuAccessService menuAccessService) {
    this.wilayahService = wilayahService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping
  public ResponseEntity<List<WilayahResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal,
      @RequestParam(required = false) Short level,
      @RequestParam(required = false) Long parentId) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.NASABAH);
    return ResponseEntity.ok(wilayahService.list(level, parentId));
  }
}
