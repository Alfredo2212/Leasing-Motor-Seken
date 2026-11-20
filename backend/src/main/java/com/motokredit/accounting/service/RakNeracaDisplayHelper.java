package com.motokredit.accounting.service;

import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.cabang.service.RakGateService;
import com.motokredit.common.web.ApiException;
import com.motokredit.master.coa.domain.ChartOfAccount;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;

/**
 * PHASE 12.4 — Aturan tampilan RAK di neraca (Cabang §4 / §4.1 / §4.2).
 *
 * <ul>
 *   <li>Slice satu cabang: sembunyikan pasangan RAK milik sendiri; RAK unit lain no-minus
 *   <li>Konsolidasi / mode {@code 000}: eliminasi min(aktiva, passiva) per unit
 * </ul>
 *
 * <p>Bukan rumus Gate B/C — hanya transformasi tampilan untuk pixel §19.2.
 */
@Service
public class RakNeracaDisplayHelper {

  public static final String MODE_KONSOLIDASI = "000";

  private final RakGateService rakGateService;

  public RakNeracaDisplayHelper(RakGateService rakGateService) {
    this.rakGateService = rakGateService;
  }

  /**
   * @param viewKodeCabang kode slice ({@code 001}…) atau {@link #MODE_KONSOLIDASI}
   * @param rows baris saldo leaf (coa + net nature); akan di-copy, input tidak dimutasi
   */
  public List<RakDisplayRow> apply(String viewKodeCabang, List<RakDisplayRow> rows) {
    if (rows == null || rows.isEmpty()) {
      return List.of();
    }
    String view =
        viewKodeCabang == null || viewKodeCabang.isBlank()
            ? MasterCabangService.KODE_PUSAT
            : viewKodeCabang.trim();

    Map<Long, RakDisplayRow> byCoa = new HashMap<>();
    for (RakDisplayRow r : rows) {
      if (r == null || r.coaId() == null) {
        continue;
      }
      byCoa.put(r.coaId(), r);
    }

    if (MODE_KONSOLIDASI.equals(view)) {
      return applyEliminasiKonsolidasi(byCoa);
    }
    return applySliceCabang(view, byCoa);
  }

  private List<RakDisplayRow> applySliceCabang(String view, Map<Long, RakDisplayRow> byCoa) {
    Long hideAktivaId = null;
    Long hidePassivaId = null;
    try {
      hideAktivaId = rakGateService.requireRakAktiva(view).getId();
      hidePassivaId = rakGateService.requireRakPassiva(view).getId();
    } catch (ApiException ignored) {
      // Unit tanpa RAK — tidak ada yang disembunyikan
    }

    // Kumpulkan unit RAK lain dari baris yang isRak
    Map<String, PairIds> otherPairs = new HashMap<>();
    for (RakDisplayRow r : byCoa.values()) {
      if (!r.rak() || r.rakKodeCabang() == null || r.rakKodeCabang().isBlank()) {
        continue;
      }
      String unit = r.rakKodeCabang().trim();
      if (unit.equals(view)) {
        continue;
      }
      PairIds p = otherPairs.computeIfAbsent(unit, u -> new PairIds());
      char root = NeracaService.rootDigit(r.kode());
      if (root == '1') {
        p.aktivaId = r.coaId();
      } else if (root == '2') {
        p.passivaId = r.coaId();
      }
    }

    List<RakDisplayRow> out = new ArrayList<>();
    for (RakDisplayRow r : byCoa.values()) {
      if (Objects.equals(r.coaId(), hideAktivaId) || Objects.equals(r.coaId(), hidePassivaId)) {
        continue; // hide own pair
      }
      out.add(r);
    }

    // No-minus untuk pasangan RAK unit lain: satu sisi terisi, sisi lawan 0 / hilang jika 0
    for (PairIds pair : otherPairs.values()) {
      if (pair.aktivaId == null || pair.passivaId == null) {
        continue;
      }
      RakDisplayRow a = byCoa.get(pair.aktivaId);
      RakDisplayRow p = byCoa.get(pair.passivaId);
      if (a == null || p == null) {
        continue;
      }
      BigDecimal netA = nz(a.saldoNet());
      BigDecimal netP = nz(p.saldoNet());
      // Saldo nature sudah non-negatif ideal; jika salah satu "lebih", sisi lawan jadi 0
      // dan sisi yang lebih kecil di-nol-kan relatif: tampilkan |net| hanya di sisi yang menang.
      NoMinusResult nm = noMinus(netA, netP);
      replaceInList(out, a.withSaldoNet(nm.aktiva()));
      replaceInList(out, p.withSaldoNet(nm.passiva()));
    }

    // Hilangkan baris RAK dengan saldo 0 setelah no-minus (kecuali non-RAK)
    out.removeIf(r -> r.rak() && nz(r.saldoNet()).compareTo(BigDecimal.ZERO) == 0);
    return out;
  }

  private List<RakDisplayRow> applyEliminasiKonsolidasi(Map<Long, RakDisplayRow> byCoa) {
    Map<String, PairIds> pairs = new HashMap<>();
    for (RakDisplayRow r : byCoa.values()) {
      if (!r.rak() || r.rakKodeCabang() == null || r.rakKodeCabang().isBlank()) {
        continue;
      }
      String unit = r.rakKodeCabang().trim();
      PairIds p = pairs.computeIfAbsent(unit, u -> new PairIds());
      char root = NeracaService.rootDigit(r.kode());
      if (root == '1') {
        p.aktivaId = r.coaId();
      } else if (root == '2') {
        p.passivaId = r.coaId();
      }
    }

    Map<Long, BigDecimal> adjusted = new HashMap<>();
    for (RakDisplayRow r : byCoa.values()) {
      adjusted.put(r.coaId(), nz(r.saldoNet()));
    }

    for (PairIds pair : pairs.values()) {
      if (pair.aktivaId == null || pair.passivaId == null) {
        continue;
      }
      BigDecimal netA = adjusted.getOrDefault(pair.aktivaId, BigDecimal.ZERO);
      BigDecimal netP = adjusted.getOrDefault(pair.passivaId, BigDecimal.ZERO);
      if (netA.signum() < 0) {
        netA = BigDecimal.ZERO;
      }
      if (netP.signum() < 0) {
        netP = BigDecimal.ZERO;
      }
      BigDecimal elim = netA.min(netP);
      if (elim.signum() > 0) {
        adjusted.put(pair.aktivaId, netA.subtract(elim));
        adjusted.put(pair.passivaId, netP.subtract(elim));
      }
    }

    List<RakDisplayRow> out = new ArrayList<>();
    for (RakDisplayRow r : byCoa.values()) {
      BigDecimal net = adjusted.getOrDefault(r.coaId(), BigDecimal.ZERO);
      if (r.rak() && net.compareTo(BigDecimal.ZERO) == 0) {
        continue;
      }
      out.add(r.withSaldoNet(net));
    }
    return out;
  }

  /** Pure helper: no-minus dua sisi RAK (Cabang §4.1). */
  public static NoMinusResult noMinus(BigDecimal aktivaNet, BigDecimal passivaNet) {
    BigDecimal a = nz(aktivaNet);
    BigDecimal p = nz(passivaNet);
    if (a.signum() < 0) {
      a = BigDecimal.ZERO;
    }
    if (p.signum() < 0) {
      p = BigDecimal.ZERO;
    }
    if (a.compareTo(p) > 0) {
      return new NoMinusResult(a.subtract(p), BigDecimal.ZERO);
    }
    if (p.compareTo(a) > 0) {
      return new NoMinusResult(BigDecimal.ZERO, p.subtract(a));
    }
    return new NoMinusResult(BigDecimal.ZERO, BigDecimal.ZERO);
  }

  private static void replaceInList(List<RakDisplayRow> out, RakDisplayRow next) {
    for (int i = 0; i < out.size(); i++) {
      if (Objects.equals(out.get(i).coaId(), next.coaId())) {
        out.set(i, next);
        return;
      }
    }
    out.add(next);
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }

  public record NoMinusResult(BigDecimal aktiva, BigDecimal passiva) {}

  public record RakDisplayRow(
      Long coaId,
      String kode,
      String nama,
      boolean rak,
      String rakKodeCabang,
      BigDecimal saldoNet) {

    public RakDisplayRow withSaldoNet(BigDecimal next) {
      return new RakDisplayRow(coaId, kode, nama, rak, rakKodeCabang, next);
    }

    public static RakDisplayRow fromCoa(ChartOfAccount c, BigDecimal saldoNet) {
      return new RakDisplayRow(
          c.getId(),
          c.getKode(),
          c.getNama(),
          c.isRak(),
          c.getRakKodeCabang(),
          saldoNet == null ? BigDecimal.ZERO : saldoNet);
    }
  }

  private static final class PairIds {
    Long aktivaId;
    Long passivaId;
  }
}
