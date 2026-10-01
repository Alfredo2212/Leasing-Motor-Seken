package com.motokredit.laporan.labarugi.service;

import com.motokredit.accounting.domain.GlBalance;
import com.motokredit.accounting.repo.GlBalanceRepository;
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
 * Laporan Laba Rugi (pelaporan) — saldo berjalan dari {@code gl_balances}, COA aktif saja.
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
  private final SystemDateService systemDateService;

  public LaporanLabaRugiService(
      ChartOfAccountRepository coaRepository,
      GlBalanceRepository glRepository,
      SystemDateService systemDateService) {
    this.coaRepository = coaRepository;
    this.glRepository = glRepository;
    this.systemDateService = systemDateService;
  }

  @Transactional(readOnly = true)
  public LaporanLabaRugiLayer1Response layer1() {
    Snapshot snap = loadSnapshot();

    ChartOfAccount rootPendapatan = requireRoot(snap, KODE_PENDAPATAN);
    ChartOfAccount rootBeban = requireRoot(snap, KODE_BEBAN);

    List<LaporanLabaRugiRowResponse> pendapatanRows =
        activeDirectChildRows(snap, rootPendapatan.getId());
    List<LaporanLabaRugiRowResponse> bebanRows = activeDirectChildRows(snap, rootBeban.getId());

    BigDecimal totalPendapatan = snap.rollup(rootPendapatan.getId());
    BigDecimal totalBeban = snap.rollup(rootBeban.getId());
    BigDecimal labaRugiTahunBerjalan = totalPendapatan.subtract(totalBeban);

    return new LaporanLabaRugiLayer1Response(
        systemDateService.current(),
        pendapatanRows,
        bebanRows,
        totalPendapatan,
        totalBeban,
        labaRugiTahunBerjalan);
  }

  @Transactional(readOnly = true)
  public LaporanLabaRugiLayer2Response layer2(String sectionRaw) {
    String section = normalizeSection(sectionRaw);
    String rootKode =
        switch (section) {
          case SECTION_PENDAPATAN -> KODE_PENDAPATAN;
          case SECTION_BEBAN -> KODE_BEBAN;
          default -> throw invalidSection();
        };

    Snapshot snap = loadSnapshot();
    ChartOfAccount root = requireRoot(snap, rootKode);
    List<LaporanLabaRugiTreeNodeResponse> tree = buildActiveTree(snap, root.getId());
    BigDecimal totalSaldo = snap.rollup(root.getId());

    return new LaporanLabaRugiLayer2Response(
        systemDateService.current(),
        section,
        root.getId(),
        root.getKode(),
        root.getNama(),
        tree,
        totalSaldo);
  }

  private List<LaporanLabaRugiRowResponse> activeDirectChildRows(Snapshot snap, Long parentId) {
    List<LaporanLabaRugiRowResponse> rows = new ArrayList<>();
    for (ChartOfAccount child : snap.childrenOf(parentId)) {
      if (!child.isAktif()) {
        continue;
      }
      rows.add(
          new LaporanLabaRugiRowResponse(
              child.getId(),
              child.getKode(),
              child.getNama(),
              child.getLevel(),
              snap.rollup(child.getId())));
    }
    rows.sort(Comparator.comparing(LaporanLabaRugiRowResponse::kode));
    return rows;
  }

  private List<LaporanLabaRugiTreeNodeResponse> buildActiveTree(Snapshot snap, Long parentId) {
    List<LaporanLabaRugiTreeNodeResponse> nodes = new ArrayList<>();
    for (ChartOfAccount child : snap.childrenOf(parentId)) {
      if (!child.isAktif()) {
        continue;
      }
      nodes.add(
          new LaporanLabaRugiTreeNodeResponse(
              child.getId(),
              child.getKode(),
              child.getNama(),
              child.getLevel(),
              snap.rollup(child.getId()),
              buildActiveTree(snap, child.getId())));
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

  private Snapshot loadSnapshot() {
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

    Map<Long, GlBalance> glByCoa = new HashMap<>();
    for (GlBalance g : glRepository.findAll()) {
      glByCoa.put(g.getCoaId(), g);
    }

    Map<Long, BigDecimal> leafNet = new HashMap<>();
    for (ChartOfAccount c : all) {
      if (c.getLevel() != 5 || !c.isAktif()) {
        continue;
      }
      GlBalance g = glByCoa.get(c.getId());
      BigDecimal debet = g == null ? BigDecimal.ZERO : nz(g.getSaldoDebet());
      BigDecimal kredit = g == null ? BigDecimal.ZERO : nz(g.getSaldoKredit());
      char root = NeracaService.rootDigit(c.getKode());
      leafNet.put(c.getId(), NeracaService.natureNet(root, debet, kredit));
    }

    return new Snapshot(byId, byKode, childrenByParent, leafNet);
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }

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
