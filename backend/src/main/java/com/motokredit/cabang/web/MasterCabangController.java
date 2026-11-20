package com.motokredit.cabang.web;

import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.cabang.web.dto.MasterCabangMutationResponse;
import com.motokredit.cabang.web.dto.MasterCabangResponse;
import com.motokredit.cabang.web.dto.UpdateMasterCabangRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/master/cabang")
public class MasterCabangController {

  private final MasterCabangService service;

  public MasterCabangController(MasterCabangService service) {
    this.service = service;
  }

  @GetMapping
  public ResponseEntity<List<MasterCabangResponse>> list() {
    return ResponseEntity.ok(service.listResponses());
  }

  @PutMapping("/{kodeCabang}")
  public ResponseEntity<MasterCabangMutationResponse> update(
      @PathVariable String kodeCabang, @Valid @RequestBody UpdateMasterCabangRequest request) {
    MasterCabangResponse data = service.update(kodeCabang, request);
    return ResponseEntity.ok(new MasterCabangMutationResponse("Cabang berhasil disimpan.", data));
  }
}
