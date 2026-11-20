package com.motokredit.eod.service;

import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.accounting.service.JurnalService.MultiLineSpec;
import com.motokredit.accounting.service.NeracaService;
import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.master.coa.service.CoaService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * SOD 1 Januari — penutupan (pour) saldo leaf Pendapatan/Beban ke COA Laba/Rugi Tahun Lalu.
 *
 * <p>PHASE 12.3 — pour <strong>per tag</strong> {@code kode_cabang} (Cabang §13.12): P/B tag X ↔
 * Tahun Lalu tag X. Idempotent per tanggal bisnis via {@link JournalEventTypes#SOD_LABA_RUGI_TUTUP}.
 */
@Service
public class LabaRugiPenutupanService {

  private static final DateTimeFormatter TGL_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private static final short LEVEL_LEAF = 5;

  private final CoaService coaService;
  private final ChartOfAccountRepository coaRepository;
  private final JournalLineRepository journalLineRepository;
  private final JournalEntryRepository journalEntryRepository;
  private final JurnalService jurnalService;

  public LabaRugiPenutupanService(
      CoaService coaService,
      ChartOfAccountRepository coaRepository,
      JournalLineRepository journalLineRepository,
      JournalEntryRepository journalEntryRepository,
      JurnalService jurnalService) {
    this.coaService = coaService;
    this.coaRepository = coaRepository;
    this.journalLineRepository = journalLineRepository;
    this.journalEntryRepository = journalEntryRepository;
    this.jurnalService = jurnalService;
  }

  public record Result(boolean applicable, boolean skippedIdempotent, boolean posted, int leafCount) {}

  /**
   * Jika {@code businessDate} = 1 Jan: gate COA Tahun Lalu, lalu pour per tag (atau skip
   * idempotent). Tanggal lain: no-op.
   */
  @Transactional
  public Result runIfJanuaryFirst(LocalDate businessDate, Long createdByUserId) {
    if (businessDate == null
        || businessDate.getMonth() != Month.JANUARY
        || businessDate.getDayOfMonth() != 1) {
      return new Result(false, false, false, 0);
    }

    ChartOfAccount tahunLalu = coaService.requireAktifCoaLabaRugiTahunLalu();

    if (journalEntryRepository.existsByEventTypeAndBusinessDate(
        JournalEventTypes.SOD_LABA_RUGI_TUTUP, businessDate)) {
      return new Result(true, true, false, 0);
    }

    Map<Long, ChartOfAccount> coaById = new HashMap<>();
    for (ChartOfAccount c : coaRepository.findAll()) {
      coaById.put(c.getId(), c);
    }

    // (coaId|kodeCabang) → DebKre from journal_lines
    Map<String, DebKre> pbByKey = new HashMap<>();
    Set<String> tags = new LinkedHashSet<>();
    tags.add(MasterCabangService.KODE_PUSAT);

    for (Object[] row : journalLineRepository.sumDebetKreditByCoaAndCabang()) {
      Long coaId = ((Number) row[0]).longValue();
      String kode = row[1] == null ? null : row[1].toString().trim();
      if (kode == null || kode.isEmpty()) {
        continue;
      }
      ChartOfAccount c = coaById.get(coaId);
      if (c == null || c.getLevel() != LEVEL_LEAF) {
        continue;
      }
      char root = NeracaService.rootDigit(c.getKode());
      if (root != '4' && root != '5') {
        continue;
      }
      tags.add(kode);
      String key = coaId + "|" + kode;
      DebKre dk = pbByKey.computeIfAbsent(key, k -> new DebKre(coaId, kode, root));
      dk.debet = dk.debet.add(toBd(row[2]));
      dk.kredit = dk.kredit.add(toBd(row[3]));
    }

    int leafCount = 0;
    boolean anyPosted = false;
    String ketBase = "Penutupan laba rugi ke tahun lalu per " + businessDate.format(TGL_FMT);

    for (String tag : tags) {
      List<MultiLineSpec> lines = new ArrayList<>();
      BigDecimal equityEffect = BigDecimal.ZERO;

      for (DebKre dk : pbByKey.values()) {
        if (!tag.equals(dk.kodeCabang)) {
          continue;
        }
        BigDecimal net = NeracaService.natureNet(dk.root, dk.debet, dk.kredit);
        if (net.compareTo(BigDecimal.ZERO) == 0) {
          continue;
        }
        BigDecimal amt = net.abs().setScale(2, RoundingMode.HALF_UP);
        if (amt.compareTo(BigDecimal.ZERO) <= 0) {
          continue;
        }
        String leafSide;
        if (dk.root == '4') {
          leafSide = net.signum() > 0 ? JournalLine.SIDE_DEBET : JournalLine.SIDE_KREDIT;
          equityEffect = equityEffect.add(net);
        } else {
          leafSide = net.signum() > 0 ? JournalLine.SIDE_KREDIT : JournalLine.SIDE_DEBET;
          equityEffect = equityEffect.subtract(net);
        }
        lines.add(new MultiLineSpec(dk.coaId, leafSide, amt, null, null, tag));
        leafCount++;
      }

      if (lines.isEmpty()) {
        continue;
      }

      BigDecimal tlAmt = equityEffect.abs().setScale(2, RoundingMode.HALF_UP);
      if (tlAmt.compareTo(BigDecimal.ZERO) > 0) {
        String tlSide =
            equityEffect.signum() > 0 ? JournalLine.SIDE_KREDIT : JournalLine.SIDE_DEBET;
        lines.add(new MultiLineSpec(tahunLalu.getId(), tlSide, tlAmt, null, null, tag));
      }

      jurnalService.postMulti(
          businessDate,
          JournalEventTypes.SOD_LABA_RUGI_TUTUP,
          ketBase + " [" + tag + "]",
          null,
          lines,
          JournalEventTypes.SRC_SOD_LABA_RUGI,
          null,
          null,
          null,
          createdByUserId,
          null,
          true,
          tag);
      anyPosted = true;
    }

    if (!anyPosted) {
      return new Result(true, false, false, 0);
    }
    return new Result(true, false, true, leafCount);
  }

  private static BigDecimal toBd(Object v) {
    if (v == null) {
      return BigDecimal.ZERO;
    }
    if (v instanceof BigDecimal bd) {
      return bd;
    }
    return new BigDecimal(v.toString());
  }

  private static final class DebKre {
    final Long coaId;
    final String kodeCabang;
    final char root;
    BigDecimal debet = BigDecimal.ZERO;
    BigDecimal kredit = BigDecimal.ZERO;

    DebKre(Long coaId, String kodeCabang, char root) {
      this.coaId = coaId;
      this.kodeCabang = kodeCabang;
      this.root = root;
    }
  }
}
