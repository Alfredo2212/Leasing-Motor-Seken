package com.motokredit.accounting.service;

import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.service.CoaService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Baca-saja: bangun baris preview jurnal (Dr/Cr) tanpa menulis journal_entries/lines/GL.
 * Dipakai otorisasi dry-run (Option A — recompute on read).
 */
@Component
public class JurnalPreviewHelper {

  private final CoaService coaService;

  public JurnalPreviewHelper(CoaService coaService) {
    this.coaService = coaService;
  }

  /**
   * Satu pasangan Dr/Cr seimbang. Skip (list kosong) jika nominal null/≤0 — sama semantik
   * {@link JurnalService#postPair}.
   */
  public List<PreviewLine> fromPair(
      Long coaDebetId,
      Long coaKreditId,
      BigDecimal nominal,
      String keteranganSistem,
      String keteranganUser,
      String eventType,
      String groupKey,
      boolean allowSameCoa) {
    return fromPair(
        coaDebetId,
        coaKreditId,
        nominal,
        keteranganSistem,
        keteranganUser,
        eventType,
        groupKey,
        allowSameCoa,
        null);
  }

  /**
   * Sama {@link #fromPair}, plus tag cabang yang sama pada kedua sisi. {@code kodeCabang}
   * null/kosong dibiarkan kosong di preview — tidak mengarang tag.
   */
  public List<PreviewLine> fromPair(
      Long coaDebetId,
      Long coaKreditId,
      BigDecimal nominal,
      String keteranganSistem,
      String keteranganUser,
      String eventType,
      String groupKey,
      boolean allowSameCoa,
      String kodeCabang) {
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      return List.of();
    }
    BigDecimal amt = nominal.setScale(2, RoundingMode.HALF_UP);
    if (amt.compareTo(BigDecimal.ZERO) <= 0) {
      return List.of();
    }
    if (coaDebetId == null || coaKreditId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA Belum diatur");
    }
    if (!allowSameCoa && coaDebetId.equals(coaKreditId)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, JurnalService.MSG_COA_SAMA);
    }
    ChartOfAccount debet = coaService.requireLeaf(coaDebetId, "COA Debet");
    ChartOfAccount kredit =
        coaDebetId.equals(coaKreditId)
            ? debet
            : coaService.requireLeaf(coaKreditId, "COA Kredit");
    List<PreviewLine> out = new ArrayList<>(2);
    out.add(
        line(
            debet,
            JournalLine.SIDE_DEBET,
            amt,
            keteranganSistem,
            keteranganUser,
            eventType,
            groupKey,
            kodeCabang));
    out.add(
        line(
            kredit,
            JournalLine.SIDE_KREDIT,
            amt,
            keteranganSistem,
            keteranganUser,
            eventType,
            groupKey,
            kodeCabang));
    return out;
  }

  /** Multi-line seimbang (Σ D = Σ C &gt; 0), sama gate {@link JurnalService#postMulti}. */
  public List<PreviewLine> fromMulti(
      List<JurnalService.MultiLineSpec> specs, String eventType, String groupKey) {
    if (specs == null || specs.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, JurnalService.MSG_MULTI_EMPTY);
    }
    BigDecimal sumDebet = BigDecimal.ZERO;
    BigDecimal sumKredit = BigDecimal.ZERO;
    List<PreviewLine> out = new ArrayList<>(specs.size());
    for (JurnalService.MultiLineSpec spec : specs) {
      if (spec == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Baris jurnal tidak valid.");
      }
      if (spec.coaId() == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "COA Belum diatur");
      }
      String side = normalizeSide(spec.side());
      BigDecimal amt = normalizePositive(spec.nominal());
      ChartOfAccount coa = coaService.requireLeaf(spec.coaId(), "COA");
      if (JournalLine.SIDE_DEBET.equals(side)) {
        sumDebet = sumDebet.add(amt);
      } else {
        sumKredit = sumKredit.add(amt);
      }
      out.add(
          line(
              coa,
              side,
              amt,
              spec.keteranganSistem(),
              spec.keteranganUser(),
              eventType,
              groupKey,
              spec.kodeCabang()));
    }
    if (sumDebet.compareTo(BigDecimal.ZERO) <= 0
        || sumKredit.compareTo(BigDecimal.ZERO) <= 0
        || sumDebet.compareTo(sumKredit) != 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, JurnalService.MSG_MULTI_UNBALANCED);
    }
    return out;
  }

  private static PreviewLine line(
      ChartOfAccount coa,
      String side,
      BigDecimal nominal,
      String keteranganSistem,
      String keteranganUser,
      String eventType,
      String groupKey,
      String kodeCabang) {
    String tag = kodeCabang == null || kodeCabang.isBlank() ? null : kodeCabang.trim();
    return new PreviewLine(
        coa.getId(),
        coa.getKode(),
        coa.getNama(),
        side,
        nominal,
        keteranganSistem,
        keteranganUser,
        eventType,
        groupKey,
        tag);
  }

  private static String normalizeSide(String side) {
    if (side == null || side.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Sisi baris jurnal wajib (D atau C).");
    }
    String s = side.trim().toUpperCase();
    if (JournalLine.SIDE_DEBET.equals(s) || JournalLine.SIDE_KREDIT.equals(s)) {
      return s;
    }
    throw new ApiException(HttpStatus.BAD_REQUEST, "Sisi baris jurnal harus D atau C.");
  }

  private static BigDecimal normalizePositive(BigDecimal nominal) {
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, JurnalService.MSG_NOMINAL_INVALID);
    }
    BigDecimal amt = nominal.setScale(2, RoundingMode.HALF_UP);
    if (amt.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, JurnalService.MSG_NOMINAL_INVALID);
    }
    return amt;
  }

  /** Baris preview ter-resolve (COA kode/nama) — belum DTO HTTP. */
  public record PreviewLine(
      Long coaId,
      String coaKode,
      String coaNama,
      String side,
      BigDecimal nominal,
      String keteranganSistem,
      String keteranganUser,
      String eventType,
      String groupKey,
      /** Tag cabang baris, sama dengan yang akan diposting. Null bila belum diketahui. */
      String kodeCabang) {}
}
