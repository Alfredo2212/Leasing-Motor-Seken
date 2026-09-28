package com.motokredit.eod.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.AutoDebetAllocation;
import com.motokredit.eod.repo.AutoDebetAllocationRepository;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.parameter.domain.Kolektibilitas;
import com.motokredit.master.parameter.repo.KolektibilitasRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Section 4B.2 — Langkah AUTO DEBET di dalam EOD.
 *
 * <p>Promote BEFOREDUE→DUE bila tgl_jto ≤ D; potong saldo titipan OVERDUE→DUE/PARTIAL; urutan
 * P/B/D dari master kolek (KOL kontrak saat ini). Jurnal AUTO_DEBIT = Phase 6 (skip).
 */
@Service
public class AutoDebetService {

  private static final short KOL_DEFAULT = 1;

  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final KolektibilitasRepository kolekRepository;
  private final AutoDebetAllocationRepository allocationRepository;

  public AutoDebetService(
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      InstallmentScheduleRepository scheduleRepository,
      KolektibilitasRepository kolekRepository,
      AutoDebetAllocationRepository allocationRepository) {
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.scheduleRepository = scheduleRepository;
    this.kolekRepository = kolekRepository;
    this.allocationRepository = allocationRepository;
  }

  public record Result(
      int contractsProcessed,
      int contractsSkippedNoTitipan,
      int allocations,
      BigDecimal totalPotong,
      List<AutoDebetAllocation> pendingAllocations) {

    public String stepsToken() {
      return "AUTO_DEBET=OK contracts="
          + contractsProcessed
          + " skipTitipan="
          + contractsSkippedNoTitipan
          + " allocs="
          + allocations
          + " total="
          + totalPotong.toPlainString();
    }
  }

  /**
   * Jalankan auto debet untuk semua kontrak ACTIVE pada tanggal bisnis D.
   * Alokasi dikembalikan tanpa eod_run_id — caller set + persist setelah EodRun tersimpan.
   */
  public Result run(LocalDate businessDate) {
    List<LoanContract> active =
        loanContractRepository.findByStatusOrderByIdAsc(LoanContractStatus.ACTIVE);

    int processed = 0;
    int skipped = 0;
    BigDecimal totalPotong = BigDecimal.ZERO;
    List<AutoDebetAllocation> allAllocs = new ArrayList<>();

    for (LoanContract loan : active) {
      ContractBalance balance = balanceRepository.findById(loan.getId()).orElse(null);
      if (balance == null) {
        continue;
      }
      if (nz(balance.getSaldoTitipan()).compareTo(BigDecimal.ZERO) <= 0) {
        skipped++;
        continue;
      }

      List<InstallmentSchedule> rows =
          scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loan.getId());
      promoteDue(rows, businessDate);

      short kol = loan.getKolSaatIni() != null ? loan.getKolSaatIni() : KOL_DEFAULT;
      String urutan = requireUrutan(kol);

      List<InstallmentSchedule> eligible = eligibleSorted(rows);
      if (eligible.isEmpty()) {
        scheduleRepository.saveAll(rows);
        continue;
      }

      BigDecimal saldo = balance.getSaldoTitipan();
      List<AutoDebetAllocation> loanAllocs = new ArrayList<>();

      for (InstallmentSchedule row : eligible) {
        if (saldo.compareTo(BigDecimal.ZERO) <= 0) {
          break;
        }
        if (!hasOutstanding(row)) {
          continue;
        }

        BigDecimal sebelum = saldo;
        String statusSebelum = row.getStatus();
        BigDecimal potongP = BigDecimal.ZERO;
        BigDecimal potongB = BigDecimal.ZERO;
        BigDecimal potongD = BigDecimal.ZERO;

        for (char comp : parseUrutan(urutan)) {
          if (saldo.compareTo(BigDecimal.ZERO) <= 0) {
            break;
          }
          if (comp == 'P') {
            BigDecimal take = min(saldo, nz(row.getSisaPokok()));
            if (take.compareTo(BigDecimal.ZERO) > 0) {
              row.setSisaPokok(row.getSisaPokok().subtract(take));
              saldo = saldo.subtract(take);
              potongP = potongP.add(take);
              balance.setSaldoBerjalan(nz(balance.getSaldoBerjalan()).subtract(take));
            }
          } else if (comp == 'B') {
            BigDecimal take = min(saldo, nz(row.getSisaBunga()));
            if (take.compareTo(BigDecimal.ZERO) > 0) {
              row.setSisaBunga(row.getSisaBunga().subtract(take));
              saldo = saldo.subtract(take);
              potongB = potongB.add(take);
            }
          } else if (comp == 'D') {
            BigDecimal take = min(saldo, nz(row.getDenda()));
            if (take.compareTo(BigDecimal.ZERO) > 0) {
              row.setDenda(row.getDenda().subtract(take));
              saldo = saldo.subtract(take);
              potongD = potongD.add(take);
            }
          }
        }

        BigDecimal rowTotal = potongP.add(potongB).add(potongD);
        if (rowTotal.compareTo(BigDecimal.ZERO) <= 0) {
          continue;
        }

        String statusSesudah = resolveStatusAfter(row);
        row.setStatus(statusSesudah);

        AutoDebetAllocation alloc = new AutoDebetAllocation();
        alloc.setBusinessDate(businessDate);
        alloc.setLoanContractId(loan.getId());
        alloc.setInstallmentScheduleId(row.getId());
        alloc.setNoAngsuran(row.getNoAngsuran());
        alloc.setKolSaatItu(kol);
        alloc.setUrutanPemotongan(urutan);
        alloc.setPotongPokok(potongP);
        alloc.setPotongBunga(potongB);
        alloc.setPotongDenda(potongD);
        alloc.setTotalPotong(rowTotal);
        alloc.setSaldoTitipanSebelum(sebelum);
        alloc.setSaldoTitipanSesudah(saldo);
        alloc.setStatusBarisSebelum(statusSebelum);
        alloc.setStatusBarisSesudah(statusSesudah);
        loanAllocs.add(alloc);
        totalPotong = totalPotong.add(rowTotal);
      }

      balance.setSaldoTitipan(saldo);
      balance.touchUpdatedAt();
      balanceRepository.save(balance);
      scheduleRepository.saveAll(rows);

      if (!loanAllocs.isEmpty()) {
        processed++;
        allAllocs.addAll(loanAllocs);
      }
    }

    return new Result(processed, skipped, allAllocs.size(), totalPotong, allAllocs);
  }

  public void persistAllocations(Long eodRunId, Result result) {
    if (result == null || result.pendingAllocations().isEmpty()) {
      return;
    }
    for (AutoDebetAllocation a : result.pendingAllocations()) {
      a.setEodRunId(eodRunId);
    }
    allocationRepository.saveAll(result.pendingAllocations());
  }

  private void promoteDue(List<InstallmentSchedule> rows, LocalDate businessDate) {
    for (InstallmentSchedule row : rows) {
      if (InstallmentStatus.PAID.equals(row.getStatus())) {
        continue;
      }
      if (InstallmentStatus.BEFOREDUE.equals(row.getStatus())
          && !row.getTglJatuhTempo().isAfter(businessDate)) {
        row.setStatus(InstallmentStatus.DUE);
      }
    }
  }

  private List<InstallmentSchedule> eligibleSorted(List<InstallmentSchedule> rows) {
    return rows.stream()
        .filter(this::isEligible)
        .sorted(
            Comparator
                // OVERDUE dulu (0), lalu DUE + PARTIAL (1)
                .comparingInt((InstallmentSchedule r) -> InstallmentStatus.OVERDUE.equals(r.getStatus()) ? 0 : 1)
                // Di bucket OVERDUE: JTO paling awal, lalu hari tunggak terbanyak
                .thenComparing(InstallmentSchedule::getTglJatuhTempo)
                .thenComparing(Comparator.comparingInt(InstallmentSchedule::getHariTunggak).reversed())
                .thenComparingInt(InstallmentSchedule::getNoAngsuran))
        .toList();
  }

  private boolean isEligible(InstallmentSchedule row) {
    if (InstallmentStatus.PAID.equals(row.getStatus())
        || InstallmentStatus.BEFOREDUE.equals(row.getStatus())) {
      return false;
    }
    if (!(InstallmentStatus.OVERDUE.equals(row.getStatus())
        || InstallmentStatus.DUE.equals(row.getStatus())
        || InstallmentStatus.PARTIAL.equals(row.getStatus()))) {
      return false;
    }
    return hasOutstanding(row);
  }

  private boolean hasOutstanding(InstallmentSchedule row) {
    return nz(row.getSisaPokok()).compareTo(BigDecimal.ZERO) > 0
        || nz(row.getSisaBunga()).compareTo(BigDecimal.ZERO) > 0
        || nz(row.getDenda()).compareTo(BigDecimal.ZERO) > 0;
  }

  private String resolveStatusAfter(InstallmentSchedule row) {
    return hasOutstanding(row) ? InstallmentStatus.PARTIAL : InstallmentStatus.PAID;
  }

  private String requireUrutan(short kol) {
    Kolektibilitas k =
        kolekRepository
            .findById(kol)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "Master kolektibilitas KOL " + kol + " belum di-seed."));
    String urutan = k.getUrutanPemotongan();
    if (urutan == null || urutan.isBlank()) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_ENTITY,
          "Urutan pemotongan KOL " + kol + " belum diatur.");
    }
    return urutan.trim().toUpperCase(Locale.ROOT);
  }

  /** Parse "P-B-D" → ['P','B','D']. */
  static char[] parseUrutan(String urutan) {
    String[] parts = urutan.split("-");
    if (parts.length != 3) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_ENTITY, "Urutan pemotongan tidak valid: " + urutan);
    }
    char[] out = new char[3];
    for (int i = 0; i < 3; i++) {
      String p = parts[i].trim();
      if (p.length() != 1 || ("PBD".indexOf(p.charAt(0)) < 0)) {
        throw new ApiException(
            HttpStatus.UNPROCESSABLE_ENTITY, "Urutan pemotongan tidak valid: " + urutan);
      }
      out[i] = p.charAt(0);
    }
    return out;
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }

  private static BigDecimal min(BigDecimal a, BigDecimal b) {
    return a.compareTo(b) <= 0 ? a : b;
  }
}
