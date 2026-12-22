package com.motokredit.eod.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.TunggakDendaKolEngine.RowEffect;
import com.motokredit.eod.service.TunggakDendaKolEngine.RowState;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Section 4B.4 — Langkah (3) hari tunggak + denda + (4) status waktu + KOL di dalam EOD.
 *
 * <p>§5.8 B5 / §13.2: +1 / wadah / pour + accrue n×delta (akumulasi, bukan timpa). Snapshot
 * thresh/mode denda dari {@code contract_balances}. Mode JTO + hari libur = global live.
 * Tanpa tabel audit baru — sumber kebenaran = {@code installment_schedules} +
 * {@code loan_contracts.kol_saat_ini}. Setelah KOL rekening: denormalisasi {@code kol_cif} =
 * MAX(kol_saat_ini) per debtor_id (ACTIVE). PPKA + snapshot = langkah (5)+(6) di service terpisah.
 */
@Service
public class TunggakDendaKolService {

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
      int kolCifUpdated,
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
          + kolUpdated
          + " kolCifChanged="
          + kolCifUpdated;
    }
  }

  public Result run(LocalDate businessDate) {
    String modeJto = requireModeJto();
    boolean dIsLibur = parameterService.isLibur(businessDate);
    List<Kolektibilitas> bands = requireKolekBands();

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
      BigDecimal thresh = TunggakDendaKolEngine.nz(balance.getThreshDendaPct());
      String modeDenda =
          balance.getModeDenda() != null
              ? balance.getModeDenda()
              : TunggakDendaKolEngine.DENDA_SISA_PB;

      List<RowState> states = new ArrayList<>(rows.size());
      for (InstallmentSchedule row : rows) {
        RowState state = toState(row);
        RowEffect effect =
            TunggakDendaKolEngine.processRow(
                state, businessDate, modeJto, dIsLibur, thresh, modeDenda);
        if (effect.touched()) {
          rowsTouched++;
          loanTouched = true;
        }
        if (effect.accrued().compareTo(BigDecimal.ZERO) > 0) {
          rowsAccrued++;
          totalDenda = totalDenda.add(effect.accrued());
        }
        TunggakDendaKolEngine.refreshStatusWaktu(state, businessDate);
        applyState(row, state);
        states.add(state);
      }

      short newKol = TunggakDendaKolEngine.resolveKol(states, bands);
      Short oldKol = loan.getKolSaatIni();
      if (oldKol == null || oldKol.shortValue() != newKol) {
        loan.setKolSaatIni(newKol);
        loan.touchUpdatedAt();
        loanContractRepository.save(loan);
        kolUpdated++;
        loanTouched = true;
      }

      scheduleRepository.saveAll(rows);
      if (loanTouched) {
        contractsProcessed++;
      }
    }

    int kolCifUpdated = refreshKolCif(active);
    return new Result(
        contractsProcessed, rowsTouched, rowsAccrued, kolUpdated, kolCifUpdated, totalDenda);
  }

  /**
   * Setelah KOL rekening ter-update: set {@code kol_cif} = MAX({@code kol_saat_ini}) per
   * debtor_id pada semua kontrak ACTIVE (null KOL rekening → {@link TunggakDendaKolEngine#KOL_DEFAULT}).
   */
  private int refreshKolCif(List<LoanContract> active) {
    Map<Long, Short> maxKolByDebtor = new HashMap<>();
    for (LoanContract loan : active) {
      if (loan.getDebtorId() == null) {
        continue;
      }
      short kol =
          loan.getKolSaatIni() != null
              ? loan.getKolSaatIni()
              : TunggakDendaKolEngine.KOL_DEFAULT;
      maxKolByDebtor.merge(
          loan.getDebtorId(), kol, (a, b) -> a >= b ? a : b);
    }

    List<LoanContract> dirty = new ArrayList<>();
    for (LoanContract loan : active) {
      if (loan.getDebtorId() == null) {
        continue;
      }
      Short maxKol = maxKolByDebtor.get(loan.getDebtorId());
      if (maxKol == null) {
        continue;
      }
      if (loan.getKolCif() == null || loan.getKolCif().shortValue() != maxKol) {
        loan.setKolCif(maxKol);
        loan.touchUpdatedAt();
        dirty.add(loan);
      }
    }
    if (!dirty.isEmpty()) {
      loanContractRepository.saveAll(dirty);
    }
    return dirty.size();
  }

  /**
   * Setelah kontrak keluar ACTIVE (mis. PAID_OFF): null-kan {@code kol_cif} kontrak itu, lalu
   * sync sibling ACTIVE ke MAX({@code kol_saat_ini}) per debtor_id — agar keputusan operasional
   * tidak memakai KOL CIF lama yang ikut rekening yang sudah lunas.
   */
  public void refreshKolCifAfterLeftActive(LoanContract left) {
    if (left == null) {
      return;
    }
    List<LoanContract> dirty = new ArrayList<>();
    if (left.getKolCif() != null) {
      left.setKolCif(null);
      left.touchUpdatedAt();
      dirty.add(left);
    }

    Long debtorId = left.getDebtorId();
    if (debtorId == null) {
      if (!dirty.isEmpty()) {
        loanContractRepository.saveAll(dirty);
      }
      return;
    }

    List<LoanContract> siblings = loanContractRepository.findByDebtorIdOrderByIdAsc(debtorId);
    List<LoanContract> activeSiblings = new ArrayList<>();
    short maxKol = TunggakDendaKolEngine.KOL_DEFAULT;
    boolean anyActive = false;
    for (LoanContract sibling : siblings) {
      if (sibling.getId() != null && sibling.getId().equals(left.getId())) {
        continue;
      }
      if (!LoanContractStatus.ACTIVE.equals(sibling.getStatus())) {
        if (sibling.getKolCif() != null) {
          sibling.setKolCif(null);
          sibling.touchUpdatedAt();
          dirty.add(sibling);
        }
        continue;
      }
      activeSiblings.add(sibling);
      short siblingKol =
          sibling.getKolSaatIni() != null
              ? sibling.getKolSaatIni()
              : TunggakDendaKolEngine.KOL_DEFAULT;
      if (!anyActive || siblingKol > maxKol) {
        maxKol = siblingKol;
        anyActive = true;
      }
    }
    for (LoanContract sibling : activeSiblings) {
      if (sibling.getKolCif() == null || sibling.getKolCif().shortValue() != maxKol) {
        sibling.setKolCif(maxKol);
        sibling.touchUpdatedAt();
        dirty.add(sibling);
      }
    }
    if (!dirty.isEmpty()) {
      loanContractRepository.saveAll(dirty);
    }
  }

  /**
   * Setelah kontrak kembali ACTIVE (reverse pelunasan): hitung ulang {@code kol_cif} CIF termasuk
   * rekening ini.
   */
  public void refreshKolCifAfterReenterActive(LoanContract entered) {
    if (entered == null || entered.getDebtorId() == null) {
      return;
    }
    List<LoanContract> siblings = loanContractRepository.findByDebtorIdOrderByIdAsc(entered.getDebtorId());
    short maxKol = TunggakDendaKolEngine.KOL_DEFAULT;
    boolean anyActive = false;
    List<LoanContract> active = new ArrayList<>();
    for (LoanContract sibling : siblings) {
      if (!LoanContractStatus.ACTIVE.equals(sibling.getStatus())) {
        continue;
      }
      active.add(sibling);
      short siblingKol =
          sibling.getKolSaatIni() != null
              ? sibling.getKolSaatIni()
              : TunggakDendaKolEngine.KOL_DEFAULT;
      if (!anyActive || siblingKol > maxKol) {
        maxKol = siblingKol;
        anyActive = true;
      }
    }
    if (!anyActive) {
      return;
    }
    List<LoanContract> dirty = new ArrayList<>();
    for (LoanContract sibling : active) {
      if (sibling.getKolCif() == null || sibling.getKolCif().shortValue() != maxKol) {
        sibling.setKolCif(maxKol);
        sibling.touchUpdatedAt();
        dirty.add(sibling);
      }
    }
    if (!dirty.isEmpty()) {
      loanContractRepository.saveAll(dirty);
    }
  }

  /** Mode JTO global (untuk proyeksi as-of). */
  public String requireModeJto() {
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

  /** Band kolektibilitas terurut (untuk proyeksi as-of). */
  public List<Kolektibilitas> requireKolekBands() {
    List<Kolektibilitas> bands = kolekRepository.findAllByOrderByKolAsc();
    if (bands.isEmpty()) {
      throw new ApiException(
          HttpStatus.UNPROCESSABLE_ENTITY, "Master kolektibilitas belum di-seed.");
    }
    return bands;
  }

  public static RowState toState(InstallmentSchedule row) {
    RowState state = new RowState();
    state.setTglJatuhTempo(row.getTglJatuhTempo());
    state.setPokok(row.getPokok());
    state.setBunga(row.getBunga());
    state.setSisaPokok(row.getSisaPokok());
    state.setSisaBunga(row.getSisaBunga());
    state.setDenda(row.getDenda());
    state.setHariTunggak(row.getHariTunggak());
    state.setHariTunggakLibur(row.getHariTunggakLibur());
    state.setStatus(row.getStatus());
    return state;
  }

  private static void applyState(InstallmentSchedule row, RowState state) {
    row.setHariTunggak(state.getHariTunggak());
    row.setHariTunggakLibur(state.getHariTunggakLibur());
    row.setDenda(state.getDenda());
    row.setStatus(state.getStatus());
  }
}
