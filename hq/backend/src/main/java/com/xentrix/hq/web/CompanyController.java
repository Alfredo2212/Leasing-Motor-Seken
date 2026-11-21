package com.xentrix.hq.web;

import com.xentrix.hq.service.HqCompanyService;
import com.xentrix.hq.web.dto.HqCompanyRequest;
import com.xentrix.hq.web.dto.HqCompanyResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

  private final HqCompanyService companyService;

  public CompanyController(HqCompanyService companyService) {
    this.companyService = companyService;
  }

  @GetMapping
  public ResponseEntity<List<HqCompanyResponse>> list(
      HttpServletRequest request,
      @RequestParam(name = "aktifOnly", defaultValue = "false") boolean aktifOnly) {
    return ResponseEntity.ok(companyService.list(request, aktifOnly));
  }

  @GetMapping("/{id}")
  public ResponseEntity<HqCompanyResponse> get(
      HttpServletRequest request, @PathVariable Long id) {
    return ResponseEntity.ok(companyService.get(request, id));
  }

  @PostMapping
  public ResponseEntity<HqCompanyResponse> create(
      HttpServletRequest request, @RequestBody HqCompanyRequest body) {
    return ResponseEntity.ok(companyService.create(request, body));
  }

  @PutMapping("/{id}")
  public ResponseEntity<HqCompanyResponse> update(
      HttpServletRequest request, @PathVariable Long id, @RequestBody HqCompanyRequest body) {
    return ResponseEntity.ok(companyService.update(request, id, body));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<HqCompanyResponse> deactivate(
      HttpServletRequest request, @PathVariable Long id) {
    return ResponseEntity.ok(companyService.deactivate(request, id));
  }
}
