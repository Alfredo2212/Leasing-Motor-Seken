package com.motokredit.laporan.labarugi.service;

import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.NeracaService;
import com.motokredit.accounting.service.RakNeracaDisplayHelper;
import com.motokredit.accounting.service.RakNeracaDisplayHelper.RakDisplayRow;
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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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
  private final JournalLineRepository journalLineRepository;
  private final SystemDateService systemDateService;
  private final RakNeracaDisplayHelper rakNeracaDisplayHelper;

  public LaporanLabaRugiService(
      ChartOfAccountRepository coaRepository,
      JournalLineRepository journalLineRepository,
      SystemDateService systemDateService,
      RakNeracaDisplayHelper rakNeracaDisplayHelper) {
    this.coaRepository = coaRepository;
    this.journalLineRepository = journalLineRepository;
    this.systemDateService = systemDateService;
    this.rakNeracaDisplayHelper = rakNeracaDisplayHelper;
  }

  @Transactional(readOnly = true)
  public LaporanLabaRugiLayer1Response layer1(
      LocalDate periodeParam,
      LocalDate pembandingParam,
      String viewCabang,
      List<String> scopeCabangs) {
    ResolvedDates dates = resolveDates(periodeParam, pembandingParam);
    if (scopeCabangs == null || scopeCabangs.isEmpty()) {
      return emptyLayer1(dates);
    }
    String view = requireViewCabang(viewCabang, scopeCabangs);
    Snapshot periodeSnap = loadSnapshot(dates.periode(), view, scopeCabangs);
    Snapshot pembandingSnap =
        dates.pembanding() == null ? null : loadSnapshot(dates.pembanding(), view, scopeCabangs);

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
      String sectionRaw,
      LocalDate periodeParam,
      LocalDate pembandingParam,
      String viewCabang,
      List<String> scopeCabangs) {
    ResolvedDates dates = resolveDates(periodeParam, pembandingParam);
    if (scopeCabangs == null || scopeCabangs.isEmpty()) {
      return emptyLayer2(dates, normalizeSection(sectionRaw));
    }
    String section = normalizeSection(sectionRaw);
    String rootKode =
        switch (section) {
          case SECTION_PENDAPATAN -> KODE_PENDAPATAN;
          case SECTION_BEBAN -> KODE_BEBAN;
          default -> throw invalidSection();
        };

    String view = requireViewCabang(viewCabang, scopeCabangs);
    Snapshot periodeSnap = loadSnapshot(dates.periode(), view, scopeCabangs);
    Snapshot pembandingSnap =
        dates.pembanding() == null ? null : loadSnapshot(dates.pembanding(), view, scopeCabangs);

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

  private Snapshot loadSnapshot(LocalDate asOf, String viewCabang, List<String> scopeCabangs) {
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

    Set<String> allowedCabangs = allowedCabangTags(viewCabang, scopeCabangs);
    Map<Long, BigDecimal> leafDebet = new HashMap<>();
    Map<Long, BigDecimal> leafKredit = new HashMap<>();
    LocalDate tanggalSistem = systemDateService.current();
    List<Object[]> taggedRows =
        asOf.equals(tanggalSistem)
            ? journalLineRepository.sumDebetKreditByCoaAndCabang()
            : journalLineRepository.sumDebetKreditByCoaAndCabangThrough(asOf);
    for (Object[] row : taggedRows) {
      Long coaId = ((Number) row[0]).longValue();
      String tag = row[1] == null ? null : row[1].toString().trim();
      if (tag == null || tag.isEmpty() || !allowedCabangs.contains(tag)) {
        continue;
      }
      leafDebet.merge(coaId, toBigDecimal(row[2]), BigDecimal::add);
      leafKredit.merge(coaId, toBigDecimal(row[3]), BigDecimal::add);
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

    applyRakDisplayLabaRugi(leafNet, byId, viewCabang);

    return new Snapshot(byId, byKode, childrenByParent, leafNet);
  }

  private Set<String> allowedCabangTags(String viewCabang, List<String> scopeCabangs) {
    Set<String> allowed = new HashSet<>();
    if (LaporanScopeService.KODE_KONSOL.equals(viewCabang)) {
      allowed.addAll(scopeCabangs);
    } else {
      allowed.add(viewCabang);
    }
    return allowed;
  }

  /**
   * Mode {@code 000} tanpa eliminasi RAK. Satu cabang memakai no-minus yang sama dengan neraca,
   * dan saldo RAK milik cabang itu tetap di akunnya.
   */
  private void applyRakDisplayLabaRugi(
      Map<Long, BigDecimal> leafNet, Map<Long, ChartOfAccount> byId, String viewCabang) {
    if (LaporanScopeService.KODE_KONSOL.equals(viewCabang)) {
      return;
    }
    List<RakDisplayRow> rows = new ArrayList<>();
    for (Map.Entry<Long, BigDecimal> e : leafNet.entrySet()) {
      ChartOfAccount c = byId.get(e.getKey());
      if (c == null) {
        continue;
      }
      rows.add(RakDisplayRow.fromCoa(c, e.getValue()));
    }
    List<RakDisplayRow> adjusted = rakNeracaDisplayHelper.apply(viewCabang, rows);
    Map<Long, BigDecimal> byCoa = new HashMap<>();
    for (RakDisplayRow r : adjusted) {
      byCoa.put(r.coaId(), r.saldoNet());
    }
    for (Map.Entry<Long, BigDecimal> e : leafNet.entrySet()) {
      ChartOfAccount c = byId.get(e.getKey());
      if (c == null) {
        continue;
      }
      BigDecimal next = byCoa.get(e.getKey());
      if (next != null) {
        leafNet.put(e.getKey(), next);
      } else if (c.isRak()) {
        leafNet.put(e.getKey(), BigDecimal.ZERO);
      }
    }
  }

  private String requireViewCabang(String viewCabang, List<String> scopeCabangs) {
    if (viewCabang == null || viewCabang.isBlank()) {
      return scopeCabangs.get(0);
    }
    return viewCabang.trim();
  }

  private LaporanLabaRugiLayer1Response emptyLayer1(ResolvedDates dates) {
    return new LaporanLabaRugiLayer1Response(
        dates.tanggalSistem(),
        dates.periode(),
        dates.pembanding(),
        List.of(),
        List.of(),
        BigDecimal.ZERO,
        null,
        BigDecimal.ZERO,
        null,
        BigDecimal.ZERO,
        null);
  }

  private LaporanLabaRugiLayer2Response emptyLayer2(ResolvedDates dates, String section) {
    return new LaporanLabaRugiLayer2Response(
        dates.tanggalSistem(),
        dates.periode(),
        dates.pembanding(),
        section,
        0L,
        "",
        "",
        List.of(),
        BigDecimal.ZERO,
        null);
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
