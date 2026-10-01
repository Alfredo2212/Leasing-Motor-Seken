package com.motokredit.laporan.neraca.service;

import com.motokredit.accounting.domain.GlBalance;
import com.motokredit.accounting.repo.GlBalanceRepository;
import com.motokredit.accounting.service.NeracaService;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.neraca.web.dto.LaporanNeracaLayer1Response;
import com.motokredit.laporan.neraca.web.dto.LaporanNeracaLayer2Response;
import com.motokredit.laporan.neraca.web.dto.LaporanNeracaRowResponse;
import com.motokredit.laporan.neraca.web.dto.LaporanNeracaTreeNodeResponse;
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
 * Laporan Neraca (pelaporan) — saldo berjalan dari {@code gl_balances}, COA aktif saja.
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
  private final GlBalanceRepository glRepository;
  private final SystemDateService systemDateService;

  public LaporanNeracaService(
      ChartOfAccountRepository coaRepository,
      GlBalanceRepository glRepository,
      SystemDateService systemDateService) {
    this.coaRepository = coaRepository;
    this.glRepository = glRepository;
    this.systemDateService = systemDateService;
  }

  @Transactional(readOnly = true)
  public LaporanNeracaLayer1Response layer1() {
    Snapshot snap = loadSnapshot();

    ChartOfAccount rootAset = requireRoot(snap, KODE_ASET);
    ChartOfAccount rootKewajiban = requireRoot(snap, KODE_KEWAJIBAN);
    ChartOfAccount rootModal = requireRoot(snap, KODE_MODAL);

    List<LaporanNeracaRowResponse> asetRows = activeDirectChildRows(snap, rootAset.getId());
    List<LaporanNeracaRowResponse> kewajibanRows =
        activeDirectChildRows(snap, rootKewajiban.getId());
    List<LaporanNeracaRowResponse> modalRows = activeDirectChildRows(snap, rootModal.getId());

    BigDecimal laba = labaTahunBerjalan(snap);
    BigDecimal totalAset = snap.rollup(rootAset.getId());
    BigDecimal totalKewajiban = snap.rollup(rootKewajiban.getId());
    BigDecimal totalModalCoa = snap.rollup(rootModal.getId());
    BigDecimal totalModal = totalModalCoa.add(laba);
    BigDecimal totalKewajibanDanModal = totalKewajiban.add(totalModal);
    BigDecimal selisih = totalAset.subtract(totalKewajibanDanModal);
    boolean balanced = selisih.compareTo(BigDecimal.ZERO) == 0;

    return new LaporanNeracaLayer1Response(
        systemDateService.current(),
        asetRows,
        kewajibanRows,
        modalRows,
        laba,
        totalAset,
        totalKewajiban,
        totalModal,
        totalKewajibanDanModal,
        balanced,
        selisih);
  }

  @Transactional(readOnly = true)
  public LaporanNeracaLayer2Response layer2(String sectionRaw) {
    String section = normalizeSection(sectionRaw);
    String rootKode =
        switch (section) {
          case SECTION_ASET -> KODE_ASET;
          case SECTION_KEWAJIBAN -> KODE_KEWAJIBAN;
          case SECTION_MODAL -> KODE_MODAL;
          default -> throw invalidSection();
        };

    Snapshot snap = loadSnapshot();
    ChartOfAccount root = requireRoot(snap, rootKode);
    List<LaporanNeracaTreeNodeResponse> tree = buildActiveTree(snap, root.getId());
    BigDecimal totalSaldo = snap.rollup(root.getId());
    BigDecimal laba = SECTION_MODAL.equals(section) ? labaTahunBerjalan(snap) : null;

    return new LaporanNeracaLayer2Response(
        systemDateService.current(),
        section,
        root.getId(),
        root.getKode(),
        root.getNama(),
        tree,
        totalSaldo,
        laba);
  }

  private List<LaporanNeracaRowResponse> activeDirectChildRows(Snapshot snap, Long parentId) {
    List<LaporanNeracaRowResponse> rows = new ArrayList<>();
    for (ChartOfAccount child : snap.childrenOf(parentId)) {
      if (!child.isAktif()) {
        continue;
      }
      rows.add(
          new LaporanNeracaRowResponse(
              child.getId(),
              child.getKode(),
              child.getNama(),
              child.getLevel(),
              snap.rollup(child.getId())));
    }
    rows.sort(Comparator.comparing(LaporanNeracaRowResponse::kode));
    return rows;
  }

  private List<LaporanNeracaTreeNodeResponse> buildActiveTree(Snapshot snap, Long parentId) {
    List<LaporanNeracaTreeNodeResponse> nodes = new ArrayList<>();
    for (ChartOfAccount child : snap.childrenOf(parentId)) {
      if (!child.isAktif()) {
        continue;
      }
      nodes.add(
          new LaporanNeracaTreeNodeResponse(
              child.getId(),
              child.getKode(),
              child.getNama(),
              child.getLevel(),
              snap.rollup(child.getId()),
              buildActiveTree(snap, child.getId())));
    }
    nodes.sort(Comparator.comparing(LaporanNeracaTreeNodeResponse::kode));
    return nodes;
  }

  /**
   * Laba tahun berjalan = ΣP − ΣB atas leaf aktif (nature net sama dengan EOD check, plus filter
   * aktif).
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
