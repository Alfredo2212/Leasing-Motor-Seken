package com.motokredit.teller.web;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.security.AppUserDetails;
import com.motokredit.teller.service.TellerKasKasanahService;
import com.motokredit.teller.web.dto.CreateTellerKasKasanahRequest;
import com.motokredit.teller.web.dto.TellerKasKasanahMutationResponse;
import com.motokredit.teller.web.dto.TellerKasKasanahResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teller/kas-kasanah")
public class TellerKasKasanahController {

  private final TellerKasKasanahService tellerKasKasanahService;
  private final MenuAccessService menuAccessService;

  public TellerKasKasanahController(
      TellerKasKasanahService tellerKasKasanahService, MenuAccessService menuAccessService) {
    this.tellerKasKasanahService = tellerKasKasanahService;
    this.menuAccessService = menuAccessService;
  }

  @GetMapping
  public ResponseEntity<List<TellerKasKasanahResponse>> list(
      @AuthenticationPrincipal AppUserDetails principal) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_KAS_KASANAH);
    return ResponseEntity.ok(
        tellerKasKasanahService.listHistori(principal.getUser().getId()));
  }

  @PostMapping
  public ResponseEntity<TellerKasKasanahMutationResponse> create(
      @AuthenticationPrincipal AppUserDetails principal,
      @Valid @RequestBody CreateTellerKasKasanahRequest request) {
    menuAccessService.requireMenu(principal.getUser(), MenuCodes.TELLER_KAS_KASANAH);
    TellerKasKasanahMutationResponse body =
        tellerKasKasanahService.create(principal.getUser(), request);
    HttpStatus status =
        "MENUNGGU_OTOR".equals(body.status()) ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
    return ResponseEntity.status(status).body(body);
  }
}
