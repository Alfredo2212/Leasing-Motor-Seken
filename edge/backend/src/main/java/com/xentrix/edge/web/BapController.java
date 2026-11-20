package com.xentrix.edge.web;

import com.xentrix.edge.service.EdgeBapService;
import com.xentrix.edge.web.dto.BapListResponse;
import com.xentrix.edge.web.dto.BapMutationResponse;
import com.xentrix.edge.web.dto.BapSubmitRequest;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/bap")
public class BapController {

  private final EdgeBapService bapService;

  public BapController(EdgeBapService bapService) {
    this.bapService = bapService;
  }

  @GetMapping
  public ResponseEntity<BapListResponse> list(HttpServletRequest request) {
    return ResponseEntity.ok(bapService.listMine(request));
  }

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<BapMutationResponse> submit(
      @RequestPart("payload") BapSubmitRequest payload,
      @RequestPart(value = "files", required = false) List<MultipartFile> files,
      HttpServletRequest request) {
    return ResponseEntity.ok(bapService.submit(payload, files, request));
  }

  @PutMapping("/{id}")
  public ResponseEntity<Void> rejectPut(@PathVariable long id, HttpServletRequest request) {
    bapService.rejectUpdate(id, request);
    return ResponseEntity.status(409).build();
  }

  @PatchMapping("/{id}")
  public ResponseEntity<Void> rejectPatch(@PathVariable long id, HttpServletRequest request) {
    bapService.rejectUpdate(id, request);
    return ResponseEntity.status(409).build();
  }
}
