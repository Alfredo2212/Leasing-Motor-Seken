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
import com.motokredit.pembukuan.rincianaba.service.RincianAbaService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
  public static final String MSG_MULTI_EMPTY = "Baris jurnal multi-line wajib diisi.";
  public static final String MSG_MULTI_UNBALANCED =
      "Total Debet dan Kredit harus sama dan lebih dari 0.";

  private final JournalEntryRepository entryRepository;
  private final JournalLineRepository lineRepository;
  private final GlBalanceRepository glRepository;
  private final CoaService coaService;
  private final RincianAbaService rincianAbaService;

  public JurnalService(
      JournalEntryRepository entryRepository,
      JournalLineRepository lineRepository,
      GlBalanceRepository glRepository,
      CoaService coaService,
      RincianAbaService rincianAbaService) {
    this.entryRepository = entryRepository;
    this.lineRepository = lineRepository;
    this.glRepository = glRepository;
    this.coaService = coaService;
    this.rincianAbaService = rincianAbaService;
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

  /**
   * Overload teller: {@code createdByUserId} + opsi COA Dr/Cr sama (pemindahbukuan). Tanpa otor
   * ({@code authorizedByUserId = null}).
   */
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
        createdByUserId,
        null,
        allowSameCoa);
  }

  /**
   * Overload penuh: {@code createdByUserId} (pengolah) + {@code authorizedByUserId} (otor, null
   * jika tanpa otorisasi) + opsi COA Dr/Cr sama.
   */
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
      Long authorizedByUserId,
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
    entry.setAuthorizedByUserId(authorizedByUserId);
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

    syncRincianAbaNominal(
        debet.getId().equals(kredit.getId())
            ? Set.of(debet.getId())
            : Set.of(debet.getId(), kredit.getId()));
    return saved;
  }

  /**
   * Post N baris jurnal seimbang (Σ Debet = Σ Kredit &gt; 0). COA boleh berulang / sama di Debet
   * dan Kredit. {@code keteranganTeller} biasanya null untuk Ledger Lokal (keterangan user per
   * baris).
   */
  @Transactional
  public JournalEntry postMulti(
      LocalDate businessDate,
      String eventType,
      String keteranganSistem,
      String keteranganTeller,
      List<MultiLineSpec> lines,
      String sourceType,
      Long sourceId,
      Long loanContractId,
      Long eodRunId,
      Long createdByUserId) {
    return postMulti(
        businessDate,
        eventType,
        keteranganSistem,
        keteranganTeller,
        lines,
        sourceType,
        sourceId,
        loanContractId,
        eodRunId,
        createdByUserId,
        null,
        false);
  }

  /**
   * Sama {@link #postMulti} dengan opsi leaf nonaktif (jurnal sistem penutupan laba/rugi). Tanpa
   * otor ({@code authorizedByUserId = null}).
   *
   * @param allowInactiveLeaf jika true, COA leaf boleh nonaktif (tetap harus level 5)
   */
  @Transactional
  public JournalEntry postMulti(
      LocalDate businessDate,
      String eventType,
      String keteranganSistem,
      String keteranganTeller,
      List<MultiLineSpec> lines,
      String sourceType,
      Long sourceId,
      Long loanContractId,
      Long eodRunId,
      Long createdByUserId,
      boolean allowInactiveLeaf) {
    return postMulti(
        businessDate,
        eventType,
        keteranganSistem,
        keteranganTeller,
        lines,
        sourceType,
        sourceId,
        loanContractId,
        eodRunId,
        createdByUserId,
        null,
        allowInactiveLeaf);
  }

  /**
   * Overload penuh multi-line: {@code createdByUserId} + {@code authorizedByUserId} (null jika
   * tanpa otorisasi) + opsi leaf nonaktif.
   *
   * @param allowInactiveLeaf jika true, COA leaf boleh nonaktif (tetap harus level 5)
   */
  @Transactional
  public JournalEntry postMulti(
      LocalDate businessDate,
      String eventType,
      String keteranganSistem,
      String keteranganTeller,
      List<MultiLineSpec> lines,
      String sourceType,
      Long sourceId,
      Long loanContractId,
      Long eodRunId,
      Long createdByUserId,
      Long authorizedByUserId,
      boolean allowInactiveLeaf) {
    if (lines == null || lines.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_MULTI_EMPTY);
    }
    if (lines.size() > Short.MAX_VALUE) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Jumlah baris jurnal melebihi batas yang diizinkan.");
    }
    if (businessDate == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tanggal bisnis jurnal wajib.");
    }
    if (eventType == null || eventType.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jenis event jurnal wajib.");
    }

    BigDecimal sumDebet = BigDecimal.ZERO;
    BigDecimal sumKredit = BigDecimal.ZERO;
    for (MultiLineSpec spec : lines) {
      if (spec == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Baris jurnal tidak valid.");
      }
      if (spec.coaId() == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "COA Belum diatur");
      }
      String side = normalizeSide(spec.side());
      BigDecimal amt = normalizePositive(spec.nominal());
      if (JournalLine.SIDE_DEBET.equals(side)) {
        sumDebet = sumDebet.add(amt);
      } else {
        sumKredit = sumKredit.add(amt);
      }
    }
    if (sumDebet.compareTo(BigDecimal.ZERO) <= 0
        || sumKredit.compareTo(BigDecimal.ZERO) <= 0
        || sumDebet.compareTo(sumKredit) != 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_MULTI_UNBALANCED);
    }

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
    entry.setAuthorizedByUserId(authorizedByUserId);
    JournalEntry saved = entryRepository.save(entry);

    Set<Long> marked = new HashSet<>();
    short lineNo = 1;
    for (MultiLineSpec spec : lines) {
      String side = normalizeSide(spec.side());
      BigDecimal amt = normalizePositive(spec.nominal());
      ChartOfAccount coa =
          allowInactiveLeaf
              ? coaService.requireLeafAllowInactive(spec.coaId(), "COA")
              : coaService.requireLeaf(spec.coaId(), "COA");

      JournalLine line = new JournalLine();
      line.setJournalEntryId(saved.getId());
      line.setLineNo(lineNo++);
      line.setCoaId(coa.getId());
      line.setSide(side);
      line.setNominal(amt);
      line.setKeteranganSistem(
          spec.keteranganSistem() != null ? spec.keteranganSistem() : keteranganSistem);
      line.setKeteranganUser(spec.keteranganUser());
      lineRepository.save(line);

      applyGl(coa.getId(), side, amt);
      if (marked.add(coa.getId())) {
        coaService.markUsed(coa.getId());
      }
    }

    syncRincianAbaNominal(marked);
    return saved;
  }

  /** Spesifikasi satu baris untuk {@link #postMulti}. */
  public record MultiLineSpec(
      Long coaId,
      String side,
      BigDecimal nominal,
      String keteranganSistem,
      String keteranganUser) {}

  /**
   * Sinkron nominal Rincian ABA demand-deposit AKTIF (Tabungan | Giro) ke saldo COA setelah GL
   * berubah. Deposito tidak disentuh ({@code syncNominalFromCoaSaldo} no-op untuk DEPOSITO).
   * shared by Tabungan & Giro.
   */
  private void syncRincianAbaNominal(Set<Long> coaIds) {
    if (coaIds == null || coaIds.isEmpty()) {
      return;
    }
    for (Long coaId : coaIds) {
      rincianAbaService.syncNominalFromCoaSaldo(coaId);
    }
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
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_NOMINAL_INVALID);
    }
    BigDecimal amt = nominal.setScale(2, RoundingMode.HALF_UP);
    if (amt.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_NOMINAL_INVALID);
    }
    return amt;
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
