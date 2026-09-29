package com.motokredit.loan.service;

import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.AmortisasiBiayaService;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.ActivationStubJournal;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractBiaya;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ActivationStubJournalRepository;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractBiayaRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.kredit.domain.MasterKreditJenisBiaya;
import com.motokredit.master.parameter.domain.KolektibilitasPpkaCoa;
import com.motokredit.master.parameter.repo.KolektibilitasPpkaCoaRepository;
import com.motokredit.master.kredit.service.MasterKreditJenisBiayaService;
import com.motokredit.master.parameter.service.KolektibilitasPpkaService;
import com.motokredit.master.parameter.domain.AutoDebetSettings;
import com.motokredit.master.parameter.domain.Kolektibilitas;
import com.motokredit.master.parameter.repo.AutoDebetSettingsRepository;
import com.motokredit.master.parameter.repo.KolektibilitasRepository;
import com.motokredit.penomoran.service.PenomoranService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Section 3.3 — Setuju → ACTIVE + nomor + rekening + jadwal + snapshot + PPKA awal + Pair 1 stub.
 * Section 6.2.2 — Pair 1 stub mengisi COA dari Master Kredit; seed amor hanya mode amor.
 * Phase 6.3.1 — jurnal AUTO Pair 1 + PPKA awal ke GL.
 */
@Service
public class DroppingAktivasiService implements DroppingAktivasiHook {

  private static final Logger log = LoggerFactory.getLogger(DroppingAktivasiService.class);
  private static final short AUTO_DEBET_ID = 1;
  private static final short KOL1 = 1;

  private final LoanContractRepository loanContractRepository;
  private final LoanContractBiayaRepository biayaRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final ContractBalanceRepository balanceRepository;
  private final ActivationStubJournalRepository stubJournalRepository;
  private final PenomoranService penomoranService;
  private final KolektibilitasPpkaService ppkaService;
  private final MasterKreditJenisBiayaService jenisBiayaService;
  private final KolektibilitasPpkaCoaRepository ppkaCoaRepository;
  private final AutoDebetSettingsRepository autoDebetRepository;
  private final KolektibilitasRepository kolekRepository;
  private final SystemDateService systemDateService;
  private final AmortisasiBiayaService amortisasiBiayaService;
  private final JurnalService jurnalService;

  public DroppingAktivasiService(
      LoanContractRepository loanContractRepository,
      LoanContractBiayaRepository biayaRepository,
      InstallmentScheduleRepository scheduleRepository,
      ContractBalanceRepository balanceRepository,
      ActivationStubJournalRepository stubJournalRepository,
      PenomoranService penomoranService,
      KolektibilitasPpkaService ppkaService,
      MasterKreditJenisBiayaService jenisBiayaService,
      KolektibilitasPpkaCoaRepository ppkaCoaRepository,
      AutoDebetSettingsRepository autoDebetRepository,
      KolektibilitasRepository kolekRepository,
      SystemDateService systemDateService,
      AmortisasiBiayaService amortisasiBiayaService,
      JurnalService jurnalService) {
    this.loanContractRepository = loanContractRepository;
    this.biayaRepository = biayaRepository;
    this.scheduleRepository = scheduleRepository;
    this.balanceRepository = balanceRepository;
    this.stubJournalRepository = stubJournalRepository;
    this.penomoranService = penomoranService;
    this.ppkaService = ppkaService;
    this.jenisBiayaService = jenisBiayaService;
    this.ppkaCoaRepository = ppkaCoaRepository;
    this.autoDebetRepository = autoDebetRepository;
    this.kolekRepository = kolekRepository;
    this.systemDateService = systemDateService;
    this.amortisasiBiayaService = amortisasiBiayaService;
    this.jurnalService = jurnalService;
  }

  @Override
  @Transactional
  public void onDroppingDisetujui(Long loanContractId, Long otorisasiRequestId) {
    LoanContract loan =
        loanContractRepository
            .findById(loanContractId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));

    if (LoanContractStatus.ACTIVE.equals(loan.getStatus())
        && loan.getNomorKontrak() != null
        && scheduleRepository.existsByLoanContractId(loan.getId())) {
      log.info(
          "Aktivasi idempoten skip loanId={} sudah ACTIVE nomor={}",
          loan.getId(),
          loan.getNomorKontrak());
      return;
    }

    if (!LoanContractStatus.MENUNGGU_OTORISASI_DROPPING.equals(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Aktivasi hanya untuk kredit MENUNGGU_OTORISASI_DROPPING (status: "
              + loan.getStatus()
              + ").");
    }

    validateAktivasiFields(loan);
    ppkaService.requireCompleteForDropping();
    jenisBiayaService.requireCompleteForLoanBiaya(loan.getId());

    // 3.3.1 — nomor + rekening + jadwal + ACTIVE
    String nomorKontrak = penomoranService.generateNomorKontrak();
    String nomorRekening = penomoranService.generateNomorRekening();
    loan.setNomorKontrak(nomorKontrak);
    loan.setNomorRekeningKredit(nomorRekening);

    LocalDate tanggalSistem = systemDateService.current();
    List<InstallmentSchedule> jadwal =
        FlatScheduleGenerator.generate(
            loan.getId(),
            loan.getPlafon(),
            loan.getTenorBulan(),
            loan.getSukuBungaFlat(),
            loan.getTanggalMulai(),
            tanggalSistem);
    scheduleRepository.saveAll(jadwal);

    // 3.3.2 — snapshot thresh/mode + KOL=1 + balances + PPKA + Pair 1 stub
    AutoDebetSettings autoDebet = requireAutoDebet();
    ContractBalance balance = new ContractBalance();
    balance.setLoanContractId(loan.getId());
    balance.setSaldoTitipan(BigDecimal.ZERO);
    // Bakidebet awal = plafon; turun saat auto debet potong pokok (4B.2)
    balance.setSaldoBerjalan(loan.getPlafon());
    balance.setThreshDendaPct(autoDebet.getThreshDendaPct());
    balance.setModeDenda(autoDebet.getModeDenda());
    balanceRepository.save(balance);

    loan.setKolSaatIni(KOL1);
    BigDecimal targetPpka = hitungPpkaAwal(loan.getPlafon());
    writePpkaAwalStub(loan, otorisasiRequestId, targetPpka);
    loan.setSaldoPpkaTercatat(targetPpka);

    writePair1StubJournals(loan, otorisasiRequestId);

    // 4B.3 — seed amortisasi state (semua biaya stub; filter mode COA = Module 6)
    List<LoanContractBiaya> biayaList =
        biayaRepository.findByLoanContractIdOrderByUrutanAscIdAsc(loan.getId());
    amortisasiBiayaService.seedOnActivation(loan, biayaList);

    loan.setStatus(LoanContractStatus.ACTIVE);
    loan.touchUpdatedAt();
    loanContractRepository.save(loan);

    log.info(
        "Aktivasi sukses loanId={} nomor={} norek={} jadwal={} ppka={} pair1={}",
        loan.getId(),
        nomorKontrak,
        nomorRekening,
        jadwal.size(),
        targetPpka,
        stubJournalRepository.countByLoanContractIdAndJenis(
            loan.getId(), ActivationStubJournal.JENIS_PAIR1_BIAYA));
  }

  private void validateAktivasiFields(LoanContract loan) {
    if (loan.getPlafon() == null || loan.getPlafon().compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Plafon wajib terisi (> 0) sebelum aktivasi.");
    }
    if (loan.getTenorBulan() == null || loan.getTenorBulan() < 1) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Tenor (bulan) wajib terisi sebelum aktivasi.");
    }
    if (loan.getSukuBungaFlat() == null || loan.getSukuBungaFlat().compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Suku bunga flat (% p.a.) wajib terisi sebelum aktivasi.");
    }
    if (loan.getTanggalMulai() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Tanggal Mulai / Jatuh Tempo pertama wajib terisi sebelum aktivasi.");
    }
    if (scheduleRepository.existsByLoanContractId(loan.getId())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Jadwal angsuran sudah ada untuk kredit ini (tidak boleh regenerate).");
    }
    if (loan.getNomorKontrak() != null || loan.getNomorRekeningKredit() != null) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Nomor kontrak / rekening sudah terisi — aktivasi tidak diulang.");
    }
  }

  private BigDecimal hitungPpkaAwal(BigDecimal plafon) {
    Kolektibilitas kol1 =
        kolekRepository
            .findById(KOL1)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Master kolektibilitas KOL 1 belum di-seed."));
    if (kol1.getPpkaPct() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "PPKA % KOL 1 belum diatur di Master Parameter Kolektibilitas.");
    }
    // target = round_half_up(plafon × %KOL1 / 100)
    return plafon
        .multiply(kol1.getPpkaPct())
        .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
  }

  private void writePpkaAwalStub(LoanContract loan, Long otorisasiRequestId, BigDecimal target) {
    if (target.compareTo(BigDecimal.ZERO) <= 0) {
      return;
    }
    KolektibilitasPpkaCoa mapping =
        ppkaCoaRepository
            .findById(KolektibilitasPpkaCoa.SINGLETON_ID)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "Mapping PPKA belum diinisialisasi."));

    ActivationStubJournal j = new ActivationStubJournal();
    j.setLoanContractId(loan.getId());
    j.setOtorisasiRequestId(otorisasiRequestId);
    j.setJenis(ActivationStubJournal.JENIS_PPKA_AWAL);
    j.setKeterangan("PPKA awal KOL=1");
    j.setNominal(target);
    // delta > 0: Dr Beban / Cr Aset
    j.setCoaDebetId(mapping.getCoaBebanPencadanganId());
    j.setCoaKreditId(mapping.getCoaAsetPencadanganId());
    j.setMetaJson("{\"kol\":1,\"target\":" + target.toPlainString() + "}");
    ActivationStubJournal saved = stubJournalRepository.save(j);

    jurnalService.postPair(
        systemDateService.current(),
        JournalEventTypes.PPKA_FORM,
        "PPKA awal KOL=1 loan#" + loan.getId(),
        mapping.getCoaBebanPencadanganId(),
        mapping.getCoaAsetPencadanganId(),
        target,
        JournalEventTypes.SRC_LOAN_ACTIVATION,
        saved.getId(),
        loan.getId(),
        null);
  }

  private void writePair1StubJournals(LoanContract loan, Long otorisasiRequestId) {
    List<LoanContractBiaya> biayaList =
        biayaRepository.findByLoanContractIdOrderByUrutanAscIdAsc(loan.getId());
    LocalDate tgl = systemDateService.current();
    for (LoanContractBiaya b : biayaList) {
      if (b.getNominal() == null || b.getNominal().compareTo(BigDecimal.ZERO) <= 0) {
        continue;
      }
      MasterKreditJenisBiaya jenis =
          b.getMasterKreditJenisBiayaId() == null
              ? null
              : jenisBiayaService.requireJenis(b.getMasterKreditJenisBiayaId());
      ActivationStubJournal j = new ActivationStubJournal();
      j.setLoanContractId(loan.getId());
      j.setOtorisasiRequestId(otorisasiRequestId);
      j.setJenis(ActivationStubJournal.JENIS_PAIR1_BIAYA);
      j.setKeterangan("Pair 1: " + b.getNama());
      j.setNominal(b.getNominal());
      j.setCoaDebetId(jenis == null ? null : jenis.getPair1CoaDebitId());
      j.setCoaKreditId(jenis == null ? null : jenis.getPair1CoaCreditId());
      String namaEsc = b.getNama() == null ? "" : b.getNama().replace("\"", "'");
      j.setMetaJson(
          "{\"nama\":\""
              + namaEsc
              + "\",\"nominal\":"
              + b.getNominal().toPlainString()
              + ",\"jenisBiayaId\":"
              + (b.getMasterKreditJenisBiayaId() == null
                  ? "null"
                  : b.getMasterKreditJenisBiayaId())
              + "}");
      ActivationStubJournal saved = stubJournalRepository.save(j);

      if (jenis != null && jenis.isPair1Complete()) {
        jurnalService.postPair(
            tgl,
            JournalEventTypes.LOAN_FEE_PAIR1,
            "Pair 1: " + b.getNama(),
            jenis.getPair1CoaDebitId(),
            jenis.getPair1CoaCreditId(),
            b.getNominal(),
            JournalEventTypes.SRC_LOAN_ACTIVATION,
            saved.getId(),
            loan.getId(),
            null);
      }
    }
  }

  private AutoDebetSettings requireAutoDebet() {
    return autoDebetRepository
        .findById(AUTO_DEBET_ID)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Pengaturan Auto Debet belum di-seed."));
  }
}
