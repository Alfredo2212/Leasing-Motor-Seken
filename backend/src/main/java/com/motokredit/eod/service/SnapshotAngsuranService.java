package com.motokredit.eod.service;

import com.motokredit.agunan.domain.Agunan;
import com.motokredit.agunan.domain.AgunanStatus;
import com.motokredit.agunan.repo.AgunanRepository;
import com.motokredit.eod.domain.AgunanEodSnapshot;
import com.motokredit.eod.domain.ContractEodSnapshot;
import com.motokredit.eod.domain.InstallmentEodSnapshot;
import com.motokredit.eod.repo.AgunanEodSnapshotRepository;
import com.motokredit.eod.repo.ContractEodSnapshotRepository;
import com.motokredit.eod.repo.InstallmentEodSnapshotRepository;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Section 4B.5 — Langkah (6) snapshot angsuran + baki kontrak post-EOD (§13.2 E).
 *
 * <p>Salinan state setelah (1)–(5), sebelum maju tanggal. Tidak mengganti
 * {@code installment_schedules} / {@code contract_balances} / {@code agunan}. Snapshot menyimpan
 * KOL rekening ({@code kol_saat_itu}), KOL CIF ({@code kol_cif_saat_itu}), saldo titipan, saldo
 * PPKA, dan agunan COMPLETE. {@code agunan_disalin=true} berarti penyalinan agunan dijalankan,
 * termasuk bila tidak ada baris COMPLETE.
 */
@Service
public class SnapshotAngsuranService {

  private final LoanContractRepository loanContractRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final ContractBalanceRepository balanceRepository;
  private final AgunanRepository agunanRepository;
  private final InstallmentEodSnapshotRepository snapshotRepository;
  private final ContractEodSnapshotRepository contractSnapshotRepository;
  private final AgunanEodSnapshotRepository agunanSnapshotRepository;

  public SnapshotAngsuranService(
      LoanContractRepository loanContractRepository,
      InstallmentScheduleRepository scheduleRepository,
      ContractBalanceRepository balanceRepository,
      AgunanRepository agunanRepository,
      InstallmentEodSnapshotRepository snapshotRepository,
      ContractEodSnapshotRepository contractSnapshotRepository,
      AgunanEodSnapshotRepository agunanSnapshotRepository) {
    this.loanContractRepository = loanContractRepository;
    this.scheduleRepository = scheduleRepository;
    this.balanceRepository = balanceRepository;
    this.agunanRepository = agunanRepository;
    this.snapshotRepository = snapshotRepository;
    this.contractSnapshotRepository = contractSnapshotRepository;
    this.agunanSnapshotRepository = agunanSnapshotRepository;
  }

  public record Result(
      int contracts,
      int rows,
      List<InstallmentEodSnapshot> pending,
      int contractSnaps,
      List<ContractEodSnapshot> pendingContracts,
      List<AgunanEodSnapshot> pendingAgunan) {

    public String stepsToken() {
      return "SNAPSHOT=OK contracts="
          + contracts
          + " rows="
          + rows
          + " contractSnaps="
          + contractSnaps;
    }
  }

  public Result run(LocalDate businessDate) {
    List<InstallmentEodSnapshot> pending = new ArrayList<>();
    List<ContractEodSnapshot> pendingContracts = new ArrayList<>();
    List<AgunanEodSnapshot> pendingAgunan = new ArrayList<>();
    int contracts = 0;

    List<LoanContract> active =
        loanContractRepository.findByStatusOrderByIdAsc(LoanContractStatus.ACTIVE);

    Map<Long, ContractBalance> balancesByLoanId = loadBalances(active);

    for (LoanContract loan : active) {
      ContractBalance balance = balancesByLoanId.get(loan.getId());
      ContractEodSnapshot contractSnap = new ContractEodSnapshot();
      contractSnap.setBusinessDate(businessDate);
      contractSnap.setLoanContractId(loan.getId());
      contractSnap.setBakiDebet(resolveBaki(balance));
      contractSnap.setKolSaatItu(loan.getKolSaatIni());
      contractSnap.setKolCifSaatItu(loan.getKolCif());
      contractSnap.setSaldoTitipan(resolveTitipan(balance));
      contractSnap.setSaldoPpka(resolvePpka(loan));
      contractSnap.setAgunanDisalin(true);
      pendingContracts.add(contractSnap);

      for (Agunan agunan :
          agunanRepository.findByLoanContractIdOrderByCreatedAtDesc(loan.getId())) {
        if (!AgunanStatus.COMPLETE.equals(agunan.getStatus())) {
          continue;
        }
        pendingAgunan.add(copyAgunan(businessDate, loan.getId(), agunan));
      }

      List<InstallmentSchedule> rows =
          scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loan.getId());
      if (rows.isEmpty()) {
        continue;
      }
      contracts++;
      for (InstallmentSchedule row : rows) {
        InstallmentEodSnapshot snap = new InstallmentEodSnapshot();
        snap.setBusinessDate(businessDate);
        snap.setLoanContractId(loan.getId());
        snap.setInstallmentScheduleId(row.getId());
        snap.setNoAngsuran(row.getNoAngsuran());
        snap.setTglJatuhTempo(row.getTglJatuhTempo());
        snap.setPokok(row.getPokok());
        snap.setBunga(row.getBunga());
        snap.setTotal(row.getTotal());
        snap.setSisaPokok(row.getSisaPokok());
        snap.setSisaBunga(row.getSisaBunga());
        snap.setDenda(row.getDenda());
        snap.setHariTunggak(row.getHariTunggak());
        snap.setHariTunggakLibur(row.getHariTunggakLibur());
        snap.setStatus(row.getStatus());
        snap.setKolSaatItu(loan.getKolSaatIni());
        snap.setKolCifSaatItu(loan.getKolCif());
        pending.add(snap);
      }
    }

    return new Result(
        contracts,
        pending.size(),
        pending,
        pendingContracts.size(),
        pendingContracts,
        pendingAgunan);
  }

  public void persist(Long eodRunId, Result result) {
    if (result == null) {
      return;
    }
    if (result.pending() != null && !result.pending().isEmpty()) {
      for (InstallmentEodSnapshot s : result.pending()) {
        s.setEodRunId(eodRunId);
      }
      snapshotRepository.saveAll(result.pending());
    }
    if (result.pendingContracts() != null && !result.pendingContracts().isEmpty()) {
      for (ContractEodSnapshot s : result.pendingContracts()) {
        s.setEodRunId(eodRunId);
      }
      contractSnapshotRepository.saveAll(result.pendingContracts());
    }
    if (result.pendingAgunan() != null && !result.pendingAgunan().isEmpty()) {
      for (AgunanEodSnapshot s : result.pendingAgunan()) {
        s.setEodRunId(eodRunId);
      }
      agunanSnapshotRepository.saveAll(result.pendingAgunan());
    }
  }

  private Map<Long, ContractBalance> loadBalances(List<LoanContract> active) {
    Map<Long, ContractBalance> map = new HashMap<>();
    if (active.isEmpty()) {
      return map;
    }
    List<Long> ids = active.stream().map(LoanContract::getId).toList();
    for (ContractBalance bal : balanceRepository.findAllById(ids)) {
      map.put(bal.getLoanContractId(), bal);
    }
    return map;
  }

  /** Sama dengan PPKA {@code resolveBaki}: saldo_berjalan, default 0. */
  private static BigDecimal resolveBaki(ContractBalance balance) {
    if (balance == null || balance.getSaldoBerjalan() == null) {
      return BigDecimal.ZERO;
    }
    return balance.getSaldoBerjalan();
  }

  /** Saldo titipan kontrak, atau 0 bila baris saldo atau nominalnya null. */
  private static BigDecimal resolveTitipan(ContractBalance balance) {
    if (balance == null || balance.getSaldoTitipan() == null) {
      return BigDecimal.ZERO;
    }
    return balance.getSaldoTitipan();
  }

  /** Saldo PPKA tercatat, atau 0 bila null. */
  private static BigDecimal resolvePpka(LoanContract loan) {
    if (loan.getSaldoPpkaTercatat() == null) {
      return BigDecimal.ZERO;
    }
    return loan.getSaldoPpkaTercatat();
  }

  private static AgunanEodSnapshot copyAgunan(
      LocalDate businessDate, Long loanContractId, Agunan agunan) {
    AgunanEodSnapshot snap = new AgunanEodSnapshot();
    snap.setBusinessDate(businessDate);
    snap.setLoanContractId(loanContractId);
    snap.setAgunanId(agunan.getId());
    snap.setJenisKendaraan(agunan.getJenisKendaraan());
    snap.setMerk(agunan.getMerk());
    snap.setTipe(agunan.getTipe());
    snap.setTahunPembuatan(agunan.getTahunPembuatan());
    snap.setNomorPolisi(agunan.getNomorPolisi());
    snap.setNomorMesin(agunan.getNomorMesin());
    snap.setNomorRangka(agunan.getNomorRangka());
    snap.setNilaiTaksasi(agunan.getNilaiTaksasi());
    return snap;
  }
}
