package com.motokredit.accounting.service;

import com.motokredit.accounting.domain.GlBalance;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.GlBalanceRepository;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.service.CoaService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Phase 6.3.1 — Engine jurnal AUTO: pasangan Dr/Cr + nominal → journal_entries/lines + GL.
 * Tidak ada input jurnal manual.
 */
@Service
public class JurnalService {

  public static final String MSG_NOMINAL_INVALID = "Nominal jurnal harus lebih dari 0.";
  public static final String MSG_COA_SAMA = "COA Debet dan Kredit tidak boleh sama.";

  private final JournalEntryRepository entryRepository;
  private final JournalLineRepository lineRepository;
  private final GlBalanceRepository glRepository;
  private final CoaService coaService;

  public JurnalService(
      JournalEntryRepository entryRepository,
      JournalLineRepository lineRepository,
      GlBalanceRepository glRepository,
      CoaService coaService) {
    this.entryRepository = entryRepository;
    this.lineRepository = lineRepository;
    this.glRepository = glRepository;
    this.coaService = coaService;
  }

  /**
   * Post satu pasangan Dr/Cr seimbang. Skip jika {@code nominal} null atau ≤ 0. Mark COA
   * used_flag. {@code keterangan} = keterangan sistem; {@code keteranganTeller} opsional.
   */
  @Transactional
  public JournalEntry postPair(
      LocalDate businessDate,
      String eventType,
      String keterangan,
      Long coaDebetId,
      Long coaKreditId,
      BigDecimal nominal,
      String sourceType,
      Long sourceId,
      Long loanContractId,
      Long eodRunId) {
    return postPair(
        businessDate,
        eventType,
        keterangan,
        null,
        coaDebetId,
        coaKreditId,
        nominal,
        sourceType,
        sourceId,
        loanContractId,
        eodRunId,
        null,
        false);
  }

  @Transactional
  public JournalEntry postPair(
      LocalDate businessDate,
      String eventType,
      String keteranganSistem,
      String keteranganTeller,
      Long coaDebetId,
      Long coaKreditId,
      BigDecimal nominal,
      String sourceType,
      Long sourceId,
      Long loanContractId,
      Long eodRunId) {
    return postPair(
        businessDate,
        eventType,
        keteranganSistem,
        keteranganTeller,
        coaDebetId,
        coaKreditId,
        nominal,
        sourceType,
        sourceId,
        loanContractId,
        eodRunId,
        null,
        false);
  }

  /** Overload teller: {@code createdByUserId} + opsi COA Dr/Cr sama (pemindahbukuan). */
  @Transactional
  public JournalEntry postPair(
      LocalDate businessDate,
      String eventType,
      String keteranganSistem,
      String keteranganTeller,
      Long coaDebetId,
      Long coaKreditId,
      BigDecimal nominal,
      String sourceType,
      Long sourceId,
      Long loanContractId,
      Long eodRunId,
      Long createdByUserId,
      boolean allowSameCoa) {
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      return null;
    }
    BigDecimal amt = nominal.setScale(2, RoundingMode.HALF_UP);
    if (amt.compareTo(BigDecimal.ZERO) <= 0) {
      return null;
    }
    if (coaDebetId == null || coaKreditId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA Belum diatur");
    }
    if (!allowSameCoa && coaDebetId.equals(coaKreditId)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_SAMA);
    }
    if (businessDate == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tanggal bisnis jurnal wajib.");
    }
    if (eventType == null || eventType.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis event jurnal wajib.");
    }

    ChartOfAccount debet = coaService.requireLeaf(coaDebetId, "COA Debet");
    ChartOfAccount kredit =
        coaDebetId.equals(coaKreditId)
            ? debet
            : coaService.requireLeaf(coaKreditId, "COA Kredit");

    JournalEntry entry = new JournalEntry();
    entry.setBusinessDate(businessDate);
    entry.setEventType(eventType.trim());
    entry.setKeterangan(keteranganSistem);
    entry.setKeteranganTeller(keteranganTeller);
    entry.setSourceType(sourceType);
    entry.setSourceId(sourceId);
    entry.setLoanContractId(loanContractId);
    entry.setEodRunId(eodRunId);
    entry.setCreatedByUserId(createdByUserId);
    JournalEntry saved = entryRepository.save(entry);

    JournalLine lineD = new JournalLine();
    lineD.setJournalEntryId(saved.getId());
    lineD.setLineNo((short) 1);
    lineD.setCoaId(debet.getId());
    lineD.setSide(JournalLine.SIDE_DEBET);
    lineD.setNominal(amt);
    lineD.setKeteranganSistem(keteranganSistem);
    lineD.setKeteranganUser(keteranganTeller);
    lineRepository.save(lineD);

    JournalLine lineC = new JournalLine();
    lineC.setJournalEntryId(saved.getId());
    lineC.setLineNo((short) 2);
    lineC.setCoaId(kredit.getId());
    lineC.setSide(JournalLine.SIDE_KREDIT);
    lineC.setNominal(amt);
    lineC.setKeteranganSistem(keteranganSistem);
    lineC.setKeteranganUser(keteranganTeller);
    lineRepository.save(lineC);

    applyGl(debet.getId(), JournalLine.SIDE_DEBET, amt);
    applyGl(kredit.getId(), JournalLine.SIDE_KREDIT, amt);

    coaService.markUsed(debet.getId());
    if (!debet.getId().equals(kredit.getId())) {
      coaService.markUsed(kredit.getId());
    }

    return saved;
  }

  private void applyGl(Long coaId, String side, BigDecimal amt) {
    GlBalance bal =
        glRepository
            .findById(coaId)
            .orElseGet(
                () -> {
                  GlBalance g = new GlBalance();
                  g.setCoaId(coaId);
                  g.setSaldoDebet(BigDecimal.ZERO);
                  g.setSaldoKredit(BigDecimal.ZERO);
                  return g;
                });
    if (JournalLine.SIDE_DEBET.equals(side)) {
      bal.setSaldoDebet(nz(bal.getSaldoDebet()).add(amt));
    } else {
      bal.setSaldoKredit(nz(bal.getSaldoKredit()).add(amt));
    }
    bal.touchUpdatedAt();
    glRepository.save(bal);
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }
}
