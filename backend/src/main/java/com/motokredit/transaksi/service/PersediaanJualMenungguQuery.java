package com.motokredit.transaksi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Kunci jual tunai kendaraan: membaca snapshot permintaan {@code OTOR_TRANSAKSI} berstatus
 * MENUNGGU dengan txnCode Ledger Lokal. Tidak menulis kolom {@code persediaan_id} (milik
 * OTOR_PERSEDIAAN) dan tidak bergantung pada layanan persediaan maupun Ledger Lokal.
 */
@Service
public class PersediaanJualMenungguQuery {

  private final OtorisasiRequestRepository requestRepository;
  private final ObjectMapper objectMapper;

  public PersediaanJualMenungguQuery(
      OtorisasiRequestRepository requestRepository, ObjectMapper objectMapper) {
    this.requestRepository = requestRepository;
    this.objectMapper = objectMapper;
  }

  /**
   * True bila ada permintaan lain yang masih mengunci unit ini. {@code excludeRequestId}
   * diabaikan. Permintaan null, id permintaan null, atau {@code persediaanId} null tidak pernah
   * menunggu.
   */
  @Transactional(readOnly = true)
  public boolean isJualMenunggu(Long persediaanId, Long excludeRequestId) {
    if (persediaanId == null) {
      return false;
    }
    List<OtorisasiRequest> menunggu =
        requestRepository.findByJenisAndStatus(
            HakOtorisasiCodes.OTOR_TRANSAKSI, OtorisasiRequestStatus.MENUNGGU);
    if (menunggu == null) {
      return false;
    }
    for (OtorisasiRequest req : menunggu) {
      if (req == null || req.getId() == null) {
        continue;
      }
      if (!HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())
          || !OtorisasiRequestStatus.MENUNGGU.equals(req.getStatus())) {
        continue;
      }
      if (excludeRequestId != null && excludeRequestId.equals(req.getId())) {
        continue;
      }
      if (snapshotMengunci(req.getSnapshotRingkas(), persediaanId)) {
        return true;
      }
    }
    return false;
  }

  private boolean snapshotMengunci(String json, Long persediaanId) {
    if (json == null || json.isBlank()) {
      return false;
    }
    try {
      JsonNode root = objectMapper.readTree(json);
      if (!TransaksiTxnCodes.LEDGER_LOKAL.equals(text(root.get("txnCode")))) {
        return false;
      }
      JsonNode lines = root.get("lines");
      if (lines == null || !lines.isArray()) {
        return false;
      }
      for (JsonNode line : lines) {
        if (line == null || !line.isObject()) {
          continue;
        }
        Long lineId = longOrNull(line.get("persediaanId"));
        if (persediaanId.equals(lineId)) {
          return true;
        }
      }
      return false;
    } catch (Exception e) {
      return false;
    }
  }

  private static String text(JsonNode node) {
    if (node == null || node.isNull()) {
      return null;
    }
    String s = node.asText();
    return s == null ? null : s.trim();
  }

  private static Long longOrNull(JsonNode node) {
    if (node == null || node.isNull()) {
      return null;
    }
    if (node.isNumber()) {
      return node.longValue();
    }
    if (node.isTextual()) {
      String s = node.asText().trim();
      if (s.isEmpty()) {
        return null;
      }
      try {
        return Long.parseLong(s);
      } catch (NumberFormatException e) {
        return null;
      }
    }
    return null;
  }
}
