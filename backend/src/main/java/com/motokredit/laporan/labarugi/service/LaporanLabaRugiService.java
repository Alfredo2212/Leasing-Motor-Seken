package com.motokredit.laporan.labarugi.service;

import com.motokredit.accounting.domain.GlBalance;
import com.motokredit.accounting.repo.GlBalanceRepository;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.NeracaService;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.labarugi.web.dto.LaporanLabaRugiLayer1Response;
import com.motokredit.laporan.labarugi.web.dto.LaporanLabaRugiLayer2Response;
import com.motokredit.laporan.labarugi.web.dto.LaporanLabaRugiRowResponse;
import com.motokredit.laporan.labarugi.web.dto.LaporanLabaRugiTreeNodeResponse;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Laporan Laba Rugi (pelaporan) — posisi as-of per tanggal.
 *
 * <ul>
 *   <li>as-of = tanggal sistem → saldo berjalan {@code gl_balances}
 *   <li>as-of &lt; tanggal sistem → agregat {@code journal_lines} dengan {@code businessDate <=
 *       asOf}
 * </ul>
 *
 * <p>Nature net / root digit mengikuti {@link NeracaService}. Root: PENDAPATAN 400000, BEBAN
 * 500000.
 */
@Service
public class LaporanLabaRugiService {

  public static final String KODE_PENDAPATAN = "400000";
  public static final String KODE_BEBAN = "500000";

  public static final String SECTION_PENDAPATAN = "pendapatan";
  public static final String SECTION_BEBAN = "beban";

  private final ChartOfAccountRepository coaRepository;
  private final GlBalanceRepository glRepository;
  private final JournalLineRepository journalLineRepository;
  private final SystemDateService systemDateService;

  public LaporanLabaRugiService(
      ChartOfAccountRepository coaRepository,
      GlBalanceRepository glRepository,
      JournalLineRepository journalLineRepository,
      SystemDateService systemDateService) {
    this.coaRepository = coaRepository;
    this.glRepository = glRepository;
    this.journalLineRepository = journalLineRepository;
    this.systemDateService = systemDateService;
  }

  @Transactional(readOnly = true)
  public LaporanLabaRugiLayer1Response layer1(LocalDate periodeParam, LocalDate pembandingParam) {
    ResolvedDates dates = resolveDates(periodeParam, pembandingParam);
    Snapshot periodeSnap = loadSnapshot(dates.periode());
    Snapshot pembandingSnap =
        dates.pembanding() == null ? null : loadSnapshot(dates.pembanding());

    ChartOfAccount rootPendapatan = requireRoot(periodeSnap, KODE_PENDAPATAN);
    ChartOfAccount rootBeban = requireRoot(periodeSnap, KODE_BEBAN);

    List<LaporanLabaRugiRowResponse> pendapatanRows =
        activeDirectChildRows(periodeSnap, pembandingSnap, rootPendapatan.getId());
    List<LaporanLabaRugiRowResponse> bebanRows =
        activeDirectChildRows(periodeSnap, pembandingSnap, rootBeban.getId());

    BigDecimal totalPendapatan = periodeSnap.rollup(rootPendapatan.getId());
    BigDecimal totalBeban = periodeSnap.rollup(rootBeban.getId());
    BigDecimal labaRugiTahunBerjalan = totalPendapatan.subtract(totalBeban);

    BigDecimal totalPendapatanPembanding =
        pembandingSnap == null ? null : pembandingSnap.rollup(rootPendapatan.getId());
    BigDecimal totalBebanPembanding =
        pembandingSnap == null ? null : pembandingSnap.rollup(rootBeban.getId());
    BigDecimal labaRugiTahunBerjalanPembanding =
        pembandingSnap == null
            ? null
            : totalPendapatanPembanding.subtract(totalBebanPembanding);

    return new LaporanLabaRugiLayer1Response(
        dates.tanggalSistem(),
        dates.periode(),
        dates.pembanding(),
        pendapatanRows,
        bebanRows,
        totalPendapatan,
        totalPendapatanPembanding,
        totalBeban,
        totalBebanPembanding,
        labaRugiTahunBerjalan,
        labaRugiTahunBerjalanPembanding);
  }

  @Transactional(readOnly = true)
  public LaporanLabaRugiLayer2Response layer2(
      String sectionRaw, LocalDate periodeParam, LocalDate pembandingParam) {
    String section = normalizeSection(sectionRaw);
    String rootKode =
        switch (section) {
          case SECTION_PENDAPATAN -> KODE_PENDAPATAN;
          case SECTION_BEBAN -> KODE_BEBAN;
          default -> throw invalidSection();
        };

    ResolvedDates dates = resolveDates(periodeParam, pembandingParam);
    Snapshot periodeSnap = loadSnapshot(dates.periode());
    Snapshot pembandingSnap =
        dates.pembanding() == null ? null : loadSnapshot(dates.pembanding());

    ChartOfAccount root = requireRoot(periodeSnap, rootKode);
    List<LaporanLabaRugiTreeNodeResponse> tree =
        buildActiveTree(periodeSnap, pembandingSnap, root.getId());
    BigDecimal totalSaldo = periodeSnap.rollup(root.getId());
    BigDecimal totalSaldoPembanding =
        pembandingSnap == null ? null : pembandingSnap.rollup(root.getId());

    return new LaporanLabaRugiLayer2Response(
        dates.tanggalSistem(),
        dates.periode(),
        dates.pembanding(),
        section,
        root.getId(),
        root.getKode(),
        root.getNama(),
        tree,
        totalSaldo,
        totalSaldoPembanding);
  }

  private ResolvedDates resolveDates(LocalDate periodeParam, LocalDate pembandingParam) {
    LocalDate tanggalSistem = systemDateService.current();
    LocalDate periode = periodeParam != null ? periodeParam : tanggalSistem;
    if (periode.isAfter(tanggalSistem)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Periode tidak boleh setelah tanggal sistem.");
    }
    LocalDate pembanding = null;
    if (pembandingParam != null) {
      if (pembandingParam.isAfter(tanggalSistem)) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Pembanding tidak boleh setelah tanggal sistem.");
      }
      if (!pembandingParam.equals(periode)) {
        pembanding = pembandingParam;
      }
    }
    return new ResolvedDates(tanggalSistem, periode, pembanding);
  }

  private List<LaporanLabaRugiRowResponse> activeDirectChildRows(
      Snapshot periodeSnap, Snapshot pembandingSnap, Long parentId) {
    List<LaporanLabaRugiRowResponse> rows = new ArrayList<>();
    for (ChartOfAccount child : periodeSnap.childrenOf(parentId)) {
      if (!child.isAktif()) {
        continue;
      }
      BigDecimal saldo = periodeSnap.rollup(child.getId());
      BigDecimal saldoPembanding =
          pembandingSnap == null ? null : pembandingSnap.rollup(child.getId());
      rows.add(
          new LaporanLabaRugiRowResponse(
              child.getId(),
              child.getKode(),
              child.getNama(),
              child.getLevel(),
              saldo,
              saldoPembanding));
    }
    rows.sort(Comparator.comparing(LaporanLabaRugiRowResponse::kode));
    return rows;
  }

  private List<LaporanLabaRugiTreeNodeResponse> buildActiveTree(
      Snapshot periodeSnap, Snapshot pembandingSnap, Long parentId) {
    List<LaporanLabaRugiTreeNodeResponse> nodes = new ArrayList<>();
    for (ChartOfAccount child : periodeSnap.childrenOf(parentId)) {
      if (!child.isAktif()) {
        continue;
      }
      BigDecimal saldo = periodeSnap.rollup(child.getId());
      BigDecimal saldoPembanding =
          pembandingSnap == null ? null : pembandingSnap.rollup(child.getId());
      nodes.add(
          new LaporanLabaRugiTreeNodeResponse(
              child.getId(),
              child.getKode(),
              child.getNama(),
              child.getLevel(),
              saldo,
              saldoPembanding,
              buildActiveTree(periodeSnap, pembandingSnap, child.getId())));
    }
    nodes.sort(Comparator.comparing(LaporanLabaRugiTreeNodeResponse::kode));
    return nodes;
  }

  private ChartOfAccount requireRoot(Snapshot snap, String kode) {
    ChartOfAccount root = snap.byKode.get(kode);
    if (root == null) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "COA root " + kode + " tidak ditemukan.");
    }
    return root;
  }

  private String normalizeSection(String sectionRaw) {
    if (sectionRaw == null || sectionRaw.isBlank()) {
      throw invalidSection();
    }
    String s = sectionRaw.trim().toLowerCase(Locale.ROOT);
    if (!SECTION_PENDAPATAN.equals(s) && !SECTION_BEBAN.equals(s)) {
      throw invalidSection();
    }
    return s;
  }

  private ApiException invalidSection() {
    return new ApiException(
        HttpStatus.BAD_REQUEST, "Seksi laba rugi tidak valid. Gunakan: pendapatan atau beban.");
  }

  private Snapshot loadSnapshot(LocalDate asOf) {
    List<ChartOfAccount> all = coaRepository.findAllByOrderByKodeAsc();
    Map<Long, ChartOfAccount> byId = new HashMap<>();
    Map<String, ChartOfAccount> byKode = new HashMap<>();
    Map<Long, List<ChartOfAccount>> childrenByParent = new HashMap<>();

    for (ChartOfAccount c : all) {
      byId.put(c.getId(), c);
      byKode.put(c.getKode(), c);
      Long parentId = c.getParent() == null ? null : c.getParent().getId();
      if (parentId != null) {
        childrenByParent.computeIfAbsent(parentId, k -> new ArrayList<>()).add(c);
      }
    }
    for (List<ChartOfAccount> kids : childrenByParent.values()) {
      kids.sort(Comparator.comparing(ChartOfAccount::getKode));
    }

    Map<Long, BigDecimal> leafDebet = new HashMap<>();
    Map<Long, BigDecimal> leafKredit = new HashMap<>();
    LocalDate tanggalSistem = systemDateService.current();
    if (asOf.equals(tanggalSistem)) {
      for (GlBalance g : glRepository.findAll()) {
        leafDebet.put(g.getCoaId(), nz(g.getSaldoDebet()));
        leafKredit.put(g.getCoaId(), nz(g.getSaldoKredit()));
      }
    } else {
      for (Object[] row : journalLineRepository.sumDebetKreditByCoaThrough(asOf)) {
        Long coaId = (Long) row[0];
        leafDebet.put(coaId, toBigDecimal(row[1]));
        leafKredit.put(coaId, toBigDecimal(row[2]));
      }
    }

    Map<Long, BigDecimal> leafNet = new HashMap<>();
    for (ChartOfAccount c : all) {
      if (c.getLevel() != 5 || !c.isAktif()) {
        continue;
      }
      BigDecimal debet = leafDebet.getOrDefault(c.getId(), BigDecimal.ZERO);
      BigDecimal kredit = leafKredit.getOrDefault(c.getId(), BigDecimal.ZERO);
      char root = NeracaService.rootDigit(c.getKode());
      leafNet.put(c.getId(), NeracaService.natureNet(root, debet, kredit));
    }

    return new Snapshot(byId, byKode, childrenByParent, leafNet);
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }

  private static BigDecimal toBigDecimal(Object value) {
    if (value == null) {
      return BigDecimal.ZERO;
    }
    if (value instanceof BigDecimal bd) {
      return bd;
    }
    return new BigDecimal(value.toString());
  }

  private record ResolvedDates(LocalDate tanggalSistem, LocalDate periode, LocalDate pembanding) {}

  /** Snapshot COA + memo roll-up leaf aktif. */
  private static final class Snapshot {
    private final Map<Long, ChartOfAccount> byId;
    private final Map<String, ChartOfAccount> byKode;
    private final Map<Long, List<ChartOfAccount>> childrenByParent;
    private final Map<Long, BigDecimal> leafNet;
    private final Map<Long, BigDecimal> rollupCache = new HashMap<>();

    private Snapshot(
        Map<Long, ChartOfAccount> byId,
        Map<String, ChartOfAccount> byKode,
        Map<Long, List<ChartOfAccount>> childrenByParent,
        Map<Long, BigDecimal> leafNet) {
      this.byId = byId;
      this.byKode = byKode;
      this.childrenByParent = childrenByParent;
      this.leafNet = leafNet;
    }

    private List<ChartOfAccount> childrenOf(Long parentId) {
      return childrenByParent.getOrDefault(parentId, List.of());
    }

    /**
     * Roll-up: leaf aktif = GL nature net; non-leaf = jumlah roll-up semua anak (termasuk lewat
     * node nonaktif agar leaf aktif di bawahnya tetap terhitung).
     */
    private BigDecimal rollup(Long nodeId) {
      BigDecimal cached = rollupCache.get(nodeId);
      if (cached != null) {
        return cached;
      }
      ChartOfAccount node = byId.get(nodeId);
      if (node == null) {
        return BigDecimal.ZERO;
      }
      BigDecimal sum;
      if (node.getLevel() == 5) {
        sum = node.isAktif() ? leafNet.getOrDefault(nodeId, BigDecimal.ZERO) : BigDecimal.ZERO;
      } else {
        sum = BigDecimal.ZERO;
        for (ChartOfAccount child : childrenOf(nodeId)) {
          sum = sum.add(rollup(child.getId()));
        }
      }
      rollupCache.put(nodeId, sum);
      return sum;
    }
  }
}
