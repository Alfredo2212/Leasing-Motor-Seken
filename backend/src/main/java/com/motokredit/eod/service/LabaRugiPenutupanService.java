package com.motokredit.eod.service;

import com.motokredit.accounting.domain.GlBalance;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.domain.JournalLine;
import com.motokredit.accounting.repo.GlBalanceRepository;
import com.motokredit.accounting.repo.JournalEntryRepository;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.accounting.service.JurnalService.MultiLineSpec;
import com.motokredit.accounting.service.NeracaService;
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
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * SOD 1 Januari — penutupan (pour) saldo leaf Pendapatan/Beban ke COA Laba/Rugi Tahun Lalu.
 *
 * <p>Dipanggil sebelum hari dibuka (manual SOD maupun cascade auto-SOD). Idempotent per tanggal
 * bisnis via {@link JournalEventTypes#SOD_LABA_RUGI_TUTUP}.
 */
@Service
public class LabaRugiPenutupanService {

  private static final DateTimeFormatter TGL_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private static final short LEVEL_LEAF = 5;

  private final CoaService coaService;
  private final ChartOfAccountRepository coaRepository;
  private final GlBalanceRepository glRepository;
  private final JournalEntryRepository journalEntryRepository;
  private final JurnalService jurnalService;

  public LabaRugiPenutupanService(
      CoaService coaService,
      ChartOfAccountRepository coaRepository,
      GlBalanceRepository glRepository,
      JournalEntryRepository journalEntryRepository,
      JurnalService jurnalService) {
    this.coaService = coaService;
    this.coaRepository = coaRepository;
    this.glRepository = glRepository;
    this.journalEntryRepository = journalEntryRepository;
    this.jurnalService = jurnalService;
  }

  public record Result(boolean applicable, boolean skippedIdempotent, boolean posted, int leafCount) {}

  /**
   * Jika {@code businessDate} = 1 Jan: gate COA Tahun Lalu, lalu pour (atau skip idempotent).
   * Tanggal lain: no-op.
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

    List<MultiLineSpec> lines = new ArrayList<>();
    BigDecimal equityEffect = BigDecimal.ZERO;
    int leafCount = 0;

    for (GlBalance g : glRepository.findAll()) {
      ChartOfAccount c = coaById.get(g.getCoaId());
      if (c == null || c.getLevel() != LEVEL_LEAF) {
        continue;
      }
      char root = NeracaService.rootDigit(c.getKode());
      if (root != '4' && root != '5') {
        continue;
      }
      BigDecimal net =
          NeracaService.natureNet(root, nz(g.getSaldoDebet()), nz(g.getSaldoKredit()));
      if (net.compareTo(BigDecimal.ZERO) == 0) {
        continue;
      }
      BigDecimal amt = net.abs().setScale(2, RoundingMode.HALF_UP);
      if (amt.compareTo(BigDecimal.ZERO) <= 0) {
        continue;
      }

      // Zero leaf nature-net: reverse onto Tahun Lalu.
      // P (4): net>0 → Dr leaf; net<0 → Cr leaf. B (5): net>0 → Cr leaf; net<0 → Dr leaf.
      String leafSide;
      if (root == '4') {
        leafSide = net.signum() > 0 ? JournalLine.SIDE_DEBET : JournalLine.SIDE_KREDIT;
        equityEffect = equityEffect.add(net);
      } else {
        leafSide = net.signum() > 0 ? JournalLine.SIDE_KREDIT : JournalLine.SIDE_DEBET;
        equityEffect = equityEffect.subtract(net);
      }
      lines.add(new MultiLineSpec(c.getId(), leafSide, amt, null, null));
      leafCount++;
    }

    if (lines.isEmpty()) {
      return new Result(true, false, false, 0);
    }

    // equityEffect = Σ natureNet(P) − Σ natureNet(B); lawan di Tahun Lalu agar jurnal seimbang.
    BigDecimal tlAmt = equityEffect.abs().setScale(2, RoundingMode.HALF_UP);
    if (tlAmt.compareTo(BigDecimal.ZERO) > 0) {
      String tlSide =
          equityEffect.signum() > 0 ? JournalLine.SIDE_KREDIT : JournalLine.SIDE_DEBET;
      lines.add(new MultiLineSpec(tahunLalu.getId(), tlSide, tlAmt, null, null));
    }

    String ket =
        "Penutupan laba rugi ke tahun lalu per " + businessDate.format(TGL_FMT);

    jurnalService.postMulti(
        businessDate,
        JournalEventTypes.SOD_LABA_RUGI_TUTUP,
        ket,
        null,
        lines,
        JournalEventTypes.SRC_SOD_LABA_RUGI,
        null,
        null,
        null,
        createdByUserId,
        true);

    return new Result(true, false, true, leafCount);
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }
}
