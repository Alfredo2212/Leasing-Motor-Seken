package com.motokredit.eod.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.parameter.domain.JtoSettings;
import com.motokredit.master.parameter.domain.Kolektibilitas;
import com.motokredit.master.parameter.repo.JtoSettingsRepository;
import com.motokredit.master.parameter.repo.KolektibilitasRepository;
import com.motokredit.master.parameter.service.ParameterService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Section 4B.4 — Langkah (3) hari tunggak + denda + (4) status waktu + KOL di dalam EOD.
 *
 * <p>§5.8 B5 / §13.2: +1 / wadah / pour + accrue n×delta (akumulasi, bukan timpa). Snapshot
 * thresh/mode denda dari {@code contract_balances}. Mode JTO + hari libur = global live.
 * Tanpa tabel audit baru — sumber kebenaran = {@code installment_schedules} +
 * {@code loan_contracts.kol_saat_ini}. PPKA + snapshot = langkah (5)+(6) di service terpisah.
 */
@Service
public class TunggakDendaKolService {

  private static final String MODE_HITUNG_LIBUR_NORMAL = "HITUNG_LIBUR_NORMAL";
  private static final String MODE_WADAH = "WADAH_TUNGGAK_LIBUR";

  private static final String DENDA_SISA_PB = "SISA_PB";
  private static final String DENDA_FULL_SALAH_SATU = "FULL_SAMPAI_SALAH_SATU_NOL";
  private static final String DENDA_FULL_KEDUANYA = "FULL_SAMPAI_KEDUANYA_NOL";

  private static final short KOL_DEFAULT = 1;

  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final JtoSettingsRepository jtoSettingsRepository;
  private final KolektibilitasRepository kolekRepository;
  private final ParameterService parameterService;

  public TunggakDendaKolService(
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      InstallmentScheduleRepository scheduleRepository,
      JtoSettingsRepository jtoSettingsRepository,
      KolektibilitasRepository kolekRepository,
      ParameterService parameterService) {
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.scheduleRepository = scheduleRepository;
    this.jtoSettingsRepository = jtoSettingsRepository;
    this.kolekRepository = kolekRepository;
    this.parameterService = parameterService;
  }

  public record Result(
      int contractsProcessed,
      int rowsTouched,
      int rowsAccrued,
      int kolUpdated,
      BigDecimal totalDendaAccrued) {

    public String stepsToken() {
      return "TUNGGAK_DENDA=OK rows="
          + rowsTouched
          + " accrued="
          + rowsAccrued
          + " denda="
          + totalDendaAccrued.toPlainString()
          + ";UPDATE_KOL=OK contracts="
          + contractsProcessed
          + " kolChanged="
          + kolUpdated;
    }
  }

  public Result run(LocalDate businessDate) {
    String modeJto = requireModeJto();
    boolean dIsLibur = parameterService.isLibur(businessDate);
    List<Kolektibilitas> bands = kolekRepository.findAllByOrderByKolAsc();
    if (bands.isEmpty()) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_ENTITY, "Master kolektibilitas belum di-seed.");
    }

    List<LoanContract> active =
        loanContractRepository.findByStatusOrderByIdAsc(LoanContractStatus.ACTIVE);

    int contractsProcessed = 0;
    int rowsTouched = 0;
    int rowsAccrued = 0;
    int kolUpdated = 0;
    BigDecimal totalDenda = BigDecimal.ZERO;

    for (LoanContract loan : active) {
      ContractBalance balance = balanceRepository.findById(loan.getId()).orElse(null);
      if (balance == null) {
        continue;
      }

      List<InstallmentSchedule> rows =
          scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loan.getId());
      if (rows.isEmpty()) {
        continue;
      }

      boolean loanTouched = false;
      BigDecimal thresh = nz(balance.getThreshDendaPct());
      String modeDenda = balance.getModeDenda() != null ? balance.getModeDenda() : DENDA_SISA_PB;

      for (InstallmentSchedule row : rows) {
        RowEffect effect = processRow(row, businessDate, modeJto, dIsLibur, thresh, modeDenda);
        if (effect.touched()) {
          rowsTouched++;
          loanTouched = true;
        }
        if (effect.accrued().compareTo(BigDecimal.ZERO) > 0) {
          rowsAccrued++;
          totalDenda = totalDenda.add(effect.accrued());
        }
        refreshStatusWaktu(row, businessDate);
      }

      short newKol = resolveKol(rows, bands);
      Short oldKol = loan.getKolSaatIni();
      if (oldKol == null || oldKol.shortValue() != newKol) {
        loan.setKolSaatIni(newKol);
        loan.touchUpdatedAt();
        loanContractRepository.save(loan);
        kolUpdated++;
        loanTouched = true;
      }

      // Persist status waktu + field tunggak/denda (sumber kebenaran baris)
      scheduleRepository.saveAll(rows);
      if (loanTouched) {
        contractsProcessed++;
      }
    }

    return new Result(contractsProcessed, rowsTouched, rowsAccrued, kolUpdated, totalDenda);
  }

  private record RowEffect(boolean touched, BigDecimal accrued) {}

  private RowEffect processRow(
      InstallmentSchedule row,
      LocalDate businessDate,
      String modeJto,
      boolean dIsLibur,
      BigDecimal thresh,
      String modeDenda) {

    // PAID + sisa wadah → skip pour; reset libur; denda tidak realisasi
    if (InstallmentStatus.PAID.equals(row.getStatus())) {
      if (row.getHariTunggakLibur() > 0) {
        row.setHariTunggakLibur(0);
        return new RowEffect(true, BigDecimal.ZERO);
      }
      return new RowEffect(false, BigDecimal.ZERO);
    }

    // Belum jatuh tempo untuk accrue (tgl_jto > D) — tidak +tunggak / denda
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
      // hari kerja + tunggak masih 0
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
      // D = libur + tunggak masih 0
      if (MODE_HITUNG_LIBUR_NORMAL.equals(modeJto)) {
        row.setHariTunggak(row.getHariTunggak() + 1);
        n = 1;
        touched = true;
      } else {
        // WADAH: isi wadah, tidak accrue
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

  private BigDecimal accrueDenda(
      InstallmentSchedule row, String modeDenda, BigDecimal thresh, int n) {
    if (n <= 0 || isStopGenerate(row, modeDenda)) {
      return BigDecimal.ZERO;
    }
    BigDecimal dasar = dasarDenda(row, modeDenda);
    if (dasar.compareTo(BigDecimal.ZERO) <= 0) {
      return BigDecimal.ZERO;
    }
    BigDecimal delta =
        dasar
            .multiply(thresh)
            .divide(BigDecimal.valueOf(100), 8, RoundingMode.HALF_UP)
            .setScale(0, RoundingMode.HALF_UP);
    if (delta.compareTo(BigDecimal.ZERO) <= 0) {
      return BigDecimal.ZERO;
    }
    BigDecimal add = delta.multiply(BigDecimal.valueOf(n));
    row.setDenda(nz(row.getDenda()).add(add));
    return add;
  }

  private static boolean isStopGenerate(InstallmentSchedule row, String modeDenda) {
    BigDecimal sisaP = nz(row.getSisaPokok());
    BigDecimal sisaB = nz(row.getSisaBunga());
    String mode = modeDenda == null ? DENDA_SISA_PB : modeDenda.trim().toUpperCase(Locale.ROOT);
    return switch (mode) {
      case DENDA_FULL_SALAH_SATU ->
          sisaP.compareTo(BigDecimal.ZERO) == 0 || sisaB.compareTo(BigDecimal.ZERO) == 0;
      case DENDA_FULL_KEDUANYA ->
          sisaP.compareTo(BigDecimal.ZERO) == 0 && sisaB.compareTo(BigDecimal.ZERO) == 0;
      default -> // SISA_PB
          sisaP.add(sisaB).compareTo(BigDecimal.ZERO) == 0;
    };
  }

  private static BigDecimal dasarDenda(InstallmentSchedule row, String modeDenda) {
    String mode = modeDenda == null ? DENDA_SISA_PB : modeDenda.trim().toUpperCase(Locale.ROOT);
    if (DENDA_SISA_PB.equals(mode)) {
      return nz(row.getSisaPokok()).add(nz(row.getSisaBunga()));
    }
    // FULL_* — P_awal + B_awal baris (saat generate)
    return nz(row.getPokok()).add(nz(row.getBunga()));
  }

  /**
   * Status waktu setelah tunggak: PAID tetap; hari_tunggak ≥ 1 → OVERDUE (termasuk bekas PARTIAL);
   * else tgl_jto ≤ D → DUE atau PARTIAL; else BEFOREDUE.
   */
  private void refreshStatusWaktu(InstallmentSchedule row, LocalDate businessDate) {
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
    // Due / partial (belum real tunggak — mis. masih di wadah libur)
    if (isPartialOutstanding(row)) {
      row.setStatus(InstallmentStatus.PARTIAL);
    } else {
      row.setStatus(InstallmentStatus.DUE);
    }
  }

  private static boolean isPartialOutstanding(InstallmentSchedule row) {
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

  private short resolveKol(List<InstallmentSchedule> rows, List<Kolektibilitas> bands) {
    int maxHari = 0;
    boolean anyOpen = false;
    for (InstallmentSchedule row : rows) {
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
    // Fallback: band terakhir (∞)
    Kolektibilitas last = bands.get(bands.size() - 1);
    return last.getKol() != null ? last.getKol() : KOL_DEFAULT;
  }

  private String requireModeJto() {
    JtoSettings s =
        jtoSettingsRepository
            .findById((short) 1)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.UNPROCESSABLE_ENTITY, "Pengaturan JTO belum di-seed."));
    String mode = s.getModeJto();
    if (mode == null || mode.isBlank()) {
      throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Mode JTO belum diatur.");
    }
    return mode.trim().toUpperCase(Locale.ROOT);
  }

  private static BigDecimal nz(BigDecimal v) {
    return v != null ? v : BigDecimal.ZERO;
  }
}
