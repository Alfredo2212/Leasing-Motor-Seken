package com.xentrix.hq.web;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  @ExceptionHandler(ResponseStatusException.class)
  public ResponseEntity<Map<String, String>> handle(ResponseStatusException ex) {
    HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
    if (status == null) {
      status = HttpStatus.INTERNAL_SERVER_ERROR;
    }
    String message = ex.getReason() == null ? "Terjadi kesalahan." : ex.getReason();
    return ResponseEntity.status(status).body(Map.of("message", message));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<Map<String, String>> handleUnreadable(HttpMessageNotReadableException ex) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(Map.of("message", "Format data permintaan tidak valid."));
  }

  @ExceptionHandler(TypeMismatchException.class)
  public ResponseEntity<Map<String, String>> handleTypeMismatch(TypeMismatchException ex) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(Map.of("message", "Parameter permintaan tidak valid."));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, String>> handleGeneric(Exception ex) {
    // Error bawaan Spring MVC (404, 405, parameter wajib kosong) tetap memakai status aslinya
    if (ex instanceof ErrorResponse errorResponse
        && errorResponse.getStatusCode().is4xxClientError()) {
      HttpStatusCode status = errorResponse.getStatusCode();
      return ResponseEntity.status(status)
          .headers(errorResponse.getHeaders())
          .body(Map.of("message", clientErrorMessage(status.value())));
    }
    log.error("Unhandled exception", ex);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(Map.of("message", "Terjadi kesalahan pada server. Silakan coba lagi."));
  }

  private static String clientErrorMessage(int status) {
    return switch (status) {
      case 404 -> "Alamat yang diminta tidak ditemukan.";
      case 405 -> "Metode permintaan tidak didukung.";
      default -> "Permintaan tidak valid.";
    };
  }
}
