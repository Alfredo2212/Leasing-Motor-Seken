package com.motokredit.eod.service;

import com.motokredit.eod.domain.InstallmentEodSnapshot;
import com.motokredit.eod.repo.InstallmentEodSnapshotRepository;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Section 4B.5 — Langkah (6) snapshot angsuran post-EOD (§13.2 E).
 *
 * <p>Salinan state baris setelah (1)–(5), sebelum maju tanggal. Tidak mengganti
 * {@code installment_schedules}. UI preview backdate = menyusul.
 */
@Service
public class SnapshotAngsuranService {

  private final LoanContractRepository loanContractRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final InstallmentEodSnapshotRepository snapshotRepository;

  public SnapshotAngsuranService(
      LoanContractRepository loanContractRepository,
      InstallmentScheduleRepository scheduleRepository,
      InstallmentEodSnapshotRepository snapshotRepository) {
    this.loanContractRepository = loanContractRepository;
    this.scheduleRepository = scheduleRepository;
    this.snapshotRepository = snapshotRepository;
  }

  public record Result(int contracts, int rows, List<InstallmentEodSnapshot> pending) {

    public String stepsToken() {
      return "SNAPSHOT=OK contracts=" + contracts + " rows=" + rows;
    }
  }

  public Result run(LocalDate businessDate) {
    List<InstallmentEodSnapshot> pending = new ArrayList<>();
    int contracts = 0;

    List<LoanContract> active =
        loanContractRepository.findByStatusOrderByIdAsc(LoanContractStatus.ACTIVE);

    for (LoanContract loan : active) {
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
        pending.add(snap);
      }
    }

    return new Result(contracts, pending.size(), pending);
  }

  public void persist(Long eodRunId, Result result) {
    if (result == null || result.pending() == null || result.pending().isEmpty()) {
      return;
    }
    for (InstallmentEodSnapshot s : result.pending()) {
      s.setEodRunId(eodRunId);
    }
    snapshotRepository.saveAll(result.pending());
  }
}
