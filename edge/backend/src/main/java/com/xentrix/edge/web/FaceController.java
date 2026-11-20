package com.xentrix.edge.web;

import com.xentrix.edge.service.EdgeFaceService;
import com.xentrix.edge.web.dto.EdgeFaceDescriptorRequest;
import com.xentrix.edge.web.dto.EdgeFaceStatusResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/face")
public class FaceController {

  private final EdgeFaceService faceService;

  public FaceController(EdgeFaceService faceService) {
    this.faceService = faceService;
  }

  @GetMapping("/status")
  public ResponseEntity<EdgeFaceStatusResponse> status(HttpServletRequest request) {
    return ResponseEntity.ok(faceService.status(request));
  }

  @PostMapping("/enroll")
  public ResponseEntity<EdgeFaceStatusResponse> enroll(
      @RequestBody EdgeFaceDescriptorRequest body, HttpServletRequest request) {
    return ResponseEntity.ok(faceService.enroll(body, request));
  }

  @PostMapping("/verify")
  public ResponseEntity<EdgeFaceStatusResponse> verify(
      @RequestBody EdgeFaceDescriptorRequest body, HttpServletRequest request) {
    return ResponseEntity.ok(faceService.verify(body, request));
  }
}
