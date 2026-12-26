package com.motokredit.accounting.service;

import com.motokredit.cabang.service.MasterCabangService;
import com.motokredit.master.coa.domain.ChartOfAccount;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;

/**
 * Aturan tampilan RAK di neraca.
 *
 * <ul>
 *   <li>Slice satu cabang: RAK milik cabang yang dibuka disembunyikan (harusnya selalu 0).
 *       Pasangan aktiva/passiva RAK lawan di-no-minus supaya satu sisi terisi dan sisi lawan nol.
 *   <li>Konsolidasi / mode {@code 000}: semua leaf RAK (lintas unit) digabung jadi dua keranjang.
 *       Leaf RAK ditampilkan 0. Sisa {@code |aktiva − passiva|} dibawa satu angka di sisi yang
 *       menang ({@link RakDisplayResult#sisaAktiva()} atau {@link RakDisplayResult#sisaPassiva()}).
 *       Klop → kedua sisa 0.
 * </ul>
 *
 * <p>Bukan rumus Gate B/C — hanya transformasi tampilan laporan.
 */
@Service
public class RakNeracaDisplayHelper {

  public static final String MODE_KONSOLIDASI = "000";

  public RakNeracaDisplayHelper() {}

  /**
   * @param viewKodeCabang kode slice ({@code 001}…) atau {@link #MODE_KONSOLIDASI}
   * @param rows baris saldo leaf (coa + net nature); akan di-copy, input tidak dimutasi
   */
  public List<RakDisplayRow> apply(String viewKodeCabang, List<RakDisplayRow> rows) {
    return present(viewKodeCabang, rows).rows();
  }

  /**
   * Sama dengan {@link #apply}, plus sisa konsolidasi. Pada slice satu cabang kedua sisa selalu 0.
   */
  public RakDisplayResult present(String viewKodeCabang, List<RakDisplayRow> rows) {
    if (rows == null || rows.isEmpty()) {
      return RakDisplayResult.empty();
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
    return new RakDisplayResult(applySliceCabang(view, byCoa), BigDecimal.ZERO, BigDecimal.ZERO);
  }

  private List<RakDisplayRow> applySliceCabang(String viewKodeCabang, Map<Long, RakDisplayRow> byCoa) {
    // Pasangan RAK lawan di slice ini. RAK milik cabang yang dibuka tidak ditampilkan.
    Map<String, PairIds> pairs = new HashMap<>();
    for (RakDisplayRow r : byCoa.values()) {
      if (!r.rak() || r.rakKodeCabang() == null || r.rakKodeCabang().isBlank()) {
        continue;
      }
      String unit = r.rakKodeCabang().trim();
      if (unit.equals(viewKodeCabang)) {
        continue;
      }
      PairIds p = pairs.computeIfAbsent(unit, u -> new PairIds());
      char root = NeracaService.rootDigit(r.kode());
      if (root == '1') {
        p.aktivaId = r.coaId();
      } else if (root == '2') {
        p.passivaId = r.coaId();
      }
    }

    List<RakDisplayRow> out = new ArrayList<>(byCoa.values());

    // No-minus: satu sisi terisi, sisi lawan 0 / hilang jika 0
    for (PairIds pair : pairs.values()) {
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

    // Hilangkan RAK milik sendiri, dan RAK dengan saldo 0 setelah no-minus
    out.removeIf(
        r ->
            r.rak()
                && (isOwnRak(viewKodeCabang, r)
                    || nz(r.saldoNet()).compareTo(BigDecimal.ZERO) == 0));
    return out;
  }

  private static boolean isOwnRak(String viewKodeCabang, RakDisplayRow r) {
    return r.rakKodeCabang() != null && viewKodeCabang.equals(r.rakKodeCabang().trim());
  }

  /**
   * Mode {@code 000}: keranjang semua RAK aktiva vs semua RAK passiva, bukan per {@code rakKodeCabang}.
   * Setiap leaf RAK dikeluarkan (pemanggil menampilkan 0). Sisa positif hanya di sisi yang lebih besar.
   */
  private RakDisplayResult applyEliminasiKonsolidasi(Map<Long, RakDisplayRow> byCoa) {
    BigDecimal posA = BigDecimal.ZERO;
    BigDecimal posP = BigDecimal.ZERO;
    for (RakDisplayRow r : byCoa.values()) {
      if (!r.rak()) {
        continue;
      }
      BigDecimal net = nz(r.saldoNet());
      if (net.signum() < 0) {
        net = BigDecimal.ZERO;
      }
      char root = NeracaService.rootDigit(r.kode());
      if (root == '1') {
        posA = posA.add(net);
      } else if (root == '2') {
        posP = posP.add(net);
      }
    }
    BigDecimal elim = posA.min(posP);
    BigDecimal sisaA = posA.subtract(elim);
    BigDecimal sisaP = posP.subtract(elim);

    List<RakDisplayRow> out = new ArrayList<>();
    for (RakDisplayRow r : byCoa.values()) {
      if (r.rak()) {
        continue;
      }
      out.add(r);
    }
    return new RakDisplayResult(out, sisaA, sisaP);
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

  /**
   * Hasil tampilan RAK. {@code sisaAktiva} dan {@code sisaPassiva} hanya terisi di mode {@code 000};
   * salah satu selalu 0. Keduanya 0 bila keranjang klop.
   */
  public record RakDisplayResult(List<RakDisplayRow> rows, BigDecimal sisaAktiva, BigDecimal sisaPassiva) {

    public RakDisplayResult {
      rows = rows == null ? List.of() : List.copyOf(rows);
      sisaAktiva = sisaAktiva == null ? BigDecimal.ZERO : sisaAktiva;
      sisaPassiva = sisaPassiva == null ? BigDecimal.ZERO : sisaPassiva;
    }

    public static RakDisplayResult empty() {
      return new RakDisplayResult(List.of(), BigDecimal.ZERO, BigDecimal.ZERO);
    }
  }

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
