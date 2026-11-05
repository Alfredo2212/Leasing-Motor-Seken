package com.motokredit.auth.web;

import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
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
  private final UserAccountRepository userAccountRepository;

  public MeNotificationsController(
      MeNotificationsService meNotificationsService,
      UserAccountRepository userAccountRepository) {
    this.meNotificationsService = meNotificationsService;
    this.userAccountRepository = userAccountRepository;
  }

  @GetMapping("/notifications")
  public ResponseEntity<?> notifications(@AuthenticationPrincipal AppUserDetails principal) {
    if (principal == null || principal.getUser() == null || principal.getUser().getId() == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse("Belum login atau sesi berakhir"));
    }
    // Principal is the login-time snapshot. Password age must be read from the database,
    // otherwise a change in this session still looks older than 30 days.
    UserAccount user =
        userAccountRepository
            .findById(principal.getUser().getId())
            .orElse(null);
    if (user == null) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(new MessageResponse("Belum login atau sesi berakhir"));
    }
    MeNotificationsResponse data = meNotificationsService.listForUser(user);
    return ResponseEntity.ok(data);
  }
}
