package com.motokredit.laporan.neraca.service;

import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.accounting.repo.JournalLineRepository;
import com.motokredit.accounting.service.NeracaService;
import com.motokredit.accounting.service.RakNeracaDisplayHelper;
import com.motokredit.accounting.service.RakNeracaDisplayHelper.RakDisplayResult;
import com.motokredit.accounting.service.RakNeracaDisplayHelper.RakDisplayRow;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.neraca.web.dto.LaporanNeracaLayer1Response;
import com.motokredit.laporan.neraca.web.dto.LaporanNeracaLayer2Response;
import com.motokredit.laporan.neraca.web.dto.LaporanNeracaRowResponse;
import com.motokredit.laporan.neraca.web.dto.LaporanNeracaTreeNodeResponse;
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
 * Laporan Neraca (pelaporan) — posisi as-of per tanggal.
 *
 * <ul>
 *   <li>as-of = tanggal sistem → saldo berjalan {@code gl_balances}
 *   <li>as-of &lt; tanggal sistem → agregat {@code journal_lines} dengan {@code businessDate <=
 *       asOf}
 * </ul>
 *
 * <p>Nature net / root digit mengikuti {@link NeracaService}. Persamaan seimbang: A = K + M + (P −
 * B).
 */
@Service
public class LaporanNeracaService {

  public static final String KODE_ASET = "100000";
  public static final String KODE_KEWAJIBAN = "200000";
  public static final String KODE_MODAL = "300000";
  public static final String KODE_PENDAPATAN = "400000";
  public static final String KODE_BEBAN = "500000";

  public static final String SECTION_ASET = "aset";
  public static final String SECTION_KEWAJIBAN = "kewajiban";
  public static final String SECTION_MODAL = "modal";

  private final ChartOfAccountRepository coaRepository;
  private final JournalLineRepository journalLineRepository;
  private final SystemDateService systemDateService;
  private final RakNeracaDisplayHelper rakNeracaDisplayHelper;

  public LaporanNeracaService(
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
  public LaporanNeracaLayer1Response layer1(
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

    ChartOfAccount rootAset = requireRoot(periodeSnap, KODE_ASET);
    ChartOfAccount rootKewajiban = requireRoot(periodeSnap, KODE_KEWAJIBAN);
    ChartOfAccount rootModal = requireRoot(periodeSnap, KODE_MODAL);

    List<LaporanNeracaRowResponse> asetRows =
        activeDirectChildRows(periodeSnap, pembandingSnap, rootAset.getId());
    List<LaporanNeracaRowResponse> kewajibanRows =
        activeDirectChildRows(periodeSnap, pembandingSnap, rootKewajiban.getId());
    List<LaporanNeracaRowResponse> modalRows =
        activeDirectChildRows(periodeSnap, pembandingSnap, rootModal.getId());

    BigDecimal laba = labaTahunBerjalan(periodeSnap);
    BigDecimal labaPembanding = pembandingSnap == null ? null : labaTahunBerjalan(pembandingSnap);

    BigDecimal totalAset = periodeSnap.rollup(rootAset.getId()).add(periodeSnap.sisaRakAktiva());
    BigDecimal totalKewajiban =
        periodeSnap.rollup(rootKewajiban.getId()).add(periodeSnap.sisaRakPassiva());
    BigDecimal totalModalCoa = periodeSnap.rollup(rootModal.getId());
    BigDecimal totalModal = totalModalCoa.add(laba);
    BigDecimal totalKewajibanDanModal = totalKewajiban.add(totalModal);
    BigDecimal selisih = totalAset.subtract(totalKewajibanDanModal);
    boolean balanced = selisih.compareTo(BigDecimal.ZERO) == 0;

    BigDecimal totalAsetPembanding =
        pembandingSnap == null
            ? null
            : pembandingSnap.rollup(rootAset.getId()).add(pembandingSnap.sisaRakAktiva());
    BigDecimal totalKewajibanPembanding =
        pembandingSnap == null
            ? null
            : pembandingSnap.rollup(rootKewajiban.getId()).add(pembandingSnap.sisaRakPassiva());
    BigDecimal totalModalPembanding =
        pembandingSnap == null
            ? null
            : pembandingSnap.rollup(rootModal.getId()).add(labaPembanding);
    BigDecimal totalKewajibanDanModalPembanding =
        pembandingSnap == null ? null : totalKewajibanPembanding.add(totalModalPembanding);

    return new LaporanNeracaLayer1Response(
        dates.tanggalSistem(),
        dates.periode(),
        dates.pembanding(),
        asetRows,
        kewajibanRows,
        modalRows,
        laba,
        labaPembanding,
        totalAset,
        totalAsetPembanding,
        totalKewajiban,
        totalKewajibanPembanding,
        totalModal,
        totalModalPembanding,
        totalKewajibanDanModal,
        totalKewajibanDanModalPembanding,
        balanced,
        selisih,
        periodeSnap.sisaRakAktiva(),
        pembandingSnap == null ? null : pembandingSnap.sisaRakAktiva(),
        periodeSnap.sisaRakPassiva(),
        pembandingSnap == null ? null : pembandingSnap.sisaRakPassiva());
  }

  @Transactional(readOnly = true)
  public LaporanNeracaLayer2Response layer2(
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
          case SECTION_ASET -> KODE_ASET;
          case SECTION_KEWAJIBAN -> KODE_KEWAJIBAN;
          case SECTION_MODAL -> KODE_MODAL;
          default -> throw invalidSection();
        };

    String view = requireViewCabang(viewCabang, scopeCabangs);
    Snapshot periodeSnap = loadSnapshot(dates.periode(), view, scopeCabangs);
    Snapshot pembandingSnap =
        dates.pembanding() == null ? null : loadSnapshot(dates.pembanding(), view, scopeCabangs);

    ChartOfAccount root = requireRoot(periodeSnap, rootKode);
    List<LaporanNeracaTreeNodeResponse> tree =
        buildActiveTree(periodeSnap, pembandingSnap, root.getId());
    BigDecimal totalSaldo = periodeSnap.rollup(root.getId());
    BigDecimal totalSaldoPembanding =
        pembandingSnap == null ? null : pembandingSnap.rollup(root.getId());
    BigDecimal laba =
        SECTION_MODAL.equals(section) ? labaTahunBerjalan(periodeSnap) : null;
    BigDecimal labaPembanding =
        SECTION_MODAL.equals(section) && pembandingSnap != null
            ? labaTahunBerjalan(pembandingSnap)
            : null;

    return new LaporanNeracaLayer2Response(
        dates.tanggalSistem(),
        dates.periode(),
        dates.pembanding(),
        section,
        root.getId(),
        root.getKode(),
        root.getNama(),
        tree,
        totalSaldo,
        totalSaldoPembanding,
        laba,
        labaPembanding,
        sisaRakPeriode(section, periodeSnap),
        pembandingSnap == null ? null : sisaRakPeriode(section, pembandingSnap));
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

  private List<LaporanNeracaRowResponse> activeDirectChildRows(
      Snapshot periodeSnap, Snapshot pembandingSnap, Long parentId) {
    List<LaporanNeracaRowResponse> rows = new ArrayList<>();
    for (ChartOfAccount child : periodeSnap.childrenOf(parentId)) {
      if (!child.isAktif()) {
        continue;
      }
      BigDecimal saldo = periodeSnap.rollup(child.getId());
      BigDecimal saldoPembanding =
          pembandingSnap == null ? null : pembandingSnap.rollup(child.getId());
      rows.add(
          new LaporanNeracaRowResponse(
              child.getId(),
              child.getKode(),
              child.getNama(),
              child.getLevel(),
              saldo,
              saldoPembanding));
    }
    rows.sort(Comparator.comparing(LaporanNeracaRowResponse::kode));
    return rows;
  }

  private List<LaporanNeracaTreeNodeResponse> buildActiveTree(
      Snapshot periodeSnap, Snapshot pembandingSnap, Long parentId) {
    List<LaporanNeracaTreeNodeResponse> nodes = new ArrayList<>();
    for (ChartOfAccount child : periodeSnap.childrenOf(parentId)) {
      if (!child.isAktif()) {
        continue;
      }
      BigDecimal saldo = periodeSnap.rollup(child.getId());
      BigDecimal saldoPembanding =
          pembandingSnap == null ? null : pembandingSnap.rollup(child.getId());
      nodes.add(
          new LaporanNeracaTreeNodeResponse(
              child.getId(),
              child.getKode(),
              child.getNama(),
              child.getLevel(),
              saldo,
              saldoPembanding,
              buildActiveTree(periodeSnap, pembandingSnap, child.getId())));
    }
    nodes.sort(Comparator.comparing(LaporanNeracaTreeNodeResponse::kode));
    return nodes;
  }

  /**
   * Laba tahun berjalan = ΣP − ΣB atas leaf aktif (nature net sama dengan EOD check, plus filter
   * aktif), di posisi as-of snapshot.
   */
  private BigDecimal labaTahunBerjalan(Snapshot snap) {
    ChartOfAccount rootP = snap.byKode.get(KODE_PENDAPATAN);
    ChartOfAccount rootB = snap.byKode.get(KODE_BEBAN);
    BigDecimal pendapatan = rootP == null ? BigDecimal.ZERO : snap.rollup(rootP.getId());
    BigDecimal beban = rootB == null ? BigDecimal.ZERO : snap.rollup(rootB.getId());
    return pendapatan.subtract(beban);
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
    if (!SECTION_ASET.equals(s)
        && !SECTION_KEWAJIBAN.equals(s)
        && !SECTION_MODAL.equals(s)) {
      throw invalidSection();
    }
    return s;
  }

  private ApiException invalidSection() {
    return new ApiException(
        HttpStatus.BAD_REQUEST, "Seksi neraca tidak valid. Gunakan: aset, kewajiban, atau modal.");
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

    RakDisplayResult rak = applyRakDisplay(leafNet, byId, viewCabang);

    return new Snapshot(
        byId, byKode, childrenByParent, leafNet, rak.sisaAktiva(), rak.sisaPassiva());
  }

  /** Sisa RAK konsolidasi untuk seksi ini. Modal tidak membawa sisa. */
  private static BigDecimal sisaRakPeriode(String section, Snapshot snap) {
    return switch (section) {
      case SECTION_ASET -> snap.sisaRakAktiva();
      case SECTION_KEWAJIBAN -> snap.sisaRakPassiva();
      default -> null;
    };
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

  private RakDisplayResult applyRakDisplay(
      Map<Long, BigDecimal> leafNet, Map<Long, ChartOfAccount> byId, String viewCabang) {
    List<RakDisplayRow> rows = new ArrayList<>();
    for (Map.Entry<Long, BigDecimal> e : leafNet.entrySet()) {
      ChartOfAccount c = byId.get(e.getKey());
      if (c == null) {
        continue;
      }
      rows.add(RakDisplayRow.fromCoa(c, e.getValue()));
    }
    RakDisplayResult adjusted = rakNeracaDisplayHelper.present(viewCabang, rows);
    Map<Long, BigDecimal> byCoa = new HashMap<>();
    for (RakDisplayRow r : adjusted.rows()) {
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
    return adjusted;
  }

  private String requireViewCabang(String viewCabang, List<String> scopeCabangs) {
    if (viewCabang == null || viewCabang.isBlank()) {
      return scopeCabangs.get(0);
    }
    return viewCabang.trim();
  }

  private LaporanNeracaLayer1Response emptyLayer1(ResolvedDates dates) {
    return new LaporanNeracaLayer1Response(
        dates.tanggalSistem(),
        dates.periode(),
        dates.pembanding(),
        List.of(),
        List.of(),
        List.of(),
        BigDecimal.ZERO,
        null,
        BigDecimal.ZERO,
        null,
        BigDecimal.ZERO,
        null,
        BigDecimal.ZERO,
        null,
        BigDecimal.ZERO,
        null,
        true,
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        null,
        BigDecimal.ZERO,
        null);
  }

  private LaporanNeracaLayer2Response emptyLayer2(ResolvedDates dates, String section) {
    return new LaporanNeracaLayer2Response(
        dates.tanggalSistem(),
        dates.periode(),
        dates.pembanding(),
        section,
        0L,
        "",
        "",
        List.of(),
        BigDecimal.ZERO,
        null,
        null,
        null,
        null,
        null);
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
    private final BigDecimal sisaRakAktiva;
    private final BigDecimal sisaRakPassiva;
    private final Map<Long, BigDecimal> rollupCache = new HashMap<>();

    private Snapshot(
        Map<Long, ChartOfAccount> byId,
        Map<String, ChartOfAccount> byKode,
        Map<Long, List<ChartOfAccount>> childrenByParent,
        Map<Long, BigDecimal> leafNet,
        BigDecimal sisaRakAktiva,
        BigDecimal sisaRakPassiva) {
      this.byId = byId;
      this.byKode = byKode;
      this.childrenByParent = childrenByParent;
      this.leafNet = leafNet;
      this.sisaRakAktiva = nz(sisaRakAktiva);
      this.sisaRakPassiva = nz(sisaRakPassiva);
    }

    private BigDecimal sisaRakAktiva() {
      return sisaRakAktiva;
    }

    private BigDecimal sisaRakPassiva() {
      return sisaRakPassiva;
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
