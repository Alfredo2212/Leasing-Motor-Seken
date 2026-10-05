package com.motokredit.eod.service;

import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.master.parameter.domain.Kolektibilitas;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Pure helpers for hari tunggak / denda / status waktu / KOL — dipakai EOD dan proyeksi as-of
 * (read-only). Tidak mengakses DB.
 */
public final class TunggakDendaKolEngine {

  public static final String MODE_HITUNG_LIBUR_NORMAL = "HITUNG_LIBUR_NORMAL";
  public static final String MODE_WADAH = "WADAH_TUNGGAK_LIBUR";

  public static final String DENDA_SISA_PB = "SISA_PB";
  public static final String DENDA_FULL_SALAH_SATU = "FULL_SAMPAI_SALAH_SATU_NOL";
  public static final String DENDA_FULL_KEDUANYA = "FULL_SAMPAI_KEDUANYA_NOL";

  public static final short KOL_DEFAULT = 1;

  private TunggakDendaKolEngine() {}

  /** Mutable baris angsuran untuk simulasi / adaptasi entity. */
  public static final class RowState {
    private LocalDate tglJatuhTempo;
    private BigDecimal pokok = BigDecimal.ZERO;
    private BigDecimal bunga = BigDecimal.ZERO;
    private BigDecimal sisaPokok = BigDecimal.ZERO;
    private BigDecimal sisaBunga = BigDecimal.ZERO;
    private BigDecimal denda = BigDecimal.ZERO;
    private int hariTunggak;
    private int hariTunggakLibur;
    private String status;

    public LocalDate getTglJatuhTempo() {
      return tglJatuhTempo;
    }

    public void setTglJatuhTempo(LocalDate tglJatuhTempo) {
      this.tglJatuhTempo = tglJatuhTempo;
    }

    public BigDecimal getPokok() {
      return pokok;
    }

    public void setPokok(BigDecimal pokok) {
      this.pokok = nz(pokok);
    }

    public BigDecimal getBunga() {
      return bunga;
    }

    public void setBunga(BigDecimal bunga) {
      this.bunga = nz(bunga);
    }

    public BigDecimal getSisaPokok() {
      return sisaPokok;
    }

    public void setSisaPokok(BigDecimal sisaPokok) {
      this.sisaPokok = nz(sisaPokok);
    }

    public BigDecimal getSisaBunga() {
      return sisaBunga;
    }

    public void setSisaBunga(BigDecimal sisaBunga) {
      this.sisaBunga = nz(sisaBunga);
    }

    public BigDecimal getDenda() {
      return denda;
    }

    public void setDenda(BigDecimal denda) {
      this.denda = nz(denda);
    }

    public int getHariTunggak() {
      return hariTunggak;
    }

    public void setHariTunggak(int hariTunggak) {
      this.hariTunggak = hariTunggak;
    }

    public int getHariTunggakLibur() {
      return hariTunggakLibur;
    }

    public void setHariTunggakLibur(int hariTunggakLibur) {
      this.hariTunggakLibur = hariTunggakLibur;
    }

    public String getStatus() {
      return status;
    }

    public void setStatus(String status) {
      this.status = status;
    }
  }

  public record RowEffect(boolean touched, BigDecimal accrued) {}

  public static RowEffect processRow(
      RowState row,
      LocalDate businessDate,
      String modeJto,
      boolean dIsLibur,
      BigDecimal thresh,
      String modeDenda) {

    if (InstallmentStatus.PAID.equals(row.getStatus())) {
      if (row.getHariTunggakLibur() > 0) {
        row.setHariTunggakLibur(0);
        return new RowEffect(true, BigDecimal.ZERO);
      }
      return new RowEffect(false, BigDecimal.ZERO);
    }

    if (row.getTglJatuhTempo().isAfter(businessDate)) {
      return new RowEffect(false, BigDecimal.ZERO);
    }

    boolean touched = false;
    BigDecimal accrued = BigDecimal.ZERO;
    int n = 0;

    if (row.getHariTunggak() > 0) {
      row.setHariTunggak(row.getHariTunggak() + 1);
      n = 1;
      touched = true;
    } else if (!dIsLibur) {
      if (MODE_WADAH.equals(modeJto) && row.getHariTunggakLibur() > 0) {
        int libur = row.getHariTunggakLibur();
        n = 1 + libur;
        row.setHariTunggak(n);
        row.setHariTunggakLibur(0);
        touched = true;
      } else {
        row.setHariTunggak(row.getHariTunggak() + 1);
        n = 1;
        touched = true;
      }
    } else {
      if (MODE_HITUNG_LIBUR_NORMAL.equals(modeJto)) {
        row.setHariTunggak(row.getHariTunggak() + 1);
        n = 1;
        touched = true;
      } else {
        row.setHariTunggakLibur(row.getHariTunggakLibur() + 1);
        touched = true;
        n = 0;
      }
    }

    if (n > 0) {
      accrued = accrueDenda(row, modeDenda, thresh, n);
    }

    return new RowEffect(touched, accrued);
  }

  public static BigDecimal accrueDenda(
      RowState row, String modeDenda, BigDecimal thresh, int n) {
    if (n <= 0 || isStopGenerate(row, modeDenda)) {
      return BigDecimal.ZERO;
    }
    BigDecimal dasar = dasarDenda(row, modeDenda);
    if (dasar.compareTo(BigDecimal.ZERO) <= 0) {
      return BigDecimal.ZERO;
    }
    BigDecimal delta =
        dasar
            .multiply(nz(thresh))
            .divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP)
            .setScale(0, RoundingMode.HALF_UP);
    if (delta.compareTo(BigDecimal.ZERO) <= 0) {
      return BigDecimal.ZERO;
    }
    BigDecimal add = delta.multiply(BigDecimal.valueOf(n));
    row.setDenda(nz(row.getDenda()).add(add));
    return add;
  }

  public static boolean isStopGenerate(RowState row, String modeDenda) {
    BigDecimal sisaP = nz(row.getSisaPokok());
    BigDecimal sisaB = nz(row.getSisaBunga());
    String mode = modeDenda == null ? DENDA_SISA_PB : modeDenda.trim().toUpperCase(Locale.ROOT);
    return switch (mode) {
      case DENDA_FULL_SALAH_SATU ->
          sisaP.compareTo(BigDecimal.ZERO) == 0 || sisaB.compareTo(BigDecimal.ZERO) == 0;
      case DENDA_FULL_KEDUANYA ->
          sisaP.compareTo(BigDecimal.ZERO) == 0 && sisaB.compareTo(BigDecimal.ZERO) == 0;
      default -> sisaP.add(sisaB).compareTo(BigDecimal.ZERO) == 0;
    };
  }

  public static BigDecimal dasarDenda(RowState row, String modeDenda) {
    String mode = modeDenda == null ? DENDA_SISA_PB : modeDenda.trim().toUpperCase(Locale.ROOT);
    if (DENDA_SISA_PB.equals(mode)) {
      return nz(row.getSisaPokok()).add(nz(row.getSisaBunga()));
    }
    return nz(row.getPokok()).add(nz(row.getBunga()));
  }

  public static void refreshStatusWaktu(RowState row, LocalDate businessDate) {
    if (InstallmentStatus.PAID.equals(row.getStatus())) {
      return;
    }
    if (row.getHariTunggak() >= 1) {
      row.setStatus(InstallmentStatus.OVERDUE);
      return;
    }
    if (row.getTglJatuhTempo().isAfter(businessDate)) {
      row.setStatus(InstallmentStatus.BEFOREDUE);
      return;
    }
    if (isPartialOutstanding(row)) {
      row.setStatus(InstallmentStatus.PARTIAL);
    } else {
      row.setStatus(InstallmentStatus.DUE);
    }
  }

  public static boolean isPartialOutstanding(RowState row) {
    boolean outstanding =
        nz(row.getSisaPokok()).compareTo(BigDecimal.ZERO) > 0
            || nz(row.getSisaBunga()).compareTo(BigDecimal.ZERO) > 0
            || nz(row.getDenda()).compareTo(BigDecimal.ZERO) > 0;
    if (!outstanding) {
      return false;
    }
    return nz(row.getSisaPokok()).compareTo(nz(row.getPokok())) < 0
        || nz(row.getSisaBunga()).compareTo(nz(row.getBunga())) < 0
        || (nz(row.getSisaPokok()).compareTo(BigDecimal.ZERO) == 0
            && nz(row.getSisaBunga()).compareTo(BigDecimal.ZERO) == 0
            && nz(row.getDenda()).compareTo(BigDecimal.ZERO) > 0);
  }

  public static short resolveKol(List<RowState> rows, List<Kolektibilitas> bands) {
    int maxHari = 0;
    boolean anyOpen = false;
    for (RowState row : rows) {
      if (InstallmentStatus.PAID.equals(row.getStatus())) {
        continue;
      }
      anyOpen = true;
      if (row.getHariTunggak() > maxHari) {
        maxHari = row.getHariTunggak();
      }
    }
    if (!anyOpen) {
      return KOL_DEFAULT;
    }
    for (Kolektibilitas k : bands) {
      int min = k.getHariMin() != null ? k.getHariMin() : 0;
      Integer max = k.getHariMax();
      if (maxHari >= min && (max == null || maxHari <= max)) {
        return k.getKol() != null ? k.getKol() : KOL_DEFAULT;
      }
    }
    Kolektibilitas last = bands.get(bands.size() - 1);
    return last.getKol() != null ? last.getKol() : KOL_DEFAULT;
  }

  public static boolean hasOpenObligation(RowState row) {
    if (row.getStatus() == null || InstallmentStatus.PAID.equals(row.getStatus())) {
      return false;
    }
    if (InstallmentStatus.BEFOREDUE.equals(row.getStatus())) {
      return false;
    }
    return nz(row.getSisaPokok()).compareTo(BigDecimal.ZERO) > 0
        || nz(row.getSisaBunga()).compareTo(BigDecimal.ZERO) > 0
        || nz(row.getDenda()).compareTo(BigDecimal.ZERO) > 0
        || InstallmentStatus.DUE.equals(row.getStatus())
        || InstallmentStatus.OVERDUE.equals(row.getStatus())
        || InstallmentStatus.PARTIAL.equals(row.getStatus());
  }

  public static BigDecimal nz(BigDecimal v) {
    return v != null ? v : BigDecimal.ZERO;
  }
}
