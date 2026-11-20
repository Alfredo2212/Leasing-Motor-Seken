package com.motokredit.eod.service;

import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalKeteranganHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.agunan.repo.AgunanRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.EodPpkaStubJournal;
import com.motokredit.eod.repo.EodPpkaStubJournalRepository;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.parameter.domain.KolektibilitasPpkaCoa;
import com.motokredit.master.parameter.repo.KolektibilitasPpkaCoaRepository;
import com.motokredit.master.parameter.service.KolektibilitasPpkaService;
import com.motokredit.master.parameter.domain.Kolektibilitas;
import com.motokredit.master.parameter.repo.KolektibilitasRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Section 4B.5 — Langkah (5) PPKA di dalam EOD (§5.11 / §13.6).
 *
 * <p>Update {@code saldo_ppka_tercatat}; stub audit + jurnal GL jika delta ≠ 0. Satu kontrak
 * gagal → seluruh EOD gagal. KOL keputusan = KOL CIF; tanpa taksasi valid → ΣT = 0 (tidak throw).
 */
@Service
public class PpkaEodService {

  private static final BigDecimal HAIRCUT_FACTOR = new BigDecimal("0.80");
  private static final short KOL_DEFAULT = 1;

  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final KolektibilitasRepository kolekRepository;
  private final AgunanRepository agunanRepository;
  private final KolektibilitasPpkaService ppkaService;
  private final KolektibilitasPpkaCoaRepository ppkaCoaRepository;
  private final EodPpkaStubJournalRepository stubJournalRepository;
  private final JurnalService jurnalService;
  private final JurnalKeteranganHelper jurnalKeteranganHelper;
  private final CabangTrxJurnalService cabangTrxJurnalService;

  public PpkaEodService(
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      KolektibilitasRepository kolekRepository,
      AgunanRepository agunanRepository,
      KolektibilitasPpkaService ppkaService,
      KolektibilitasPpkaCoaRepository ppkaCoaRepository,
      EodPpkaStubJournalRepository stubJournalRepository,
      JurnalService jurnalService,
      JurnalKeteranganHelper jurnalKeteranganHelper,
      CabangTrxJurnalService cabangTrxJurnalService) {
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.kolekRepository = kolekRepository;
    this.agunanRepository = agunanRepository;
    this.ppkaService = ppkaService;
    this.ppkaCoaRepository = ppkaCoaRepository;
    this.stubJournalRepository = stubJournalRepository;
    this.jurnalService = jurnalService;
    this.jurnalKeteranganHelper = jurnalKeteranganHelper;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
  }

  public record Result(
      int contractsProcessed, int journalsWritten, BigDecimal totalAbsDelta, List<EodPpkaStubJournal> pending) {

    public String stepsToken() {
      return "PPKA=OK contracts="
          + contractsProcessed
          + " journals="
          + journalsWritten
          + " absDelta="
          + totalAbsDelta.toPlainString();
    }
  }

  public Result run(LocalDate businessDate) {
    ppkaService.requireCompleteForDropping();
    KolektibilitasPpkaCoa mapping =
        ppkaCoaRepository
            .findById(KolektibilitasPpkaCoa.SINGLETON_ID)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "Mapping PPKA belum diinisialisasi."));

    List<EodPpkaStubJournal> pending = new ArrayList<>();
    BigDecimal totalAbs = BigDecimal.ZERO;
    int processed = 0;

    List<LoanContract> active =
        loanContractRepository.findByStatusOrderByIdAsc(LoanContractStatus.ACTIVE);

    for (LoanContract loan : active) {
      short kolCif = loan.getKolCif() != null ? loan.getKolCif() : KOL_DEFAULT;
      BigDecimal baki = resolveBaki(loan.getId());
      BigDecimal pct = resolvePpkaPct(kolCif);

      BigDecimal sigmaT = null;
      BigDecimal target;
      if (kolCif >= 3) {
        // Tanpa taksasi valid / sum null → ΣT = 0; lanjut rumus KOL 3–5 (tidak hard-fail).
        if (agunanRepository.countWithValidTaksasi(loan.getId()) > 0) {
          sigmaT = nz(agunanRepository.sumNilaiTaksasiByLoan(loan.getId()));
        } else {
          sigmaT = BigDecimal.ZERO;
        }
        BigDecimal haircut = sigmaT.multiply(HAIRCUT_FACTOR);
        if (haircut.compareTo(baki) >= 0) {
          target = BigDecimal.ZERO;
        } else {
          target =
              baki.subtract(haircut)
                  .multiply(pct)
                  .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
        }
      } else {
        // KOL CIF 1–2
        target = baki.multiply(pct).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
      }

      BigDecimal saldo = nz(loan.getSaldoPpkaTercatat());
      BigDecimal delta = target.subtract(saldo);
      processed++;

      if (delta.compareTo(BigDecimal.ZERO) == 0) {
        continue;
      }

      EodPpkaStubJournal stub = new EodPpkaStubJournal();
      stub.setBusinessDate(businessDate);
      stub.setLoanContractId(loan.getId());
      stub.setKolSaatItu(kolCif);
      stub.setBakiDebet(baki);
      stub.setPpkaPct(pct);
      stub.setSigmaTaksasi(sigmaT);
      stub.setTargetPpka(target);
      stub.setSaldoSebelum(saldo);
      stub.setDelta(delta);

      if (delta.compareTo(BigDecimal.ZERO) > 0) {
        // tambah: Dr Beban / Cr Aset
        stub.setJenis(EodPpkaStubJournal.JENIS_FORM);
        stub.setCoaDebetId(mapping.getCoaBebanPencadanganId());
        stub.setCoaKreditId(mapping.getCoaAsetPencadanganId());
      } else {
        // pemulihan: Dr Aset / Cr Pendapatan Pemulihan
        stub.setJenis(EodPpkaStubJournal.JENIS_ADJUST);
        stub.setCoaDebetId(mapping.getCoaAsetPencadanganId());
        stub.setCoaKreditId(mapping.getCoaPendapatanPemulihanId());
      }

      pending.add(stub);
      totalAbs = totalAbs.add(delta.abs());

      // Jurnal GL segera (source_id diisi setelah persist stub — pakai loanId sementara)
      String eventType =
          delta.compareTo(BigDecimal.ZERO) > 0
              ? JournalEventTypes.PPKA_FORM
              : JournalEventTypes.PPKA_ADJUST;
      // PHASE 15.15 — 3-leaf PPKA Master Kredit: tag cabang kontrak (Cabang §15.2).
      String kodeCabangKontrak = cabangTrxJurnalService.resolveKodeCabangNorek(loan);
      cabangTrxJurnalService.assertCabangSiapUntukTag(kodeCabangKontrak);
      jurnalService.postPair(
          businessDate,
          eventType,
          "PPKA EOD "
              + jurnalKeteranganHelper.kreditAnDebitur(loan)
              + " delta="
              + delta.toPlainString(),
          null,
          stub.getCoaDebetId(),
          stub.getCoaKreditId(),
          delta.abs(),
          JournalEventTypes.SRC_EOD_PPKA,
          loan.getId(),
          loan.getId(),
          null,
          null,
          null,
          false,
          kodeCabangKontrak);

      loan.setSaldoPpkaTercatat(target);
      loan.touchUpdatedAt();
      loanContractRepository.save(loan);
    }

    return new Result(processed, pending.size(), totalAbs, pending);
  }

  public void persistJournals(Long eodRunId, Result result) {
    if (result == null || result.pending() == null || result.pending().isEmpty()) {
      return;
    }
    for (EodPpkaStubJournal j : result.pending()) {
      j.setEodRunId(eodRunId);
    }
    stubJournalRepository.saveAll(result.pending());
  }

  private BigDecimal resolveBaki(Long loanId) {
    return balanceRepository
        .findById(loanId)
        .map(ContractBalance::getSaldoBerjalan)
        .map(PpkaEodService::nz)
        .orElse(BigDecimal.ZERO);
  }

  private BigDecimal resolvePpkaPct(short kol) {
    Kolektibilitas k =
        kolekRepository
            .findById(kol)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Master kolektibilitas KOL " + kol + " belum di-seed."));
    if (k.getPpkaPct() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "PPKA % KOL " + kol + " belum diatur di Master Parameter Kolektibilitas.");
    }
    return k.getPpkaPct();
  }

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }
}
