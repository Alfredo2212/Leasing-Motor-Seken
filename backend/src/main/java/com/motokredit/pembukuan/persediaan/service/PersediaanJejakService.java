package com.motokredit.pembukuan.persediaan.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.pembukuan.persediaan.domain.PersediaanConvertJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanMutasiJejak;
import com.motokredit.pembukuan.persediaan.domain.PersediaanPengkinianJejak;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.PersediaanConvertJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.PersediaanMutasiJejakRepository;
import com.motokredit.pembukuan.persediaan.repo.PersediaanPengkinianJejakRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Jejak posting persediaan mulai Phase R6. Bukan snapshot otorisasi. */
@Service
public class PersediaanJejakService {

  private final PersediaanPengkinianJejakRepository pengkinianRepository;
  private final PersediaanMutasiJejakRepository mutasiRepository;
  private final PersediaanConvertJejakRepository convertRepository;
  private final SystemDateService systemDateService;
  private final ObjectMapper objectMapper;

  public PersediaanJejakService(
      PersediaanPengkinianJejakRepository pengkinianRepository,
      PersediaanMutasiJejakRepository mutasiRepository,
      PersediaanConvertJejakRepository convertRepository,
      SystemDateService systemDateService,
      ObjectMapper objectMapper) {
    this.pengkinianRepository = pengkinianRepository;
    this.mutasiRepository = mutasiRepository;
    this.convertRepository = convertRepository;
    this.systemDateService = systemDateService;
    this.objectMapper = objectMapper;
  }

  @Transactional
  public void catatPengkinian(
      TransaksiPersediaan live,
      BigDecimal hargaLama,
      BigDecimal hargaBaru,
      JsonNode perubahan,
      boolean fotoBerubah,
      Long journalEntryId,
      Long userId) {
    PersediaanPengkinianJejak row = new PersediaanPengkinianJejak();
    row.setPersediaanId(live.getId());
    row.setHargaLama(hargaLama);
    row.setHargaBaru(hargaBaru);
    row.setFieldSebelumJson(fieldSebelumJson(perubahan));
    row.setFotoBerubah(fotoBerubah);
    row.setJournalEntryId(journalEntryId);
    row.setUserId(userId);
    row.setTanggal(systemDateService.current());
    row.setReversed(false);
    pengkinianRepository.save(row);
  }

  @Transactional
  public void catatMutasi(
      TransaksiPersediaan live,
      String arah,
      Integer qtyDelta,
      BigDecimal hargaTotal,
      Integer qtySebelum,
      BigDecimal hargaSebelum,
      Integer qtySesudah,
      BigDecimal hargaSesudah,
      Long journalEntryId,
      Long userId) {
    PersediaanMutasiJejak row = new PersediaanMutasiJejak();
    row.setPersediaanId(live.getId());
    row.setArah(arah);
    row.setQtyDelta(qtyDelta);
    row.setHargaTotal(hargaTotal);
    row.setQtySebelum(qtySebelum);
    row.setHargaSebelum(hargaSebelum);
    row.setQtySesudah(qtySesudah);
    row.setHargaSesudah(hargaSesudah);
    row.setJournalEntryId(journalEntryId);
    row.setUserId(userId);
    row.setTanggal(systemDateService.current());
    row.setReversed(false);
    mutasiRepository.save(row);
  }

  @Transactional
  public void catatConvert(
      TransaksiPersediaan live,
      Long agunanId,
      boolean jalurTitipan,
      Long loanContractId,
      BigDecimal harga,
      Long journalEntryId,
      Long userId) {
    PersediaanConvertJejak row = new PersediaanConvertJejak();
    row.setPersediaanId(live.getId());
    row.setAgunanId(agunanId);
    row.setJalurTitipan(jalurTitipan);
    row.setLoanContractId(loanContractId);
    row.setHarga(harga);
    row.setJournalEntryId(journalEntryId);
    row.setUserId(userId);
    row.setTanggal(systemDateService.current());
    row.setReversed(false);
    convertRepository.save(row);
  }

  private String fieldSebelumJson(JsonNode perubahan) {
    ObjectNode out = objectMapper.createObjectNode();
    if (perubahan != null && perubahan.isArray()) {
      for (JsonNode row : perubahan) {
        String field = text(row, "field");
        if (field.isBlank() || "harga".equals(field)) {
          continue;
        }
        out.put(field, text(row, "sebelum"));
      }
    }
    try {
      return objectMapper.writeValueAsString(out);
    } catch (JsonProcessingException ex) {
      return "{}";
    }
  }

  private static String text(JsonNode node, String field) {
    if (node == null || !node.has(field) || node.get(field).isNull()) {
      return "";
    }
    return node.get(field).asText("");
  }
}
