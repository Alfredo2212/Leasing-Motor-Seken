package com.motokredit.auth.web;

import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.auth.service.MeNotificationsService;
import com.motokredit.auth.web.dto.MeNotificationsResponse;
import com.motokredit.auth.web.dto.MessageResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class MeNotificationsController {

  private final MeNotificationsService meNotificationsService;

  public MeNotificationsController(MeNotificationsService meNotificationsService) {
    this.meNotificationsService = meNotificationsService;
  }

  @GetMapping("/notifications")
  public ResponseEntity<?> notifications(@AuthenticationPrincipal AppUserDetails principal) {
    if (principal == null || principal.getUser() == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse("Belum login atau sesi berakhir"));
    }
    MeNotificationsResponse data = meNotificationsService.listForUser(principal.getUser());
    return ResponseEntity.ok(data);
  }
}
