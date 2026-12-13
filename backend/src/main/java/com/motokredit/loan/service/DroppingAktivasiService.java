package com.motokredit.loan.service;

import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.JurnalKeteranganHelper;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.cabang.service.MasterCabangService;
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
import com.motokredit.master.domain.Product;
import com.motokredit.master.kredit.domain.MasterKreditJenisBiaya;
import com.motokredit.master.kredit.service.MasterKreditJenisBiayaService;
import com.motokredit.master.parameter.domain.AutoDebetSettings;
import com.motokredit.master.parameter.domain.Kolektibilitas;
import com.motokredit.master.parameter.domain.KolektibilitasPpkaCoa;
import com.motokredit.master.parameter.repo.AutoDebetSettingsRepository;
import com.motokredit.master.parameter.repo.KolektibilitasPpkaCoaRepository;
import com.motokredit.master.parameter.repo.KolektibilitasRepository;
import com.motokredit.master.parameter.service.KolektibilitasPpkaService;
import com.motokredit.master.repo.ProductRepository;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.penomoran.service.PenomoranService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Section 3.3 — Setuju → ACTIVE + nomor + rekening + jadwal + snapshot + pencairan + PPKA + Pair
 * 1. Section 6.2.2 — Pair 1 stub mengisi COA dari Master Kredit; seed amor hanya mode amor. Phase
 * 6.3.1 — jurnal AUTO pencairan / Pair 1 / PPKA awal ke GL.
 */
@Service
public class DroppingAktivasiService implements DroppingAktivasiHook {

  private static final Logger log = LoggerFactory.getLogger(DroppingAktivasiService.class);
  private static final short AUTO_DEBET_ID = 1;
  private static final short KOL1 = 1;
  private static final String MSG_COA_POKOK =
      "COA Belum diatur — lengkapi COA Pokok (arah drop) di Master Produk.";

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
  private final JurnalPreviewHelper jurnalPreviewHelper;
  private final JurnalKeteranganHelper jurnalKeteranganHelper;
  private final ProductRepository productRepository;
  private final MasterTransaksiService masterTransaksiService;
  private final OtorisasiRequestRepository otorisasiRequestRepository;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final UserAccountRepository userAccountRepository;
  private final MasterCabangService masterCabangService;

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
      JurnalService jurnalService,
      JurnalPreviewHelper jurnalPreviewHelper,
      JurnalKeteranganHelper jurnalKeteranganHelper,
      ProductRepository productRepository,
      MasterTransaksiService masterTransaksiService,
      OtorisasiRequestRepository otorisasiRequestRepository,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      UserAccountRepository userAccountRepository,
      MasterCabangService masterCabangService) {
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
    this.jurnalPreviewHelper = jurnalPreviewHelper;
    this.jurnalKeteranganHelper = jurnalKeteranganHelper;
    this.productRepository = productRepository;
    this.masterTransaksiService = masterTransaksiService;
    this.otorisasiRequestRepository = otorisasiRequestRepository;
    this.authorizedByResolver = authorizedByResolver;
    this.userAccountRepository = userAccountRepository;
    this.masterCabangService = masterCabangService;
  }

  /**
   * Dry-run jurnal aktivasi dropping (pencairan + PPKA awal + Pair 1) tanpa menulis stub/GL.
   * Gate sama Setuju: PPKA, jenis biaya, COA pokok, titipan.
   */
  @Transactional(readOnly = true)
  public List<JurnalPreviewHelper.PreviewLine> previewJurnalAktivasi(Long loanContractId) {
    return previewJurnalAktivasi(loanContractId, null);
  }

  @Transactional(readOnly = true)
  public List<JurnalPreviewHelper.PreviewLine> previewJurnalAktivasi(
      Long loanContractId, Long pengajuUserId) {
    LoanContract loan =
        loanContractRepository
            .findById(loanContractId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));
    if (loan.getPlafon() == null || loan.getPlafon().compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Plafon wajib terisi (> 0) sebelum aktivasi.");
    }
    Product product = requireProductPokokCoa(loan);
    ppkaService.requireCompleteForDropping();
    jenisBiayaService.requireCompleteForLoanBiaya(loan.getId());
    masterTransaksiService.requireTitipanNasabahCoaId();

    String ketPencairan = keteranganPencairanDropping(loan);
    String ketPpka = keteranganPpkaDrop(loan);
    String anDebitur = jurnalKeteranganHelper.anDebitur(loan);
    String kodeCabang = previewKodeCabangKontrak(pengajuUserId);
    List<JurnalPreviewHelper.PreviewLine> lines = new ArrayList<>();
    lines.addAll(
        jurnalPreviewHelper.fromPair(
            product.getPokokCoaDebitId(),
            product.getPokokCoaCreditId(),
            loan.getPlafon(),
            ketPencairan,
            null,
            JournalEventTypes.LOAN_DISBURSED,
            ActivationStubJournal.JENIS_LOAN_DISBURSED,
            false,
            kodeCabang));

    BigDecimal targetPpka = hitungPpkaAwal(loan.getPlafon());
    if (targetPpka.compareTo(BigDecimal.ZERO) > 0) {
      KolektibilitasPpkaCoa mapping =
          ppkaCoaRepository
              .findById(KolektibilitasPpkaCoa.SINGLETON_ID)
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.INTERNAL_SERVER_ERROR, "Mapping PPKA belum diinisialisasi."));
      lines.addAll(
          jurnalPreviewHelper.fromPair(
              mapping.getCoaBebanPencadanganId(),
              mapping.getCoaAsetPencadanganId(),
              targetPpka,
              ketPpka,
              null,
              JournalEventTypes.PPKA_FORM,
              ActivationStubJournal.JENIS_PPKA_AWAL,
              false,
              kodeCabang));
    }

    List<LoanContractBiaya> biayaList =
        biayaRepository.findByLoanContractIdOrderByUrutanAscIdAsc(loan.getId());
    int idx = 0;
    for (LoanContractBiaya b : biayaList) {
      idx++;
      if (b.getNominal() == null || b.getNominal().compareTo(BigDecimal.ZERO) <= 0) {
        continue;
      }
      MasterKreditJenisBiaya jenis =
          b.getMasterKreditJenisBiayaId() == null
              ? null
              : jenisBiayaService.requireJenis(b.getMasterKreditJenisBiayaId());
      if (jenis == null || !jenis.isPair1Complete()) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "COA Belum diatur — Pair 1 biaya \""
                + (b.getNama() == null ? "#" + idx : b.getNama())
                + "\" belum lengkap.");
      }
      lines.addAll(
          jurnalPreviewHelper.fromPair(
              jenis.getPair1CoaDebitId(),
              jenis.getPair1CoaCreditId(),
              b.getNominal(),
              keteranganPair1(b.getNama(), anDebitur),
              null,
              JournalEventTypes.LOAN_FEE_PAIR1,
              ActivationStubJournal.JENIS_PAIR1_BIAYA + "#" + idx,
              false,
              kodeCabang));
    }
    return lines;
  }

  @Override
  @Transactional
  public void onDroppingDisetujui(Long loanContractId, Long otorisasiRequestId) {
    LoanContract loan =
        loanContractRepository
            .findByIdForUpdate(loanContractId)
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
    Product product = requireProductPokokCoa(loan);
    ppkaService.requireCompleteForDropping();
    jenisBiayaService.requireCompleteForLoanBiaya(loan.getId());
    // Wajib sebelum generate nomor — toast harus jelas jika kosong (jangan catch-and-continue).
    Long titipanCoaId = masterTransaksiService.requireTitipanNasabahCoaId();

    // 3.3.1 / PHASE 11.1 — nomor + rekening (+ {KODE_CABANG} home pengaju) + jadwal + ACTIVE
    // PHASE 12.2 — persist loan_contracts.kode_cabang (matriks tag §13.8 siap).
    String kodeCabangKontrak = resolveCabangKontrak(otorisasiRequestId);
    masterCabangService.assertAktifUntukJurnal(kodeCabangKontrak);
    String nomorKontrak = penomoranService.generateNomorKontrak(kodeCabangKontrak);
    String nomorRekening = penomoranService.generateNomorRekening(kodeCabangKontrak);
    loan.setNomorKontrak(nomorKontrak);
    loan.setNomorRekeningKredit(nomorRekening);
    loan.setKodeCabang(kodeCabangKontrak);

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

    // 3.3.2 — snapshot + balances: pencairan naikkan nominatif titipan = plafon
    AutoDebetSettings autoDebet = requireAutoDebet();
    ContractBalance balance = new ContractBalance();
    balance.setLoanContractId(loan.getId());
    balance.setSaldoTitipan(loan.getPlafon());
    // Bakidebet awal = plafon; turun saat auto debet potong pokok (4B.2)
    balance.setSaldoBerjalan(loan.getPlafon());
    balance.setThreshDendaPct(autoDebet.getThreshDendaPct());
    balance.setModeDenda(autoDebet.getModeDenda());
    balanceRepository.save(balance);

    loan.setKolSaatIni(KOL1);
    applyKolCifOnActivation(loan);

    Long createdByUserId = resolveDroppingCreatedByUserId(otorisasiRequestId);
    Long authorizedByUserId =
        authorizedByResolver.resolveAuthorizedByUserId(otorisasiRequestId);

    writeLoanDisbursedStub(
        loan,
        product,
        otorisasiRequestId,
        createdByUserId,
        authorizedByUserId,
        kodeCabangKontrak);

    BigDecimal targetPpka = hitungPpkaAwal(loan.getPlafon());
    writePpkaAwalStub(
        loan,
        otorisasiRequestId,
        targetPpka,
        createdByUserId,
        authorizedByUserId,
        kodeCabangKontrak);
    loan.setSaldoPpkaTercatat(targetPpka);

    writePair1StubJournals(
        loan,
        otorisasiRequestId,
        balance,
        titipanCoaId,
        createdByUserId,
        authorizedByUserId,
        kodeCabangKontrak);

    // 4B.3 — seed amortisasi state (semua biaya stub; filter mode COA = Module 6)
    List<LoanContractBiaya> biayaList =
        biayaRepository.findByLoanContractIdOrderByUrutanAscIdAsc(loan.getId());
    amortisasiBiayaService.seedOnActivation(loan, biayaList);

    loan.setStatus(LoanContractStatus.ACTIVE);
    loan.touchUpdatedAt();
    loanContractRepository.save(loan);

    log.info(
        "Aktivasi sukses loanId={} nomor={} norek={} jadwal={} plafon={} titipan={} ppka={} pair1={}",
        loan.getId(),
        nomorKontrak,
        nomorRekening,
        jadwal.size(),
        loan.getPlafon(),
        balance.getSaldoTitipan(),
        targetPpka,
        stubJournalRepository.countByLoanContractIdAndJenis(
            loan.getId(), ActivationStubJournal.JENIS_PAIR1_BIAYA));
  }

  private Product requireProductPokokCoa(LoanContract loan) {
    if (loan.getProductId() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Produk kredit wajib terisi sebelum aktivasi dropping.");
    }
    Product product =
        productRepository
            .findById(loan.getProductId())
            .orElseThrow(
                () -> new ApiException(HttpStatus.BAD_REQUEST, "Produk kredit tidak ditemukan."));
    if (!product.isPokokCoaLengkap()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_COA_POKOK);
    }
    return product;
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

  /**
   * KOL CIF saat aktivasi: max(KOL rekening kontrak baru, MAX kol_saat_ini sibling ACTIVE).
   * Set {@code kol_cif} pada kontrak baru + sync semua sibling ACTIVE ke max yang sama.
   */
  private void applyKolCifOnActivation(LoanContract loan) {
    short maxKol = KOL1;
    List<LoanContract> siblings =
        loanContractRepository.findByDebtorIdOrderByIdAsc(loan.getDebtorId());
    List<LoanContract> activeSiblings = new ArrayList<>();
    for (LoanContract sibling : siblings) {
      if (Objects.equals(sibling.getId(), loan.getId())) {
        continue;
      }
      if (!LoanContractStatus.ACTIVE.equals(sibling.getStatus())) {
        continue;
      }
      activeSiblings.add(sibling);
      short siblingKol =
          sibling.getKolSaatIni() != null ? sibling.getKolSaatIni() : KOL1;
      if (siblingKol > maxKol) {
        maxKol = siblingKol;
      }
    }
    loan.setKolCif(maxKol);
    for (LoanContract sibling : activeSiblings) {
      if (sibling.getKolCif() == null || sibling.getKolCif().shortValue() != maxKol) {
        sibling.setKolCif(maxKol);
        sibling.touchUpdatedAt();
      }
    }
    if (!activeSiblings.isEmpty()) {
      loanContractRepository.saveAll(activeSiblings);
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

  /** Dr kredit yang diberikan / Cr titipan = plafon; nominatif sudah di-set di balance. */
  private void writeLoanDisbursedStub(
      LoanContract loan,
      Product product,
      Long otorisasiRequestId,
      Long createdByUserId,
      Long authorizedByUserId,
      String kodeCabangKontrak) {
    BigDecimal plafon = loan.getPlafon();
    Long coaDebetId = product.getPokokCoaDebitId();
    Long coaKreditId = product.getPokokCoaCreditId();
    String ketPencairan = keteranganPencairanDropping(loan);

    ActivationStubJournal j = new ActivationStubJournal();
    j.setLoanContractId(loan.getId());
    j.setOtorisasiRequestId(otorisasiRequestId);
    j.setJenis(ActivationStubJournal.JENIS_LOAN_DISBURSED);
    j.setKeterangan(ketPencairan);
    j.setNominal(plafon);
    j.setCoaDebetId(coaDebetId);
    j.setCoaKreditId(coaKreditId);
    j.setMetaJson(
        "{\"plafon\":"
            + plafon.toPlainString()
            + ",\"norek\":\""
            + (loan.getNomorRekeningKredit() == null ? "" : loan.getNomorRekeningKredit())
            + "\"}");
    ActivationStubJournal saved = stubJournalRepository.save(j);

    jurnalService.postPair(
        systemDateService.current(),
        JournalEventTypes.LOAN_DISBURSED,
        ketPencairan,
        null,
        coaDebetId,
        coaKreditId,
        plafon,
        JournalEventTypes.SRC_LOAN_ACTIVATION,
        saved.getId(),
        loan.getId(),
        null,
        createdByUserId,
        authorizedByUserId,
        false,
        kodeCabangKontrak);
  }

  /** Contoh: Pencairan dropping plafon kredit a/n BUDI SANTOSO (00001) */
  private String keteranganPencairanDropping(LoanContract loan) {
    return "Pencairan dropping plafon " + jurnalKeteranganHelper.kreditAnDebitur(loan);
  }

  /** Contoh: PPKA drop kredit a/n BUDI SANTOSO (00001) */
  private String keteranganPpkaDrop(LoanContract loan) {
    return "PPKA drop " + jurnalKeteranganHelper.kreditAnDebitur(loan);
  }

  /** Contoh: Pair 1 : Biaya Admin a/n BUDI SANTOSO (00001) */
  private static String keteranganPair1(String namaBiaya, String anDebitur) {
    String nama = namaBiaya == null || namaBiaya.isBlank() ? "-" : namaBiaya.trim();
    return "Pair 1 : " + nama + " " + anDebitur;
  }

  private void writePpkaAwalStub(
      LoanContract loan,
      Long otorisasiRequestId,
      BigDecimal target,
      Long createdByUserId,
      Long authorizedByUserId,
      String kodeCabangKontrak) {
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

    String ketPpka = keteranganPpkaDrop(loan);
    ActivationStubJournal j = new ActivationStubJournal();
    j.setLoanContractId(loan.getId());
    j.setOtorisasiRequestId(otorisasiRequestId);
    j.setJenis(ActivationStubJournal.JENIS_PPKA_AWAL);
    j.setKeterangan(ketPpka);
    j.setNominal(target);
    // delta > 0: Dr Beban / Cr Aset
    j.setCoaDebetId(mapping.getCoaBebanPencadanganId());
    j.setCoaKreditId(mapping.getCoaAsetPencadanganId());
    j.setMetaJson("{\"kol\":1,\"target\":" + target.toPlainString() + "}");
    ActivationStubJournal saved = stubJournalRepository.save(j);

    jurnalService.postPair(
        systemDateService.current(),
        JournalEventTypes.PPKA_FORM,
        ketPpka,
        null,
        mapping.getCoaBebanPencadanganId(),
        mapping.getCoaAsetPencadanganId(),
        target,
        JournalEventTypes.SRC_LOAN_ACTIVATION,
        saved.getId(),
        loan.getId(),
        null,
        createdByUserId,
        authorizedByUserId,
        false,
        kodeCabangKontrak);
  }

  private void writePair1StubJournals(
      LoanContract loan,
      Long otorisasiRequestId,
      ContractBalance balance,
      Long titipanCoaId,
      Long createdByUserId,
      Long authorizedByUserId,
      String kodeCabangKontrak) {
    List<LoanContractBiaya> biayaList =
        biayaRepository.findByLoanContractIdOrderByUrutanAscIdAsc(loan.getId());
    LocalDate tgl = systemDateService.current();
    String anDebitur = jurnalKeteranganHelper.anDebitur(loan);
    for (LoanContractBiaya b : biayaList) {
      if (b.getNominal() == null || b.getNominal().compareTo(BigDecimal.ZERO) <= 0) {
        continue;
      }
      MasterKreditJenisBiaya jenis =
          b.getMasterKreditJenisBiayaId() == null
              ? null
              : jenisBiayaService.requireJenis(b.getMasterKreditJenisBiayaId());
      String ketPair1 = keteranganPair1(b.getNama(), anDebitur);
      ActivationStubJournal j = new ActivationStubJournal();
      j.setLoanContractId(loan.getId());
      j.setOtorisasiRequestId(otorisasiRequestId);
      j.setJenis(ActivationStubJournal.JENIS_PAIR1_BIAYA);
      j.setKeterangan(ketPair1);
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
            ketPair1,
            null,
            jenis.getPair1CoaDebitId(),
            jenis.getPair1CoaCreditId(),
            b.getNominal(),
            JournalEventTypes.SRC_LOAN_ACTIVATION,
            saved.getId(),
            loan.getId(),
            null,
            createdByUserId,
            authorizedByUserId,
            false,
            kodeCabangKontrak);
        // Pair 1 Debet ke leaf titipan = potong nominatif rekening kredit
        if (titipanCoaId != null
            && Objects.equals(jenis.getPair1CoaDebitId(), titipanCoaId)) {
          balance.setSaldoTitipan(balance.getSaldoTitipan().subtract(b.getNominal()));
          balance.touchUpdatedAt();
          balanceRepository.save(balance);
        }
      }
    }
  }

  /** Pengaju dropping dari request otorisasi; null → jurnal tampil SISTEM. */
  private Long resolveDroppingCreatedByUserId(Long otorisasiRequestId) {
    if (otorisasiRequestId == null) {
      return null;
    }
    return otorisasiRequestRepository
        .findById(otorisasiRequestId)
        .map(OtorisasiRequest::getUserPengajuId)
        .orElse(null);
  }

  /**
   * Tag preview = cabang yang akan dipakai posting bila home pengaju valid. Null bila belum
   * bisa ditentukan, supaya preview jurnal tetap tampil.
   */
  private String previewKodeCabangKontrak(Long pengajuUserId) {
    if (pengajuUserId == null) {
      return null;
    }
    UserAccount pengaju = userAccountRepository.findById(pengajuUserId).orElse(null);
    if (pengaju == null || pengaju.getHomeBranch() == null || pengaju.getHomeBranch().isBlank()) {
      return null;
    }
    try {
      return masterCabangService.requireAktifBerNama(pengaju.getHomeBranch()).getKodeCabang();
    } catch (ApiException ex) {
      return null;
    }
  }

  /** Cabang kontrak = home pengaju Dropping (Cabang §5 / §13.8). Tag semua jurnal aktivasi. */
  private String resolveCabangKontrak(Long otorisasiRequestId) {
    Long pengajuId = resolveDroppingCreatedByUserId(otorisasiRequestId);
    if (pengajuId == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Pengaju dropping tidak ditemukan. Tidak dapat menentukan cabang kontrak untuk penomoran.");
    }
    UserAccount pengaju =
        userAccountRepository
            .findById(pengajuId)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Pengaju dropping tidak ditemukan. Tidak dapat menentukan cabang kontrak untuk penomoran."));
    return masterCabangService.requireAktifBerNama(pengaju.getHomeBranch()).getKodeCabang();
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
