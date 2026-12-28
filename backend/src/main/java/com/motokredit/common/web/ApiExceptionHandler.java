package com.motokredit.common.web;

import com.motokredit.scoring.service.ScoringValidasiException;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
    String message =
        ex.getBindingResult().getFieldErrors().stream()
            .map(FieldError::getDefaultMessage)
            .collect(Collectors.joining("; "));
    if (message.isBlank()) {
      message = "Data tidak valid";
    }
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", message));
  }

  @ExceptionHandler(ApiException.class)
  public ResponseEntity<Map<String, String>> handleApi(ApiException ex) {
    return ResponseEntity.status(ex.getStatus()).body(Map.of("message", ex.getMessage()));
  }

  @ExceptionHandler(ScoringValidasiException.class)
  public ResponseEntity<Map<String, Object>> handleScoringValidasi(ScoringValidasiException ex) {
    return ResponseEntity.status(ex.getStatus())
        .body(Map.of("message", ex.getMessage(), "pesan", ex.getPesan()));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<Map<String, String>> handleUnreadable(HttpMessageNotReadableException ex) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(Map.of("message", "Format data permintaan tidak valid."));
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<Map<String, String>> handleDataIntegrity(
      DataIntegrityViolationException ex) {
    String raw = rootMessage(ex);
    String message = "Data bentrok dengan data yang sudah ada.";
    if (raw.contains("uq_product_jenis_biaya")) {
      message = "Jenis biaya duplikat pada produk. Hapus baris ganda lalu simpan lagi.";
    } else if (raw.contains("uq_rincian_aba_aktif_coa")) {
      message = "Rekening Tabungan untuk COA ini sudah aktif. Tidak dapat membuka lagi.";
    } else if (raw.contains("product_jenis_biaya")) {
      message = "Gagal menyimpan biaya produk. Periksa jenis biaya dan coba lagi.";
    } else if (raw.toLowerCase().contains("unique") || raw.contains("23505")) {
      message = "Data duplikat. Periksa kode/nama yang sudah dipakai.";
    }
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", message));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, String>> handleGeneric(Exception ex) {
    log.error("Unhandled exception", ex);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(Map.of("message", "Terjadi kesalahan pada server. Silakan coba lagi."));
  }

  private static String rootMessage(Throwable ex) {
    Throwable cur = ex;
    String last = ex.getMessage() == null ? "" : ex.getMessage();
    while (cur.getCause() != null) {
      cur = cur.getCause();
      if (cur.getMessage() != null && !cur.getMessage().isBlank()) {
        last = cur.getMessage();
      }
    }
    return last;
  }
}
