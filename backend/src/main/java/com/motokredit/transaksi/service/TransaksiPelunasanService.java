package com.motokredit.transaksi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalKeteranganHelper;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.domain.AutoDebetAllocation;
import com.motokredit.eod.repo.AutoDebetAllocationRepository;
import com.motokredit.eod.service.AmortisasiBiayaService;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.eod.service.TunggakDendaKolService;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.InstallmentSchedule;
import com.motokredit.loan.domain.InstallmentStatus;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.InstallmentScheduleRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.parameter.domain.Kolektibilitas;
import com.motokredit.master.parameter.domain.KolektibilitasPpkaCoa;
import com.motokredit.master.parameter.repo.KolektibilitasPpkaCoaRepository;
import com.motokredit.master.parameter.repo.KolektibilitasRepository;
import com.motokredit.master.domain.Product;
import com.motokredit.master.domain.ProductCoaPair;
import com.motokredit.master.domain.ProductPelunasanCoaBundle;
import com.motokredit.master.parameter.domain.PelunasanDipercepatSettings;
import com.motokredit.master.parameter.repo.PelunasanDipercepatSettingsRepository;
import com.motokredit.master.repo.ProductRepository;
import com.motokredit.master.service.ProdukService;
import com.motokredit.otorisasi.domain.OtorisasiJalur;
import com.motokredit.otorisasi.domain.OtorisasiKeputusan;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.domain.OtorisasiSnapshot;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;
import com.motokredit.printvalidasi.PrintValidasiService;
import com.motokredit.transaksi.domain.TransaksiEarlyPayoff;
import com.motokredit.transaksi.repo.TransaksiEarlyPayoffRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiPelunasanRequest;
import com.motokredit.transaksi.web.dto.TransaksiEarlyPayoffResponse;
import com.motokredit.transaksi.web.dto.TransaksiPelunasanLineResponse;
import com.motokredit.transaksi.web.dto.TransaksiPelunasanMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiPelunasanPreviewResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import com.motokredit.auth.password.PasswordAuthGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Section 4A.4 — Pelunasan dipercepat: hitung mode Master + penalty; selalu otor; Setuju →
 * potong titipan + {@code saldo_berjalan=0} + PAID_OFF + muntahkan PPKA (saldo=0).
 * Section 4B.3 — akui sisa amortisasi biaya sekaligus.
 * Phase 6.3.1 — jurnal AUTO 4 komponen + PPKA muntah + Pair 2 penutup.
 * PHASE 13.9 — semua jurnal tag {@code loan_contracts.kode_cabang}; channel TITIPAN; tanpa RAK.
 *
 * <p>Nominatif jadwal berjalan: saat Setuju, tulis satu {@link AutoDebetAllocation} per angsuran
 * belum PAID ({@code sumber=PELUNASAN_DIPERCEPAT}, {@code eod_run_id=null}) sebelum sisa di-nolkan.
 * {@code urutan_pemotongan} / audit {@code kol_saat_itu} = master kolek KOL CIF (sama auto debet).
 */
@Service
public class TransaksiPelunasanService {

  private static final short PELUNASAN_SINGLETON = 1;
  private static final short KOL_DEFAULT = 1;
  private static final Set<String> BLOCKING_STATUS =
      Set.of(TransaksiEarlyPayoff.STATUS_MENUNGGU_OTOR, TransaksiEarlyPayoff.STATUS_POSTED);

  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final InstallmentScheduleRepository scheduleRepository;
  private final DebiturRepository debiturRepository;
  private final PelunasanDipercepatSettingsRepository pelunasanSettingsRepository;
  private final TransaksiEarlyPayoffRepository earlyPayoffRepository;
  private final ProdukService produkService;
  private final ProductRepository productRepository;
  private final OtorisasiKandidatService kandidatService;
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final UserAccountRepository userAccountRepository;
  private final PasswordAuthGuard passwordAuthGuard;
  private final ObjectMapper objectMapper;
  private final SystemDateService systemDateService;
  private final AmortisasiBiayaService amortisasiBiayaService;
  private final JurnalService jurnalService;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final JurnalPreviewHelper jurnalPreviewHelper;
  private final JurnalKeteranganHelper jurnalKeteranganHelper;
  private final KolektibilitasPpkaCoaRepository ppkaCoaRepository;
  private final KolektibilitasRepository kolektibilitasRepository;
  private final AutoDebetAllocationRepository autoDebetAllocationRepository;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final TunggakDendaKolService tunggakDendaKolService;
  private final TransaksiPelunasanReversalKomplemenService pelunasanReversalKomplemenService;
  private final PrintValidasiService printValidasiService;

  public TransaksiPelunasanService(
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      InstallmentScheduleRepository scheduleRepository,
      DebiturRepository debiturRepository,
      PelunasanDipercepatSettingsRepository pelunasanSettingsRepository,
      TransaksiEarlyPayoffRepository earlyPayoffRepository,
      ProdukService produkService,
      ProductRepository productRepository,
      OtorisasiKandidatService kandidatService,
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      UserAccountRepository userAccountRepository,
      PasswordAuthGuard passwordAuthGuard,
      ObjectMapper objectMapper,
      SystemDateService systemDateService,
      AmortisasiBiayaService amortisasiBiayaService,
      JurnalService jurnalService,
      CabangTrxJurnalService cabangTrxJurnalService,
      JurnalPreviewHelper jurnalPreviewHelper,
      JurnalKeteranganHelper jurnalKeteranganHelper,
      KolektibilitasPpkaCoaRepository ppkaCoaRepository,
      KolektibilitasRepository kolektibilitasRepository,
      AutoDebetAllocationRepository autoDebetAllocationRepository,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      TunggakDendaKolService tunggakDendaKolService,
      TransaksiPelunasanReversalKomplemenService pelunasanReversalKomplemenService,
      PrintValidasiService printValidasiService) {
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.scheduleRepository = scheduleRepository;
    this.debiturRepository = debiturRepository;
    this.pelunasanSettingsRepository = pelunasanSettingsRepository;
    this.earlyPayoffRepository = earlyPayoffRepository;
    this.produkService = produkService;
    this.productRepository = productRepository;
    this.kandidatService = kandidatService;
    this.requestRepository = requestRepository;
    this.snapshotRepository = snapshotRepository;
    this.userAccountRepository = userAccountRepository;
    this.passwordAuthGuard = passwordAuthGuard;
    this.objectMapper = objectMapper;
    this.systemDateService = systemDateService;
    this.amortisasiBiayaService = amortisasiBiayaService;
    this.jurnalService = jurnalService;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.jurnalPreviewHelper = jurnalPreviewHelper;
    this.jurnalKeteranganHelper = jurnalKeteranganHelper;
    this.ppkaCoaRepository = ppkaCoaRepository;
    this.kolektibilitasRepository = kolektibilitasRepository;
    this.autoDebetAllocationRepository = autoDebetAllocationRepository;
    this.authorizedByResolver = authorizedByResolver;
    this.tunggakDendaKolService = tunggakDendaKolService;
    this.pelunasanReversalKomplemenService = pelunasanReversalKomplemenService;
    this.printValidasiService = printValidasiService;
  }

  @Transactional(readOnly = true)
  public TransaksiPelunasanPreviewResponse preview(String norek, BigDecimal penaltyPctOverride) {
    LoanContract loan = requireActiveByNorek(norek);
    ContractBalance balance = requireBalance(loan.getId());
    ModePenalty settings = resolveModePenalty(loan);
    BigDecimal penaltyPct =
        penaltyPctOverride != null
            ? normalizePenaltyPct(penaltyPctOverride)
            : settings.penaltyPct();
    EarlyPayoffCalculator.Result calc =
        compute(loan.getId(), settings.modeBunga(), settings.modePenalty(), penaltyPct);
    return toPreview(loan, balance, settings, calc);
  }

  /**
   * Selalu otor OTOR_PELUNASAN_DIPERCEPAT (tanpa limit). Tolak sebelum otor jika saldo &lt; total.
   * REMOTE → bukti MENUNGGU; MEJA → Setuju langsung + efek PAID_OFF.
   * Gate COA = mapping produk (live), bukan Master Transaksi per user.
   */
  @Transactional
  public TransaksiPelunasanMutationResponse create(
      UserAccount pengaju, CreateTransaksiPelunasanRequest request) {
    if (request == null || request.nomorRekeningKredit() == null || request.nomorRekeningKredit().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor rekening kredit wajib diisi.");
    }
    if (request.assigneeUserId() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Pelunasan dipercepat selalu wajib otor. Pilih tukang otor.");
    }

    LoanContract loan = requireActiveByNorek(request.nomorRekeningKredit());
    if (earlyPayoffRepository.existsByLoanContractIdAndStatusIn(loan.getId(), BLOCKING_STATUS)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Kredit ini sudah memiliki pelunasan menunggu otorisasi atau sudah lunas.");
    }

    ProductPelunasanCoaBundle coaBundle =
        produkService.requireCompleteForPelunasan(loan.getProductId());

    ContractBalance balance = requireBalance(loan.getId());
    ModePenalty settings = resolveModePenalty(loan);
    BigDecimal penaltyPct = normalizePenaltyPct(request.penaltyPct());
    BigDecimal bungaComponent = normalizeBungaComponent(request.bungaComponent());
    BigDecimal dendaComponent = normalizeDendaComponent(request.dendaComponent());
    EarlyPayoffCalculator.Result modeCalc =
        compute(loan.getId(), settings.modeBunga(), settings.modePenalty(), penaltyPct);
    EarlyPayoffCalculator.Result calc =
        applyComponentOverrides(modeCalc, bungaComponent, dendaComponent);

    if (calc.total().compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tidak ada sisa angsuran untuk dilunasi.");
    }
    if (balance.getSaldoTitipan().compareTo(calc.total()) < 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Saldo titipan tidak mencukupi untuk pelunasan. Saldo: "
              + balance.getSaldoTitipan().toPlainString()
              + ", Total: "
              + calc.total().toPlainString()
              + ".");
    }

    UserAccount assignee = requireKandidatAssignee(request.assigneeUserId());
    String jalur = normalizeJalur(request.jalur());

    if (OtorisasiJalur.REMOTE.equals(jalur)) {
      TransaksiEarlyPayoff pending = newPending(loan, pengaju.getId(), calc, balance.getSaldoTitipan());
      OtorisasiRequest saved =
          createRequest(
              OtorisasiRequestStatus.MENUNGGU,
              OtorisasiJalur.REMOTE,
              loan,
              pengaju,
              assignee,
              calc,
              pending.getId(),
              null);
      pending.setOtorisasiRequestId(saved.getId());
      pending.touchUpdatedAt();
      earlyPayoffRepository.save(pending);
      return TransaksiPelunasanMutationResponse.menunggu(
          "Permintaan otorisasi pelunasan berhasil dikirim. Saldo belum berubah.",
          toResponse(pending, balance.getSaldoTitipan()),
          toRequestResponse(saved));
    }

    // MEJA — password + Setuju langsung
    verifyAssigneePassword(assignee, request.password());
    Instant now = Instant.now();
    TransaksiEarlyPayoff pending = newPending(loan, pengaju.getId(), calc, balance.getSaldoTitipan());
    OtorisasiRequest saved =
        createRequest(
            OtorisasiRequestStatus.DISETUJUI,
            OtorisasiJalur.MEJA,
            loan,
            pengaju,
            assignee,
            calc,
            pending.getId(),
            now);
    writeSnapshot(saved, OtorisasiKeputusan.SETUJU, pengaju.getId(), assignee.getId(), null);
    pending.setOtorisasiRequestId(saved.getId());
    pending.touchUpdatedAt();
    earlyPayoffRepository.save(pending);

    TransaksiEarlyPayoffResponse body = applyPosted(pending, coaBundle, saved.getId());
    return TransaksiPelunasanMutationResponse.posted(
        "Otorisasi langsung berhasil (Setuju). Kredit lunas (PAID_OFF).",
        body,
        resolvePrintValidasi(body));
  }

  /** Inbox Setuju — potong titipan + PAID + PAID_OFF + PPKA=0. */
  @Transactional
  public TransaksiEarlyPayoffResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan OTOR_PELUNASAN_DIPERCEPAT.");
    }
    TransaksiEarlyPayoff pending =
        earlyPayoffRepository
            .findByOtorisasiRequestId(req.getId())
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.CONFLICT,
                        "Bukti pelunasan tidak ditemukan untuk request otorisasi ini."));
    if (!TransaksiEarlyPayoff.STATUS_MENUNGGU_OTOR.equals(pending.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Pelunasan sudah diproses (status: " + pending.getStatus() + ").");
    }

    LoanContract loan =
        loanContractRepository
            .findById(pending.getLoanContractId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));
    if (LoanContractStatus.PAID_OFF.equals(loan.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Kredit sudah lunas");
    }
    if (!LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Kredit tidak aktif.");
    }

    ContractBalance balance = requireBalance(loan.getId());
    if (balance.getSaldoTitipan().compareTo(pending.getTotal()) < 0) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Saldo titipan tidak mencukupi untuk pelunasan. Saldo: "
              + balance.getSaldoTitipan().toPlainString()
              + ", Total: "
              + pending.getTotal().toPlainString()
              + ".");
    }

    ProductPelunasanCoaBundle coaBundle =
        produkService.requireCompleteForPelunasan(loan.getProductId());
    return applyPosted(pending, coaBundle, req.getId());
  }

  /**
   * Dry-run jurnal pelunasan: 4 komponen + PPKA muntah (jika ada) + Pair 2 sisa amortisasi —
   * tanpa potong saldo / PAID_OFF / GL.
   */
  @Transactional(readOnly = true)
  public List<JurnalPreviewHelper.PreviewLine> previewJurnalFromOtor(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan OTOR_PELUNASAN_DIPERCEPAT.");
    }
    TransaksiEarlyPayoff pending =
        earlyPayoffRepository
            .findByOtorisasiRequestId(req.getId())
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.CONFLICT,
                        "Bukti pelunasan tidak ditemukan untuk request otorisasi ini."));
    if (!TransaksiEarlyPayoff.STATUS_MENUNGGU_OTOR.equals(pending.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Pelunasan sudah diproses (status: " + pending.getStatus() + ").");
    }
    LoanContract loan =
        loanContractRepository
            .findById(pending.getLoanContractId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));
    if (!LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          LoanContractStatus.PAID_OFF.equals(loan.getStatus())
              ? "Kredit sudah lunas"
              : "Kredit tidak aktif.");
    }
    ProductPelunasanCoaBundle coaBundle =
        produkService.requireCompleteForPelunasan(loan.getProductId());
    ProductCoaPair pokok = coaBundle.pokokBayar();
    ProductCoaPair bunga = coaBundle.bungaBayar();
    ProductCoaPair penalty = coaBundle.penaltyPelunasan();
    ProductCoaPair denda = coaBundle.dendaBayar();
    String kodeCabangKontrak = cabangTrxJurnalService.resolveKodeCabangNorek(loan);

    List<JurnalPreviewHelper.PreviewLine> lines = new ArrayList<>();
    lines.addAll(
        previewKomponenPelunasan(
            JournalEventTypes.EARLY_PAYOFF_POKOK,
            "pokok",
            "PELUNASAN_POKOK",
            pokok,
            pending.getPokokComponent(),
            loan,
            kodeCabangKontrak));
    lines.addAll(
        previewKomponenPelunasan(
            JournalEventTypes.EARLY_PAYOFF_BUNGA,
            "bunga",
            "PELUNASAN_BUNGA",
            bunga,
            pending.getBungaComponent(),
            loan,
            kodeCabangKontrak));
    lines.addAll(
        previewKomponenPelunasan(
            JournalEventTypes.EARLY_PAYOFF_PENALTY,
            "penalty",
            "PELUNASAN_PENALTY",
            penalty,
            pending.getPenaltyAmount(),
            loan,
            kodeCabangKontrak));
    lines.addAll(
        previewKomponenPelunasan(
            JournalEventTypes.EARLY_PAYOFF_DENDA,
            "denda",
            "PELUNASAN_DENDA",
            denda,
            pending.getDendaComponent(),
            loan,
            kodeCabangKontrak));

    BigDecimal ppkaSebelum =
        loan.getSaldoPpkaTercatat() == null ? BigDecimal.ZERO : loan.getSaldoPpkaTercatat();
    if (ppkaSebelum.compareTo(BigDecimal.ZERO) > 0) {
      KolektibilitasPpkaCoa mapping =
          ppkaCoaRepository
              .findById(KolektibilitasPpkaCoa.SINGLETON_ID)
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.INTERNAL_SERVER_ERROR, "Mapping PPKA belum diinisialisasi."));
      lines.addAll(
          jurnalPreviewHelper.fromPair(
              mapping.getCoaAsetPencadanganId(),
              mapping.getCoaPendapatanPemulihanId(),
              ppkaSebelum,
              "PPKA muntah pelunasan " + jurnalKeteranganHelper.kreditAnDebitur(loan),
              null,
              JournalEventTypes.PPKA_ADJUST,
              "PPKA_MUNTAH",
              false,
              kodeCabangKontrak));
    }
    lines.addAll(amortisasiBiayaService.previewRemainingOnPayoff(loan.getId()));
    if (lines.isEmpty()) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Tidak ada baris jurnal yang dapat di-preview untuk pelunasan ini.");
    }
    return lines;
  }

  private List<JurnalPreviewHelper.PreviewLine> previewKomponenPelunasan(
      String eventType,
      String komponen,
      String groupKey,
      ProductCoaPair pair,
      BigDecimal nominal,
      LoanContract loan,
      String kodeCabang) {
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      return List.of();
    }
    return jurnalPreviewHelper.fromPair(
        pair.coaDebitId(),
        pair.coaCreditId(),
        nominal,
        pelunasanKomponenKeterangan(komponen, loan),
        null,
        eventType,
        groupKey,
        false,
        kodeCabang);
  }

  private String pelunasanKomponenKeterangan(String komponen, LoanContract loan) {
    return "Pelunasan dipercepat " + komponen + " " + jurnalKeteranganHelper.kreditAnDebitur(loan);
  }

  private String pelunasanAllocationKeterangan(LoanContract loan) {
    return "Pelunasan dipercepat " + jurnalKeteranganHelper.kreditAnDebitur(loan);
  }

  @Transactional
  public void applyOtorTolak(OtorisasiRequest req) {
    updatePendingStatus(req, TransaksiEarlyPayoff.STATUS_DITOLAK);
  }

  @Transactional
  public void applyOtorRevisi(OtorisasiRequest req) {
    updatePendingStatus(req, TransaksiEarlyPayoff.STATUS_REVISI);
  }

  @Transactional
  public void applyOtorCabut(OtorisasiRequest req) {
    updatePendingStatus(req, TransaksiEarlyPayoff.STATUS_DIBATALKAN);
  }

  private void updatePendingStatus(OtorisasiRequest req, String newStatus) {
    if (req == null || !HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT.equals(req.getJenis())) {
      return;
    }
    earlyPayoffRepository
        .findByOtorisasiRequestId(req.getId())
        .ifPresent(
            ep -> {
              if (TransaksiEarlyPayoff.STATUS_MENUNGGU_OTOR.equals(ep.getStatus())) {
                ep.setStatus(newStatus);
                ep.touchUpdatedAt();
                earlyPayoffRepository.save(ep);
              }
            });
  }

  private TransaksiEarlyPayoffResponse applyPosted(
      TransaksiEarlyPayoff pending,
      ProductPelunasanCoaBundle coaBundle,
      Long otorisasiRequestId) {
    LoanContract loan =
        loanContractRepository
            .findById(pending.getLoanContractId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kredit tidak ditemukan."));
    ContractBalance balance = requireBalance(loan.getId());
    pelunasanReversalKomplemenService.captureBeforePosted(pending, loan, balance);

    List<InstallmentSchedule> rows =
        scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loan.getId());
    // Nominatif nested history: persist per-installment remainder BEFORE zeroing.
    // Titipan running starts from balance before the lump-sum debit below.
    ModePenalty settings = resolveModePenalty(loan);
    writePelunasanAllocations(
        loan, rows, balance.getSaldoTitipan(), pending, settings.modePenalty());

    balance.setSaldoTitipan(balance.getSaldoTitipan().subtract(pending.getTotal()));
    // Patch 4A: bakidebet habis saat lunas (seed/auto debet pakai saldo_berjalan).
    balance.setSaldoBerjalan(BigDecimal.ZERO);
    balance.touchUpdatedAt();
    balanceRepository.save(balance);

    for (InstallmentSchedule row : rows) {
      if (!InstallmentStatus.PAID.equals(row.getStatus())) {
        row.setStatus(InstallmentStatus.PAID);
        row.setSisaPokok(BigDecimal.ZERO);
        row.setSisaBunga(BigDecimal.ZERO);
        row.setDenda(BigDecimal.ZERO);
      }
    }
    scheduleRepository.saveAll(rows);

    loan.setStatus(LoanContractStatus.PAID_OFF);
    Long createdByUserId = pending.getUserPengajuId();
    Long authorizedByUserId =
        authorizedByResolver.resolveAuthorizedByUserId(otorisasiRequestId);
    // Muntahkan PPKA: target=0 → jurnal pemulihan jika saldo > 0, lalu saldo=0
    String kodeCabangKontrak = cabangTrxJurnalService.resolveKodeCabangNorek(loan);
    cabangTrxJurnalService.assertCabangSiapUntukTag(kodeCabangKontrak);

    BigDecimal ppkaSebelum =
        loan.getSaldoPpkaTercatat() == null ? BigDecimal.ZERO : loan.getSaldoPpkaTercatat();
    if (ppkaSebelum.compareTo(BigDecimal.ZERO) > 0) {
      KolektibilitasPpkaCoa mapping =
          ppkaCoaRepository
              .findById(KolektibilitasPpkaCoa.SINGLETON_ID)
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.INTERNAL_SERVER_ERROR, "Mapping PPKA belum diinisialisasi."));
      jurnalService.postPair(
          pending.getTanggalSistem(),
          JournalEventTypes.PPKA_ADJUST,
          "PPKA muntah pelunasan " + jurnalKeteranganHelper.kreditAnDebitur(loan),
          null,
          mapping.getCoaAsetPencadanganId(),
          mapping.getCoaPendapatanPemulihanId(),
          ppkaSebelum,
          JournalEventTypes.SRC_EARLY_PAYOFF,
          pending.getId(),
          loan.getId(),
          null,
          createdByUserId,
          authorizedByUserId,
          false,
          kodeCabangKontrak);
    }
    loan.setSaldoPpkaTercatat(BigDecimal.ZERO);
    // 4B.3 + 6.3.1: akui sisa amortisasi sekaligus + jurnal Pair 2
    amortisasiBiayaService.acknowledgeRemainingOnPayoff(
        loan.getId(), pending.getTanggalSistem(), createdByUserId, pending.getId());
    loan.touchUpdatedAt();
    loanContractRepository.save(loan);
    // KOL CIF: null-kan rekening lunas + sync sibling ACTIVE
    tunggakDendaKolService.refreshKolCifAfterLeftActive(loan);

    // Pokok: reverse arah drop; bunga/denda/penalty: arah bayar/pelunasan apa adanya
    ProductCoaPair pokok = coaBundle.pokokBayar();
    ProductCoaPair bunga = coaBundle.bungaBayar();
    ProductCoaPair penalty = coaBundle.penaltyPelunasan();
    ProductCoaPair denda = coaBundle.dendaBayar();

    pending.setStatus(TransaksiEarlyPayoff.STATUS_POSTED);
    pending.setCoaDebitPokokId(pokok.coaDebitId());
    pending.setCoaCreditPokokId(pokok.coaCreditId());
    pending.setCoaDebitBungaId(bunga.coaDebitId());
    pending.setCoaCreditBungaId(bunga.coaCreditId());
    pending.setCoaDebitPenaltyId(penalty.coaDebitId());
    pending.setCoaCreditPenaltyId(penalty.coaCreditId());
    pending.setCoaDebitDendaId(denda.coaDebitId());
    pending.setCoaCreditDendaId(denda.coaCreditId());
    if (otorisasiRequestId != null) {
      pending.setOtorisasiRequestId(otorisasiRequestId);
    }
    pending.touchUpdatedAt();
    TransaksiEarlyPayoff saved = earlyPayoffRepository.save(pending);

    LocalDate tgl = pending.getTanggalSistem();
    postKomponenPelunasan(
        tgl,
        JournalEventTypes.EARLY_PAYOFF_POKOK,
        "pokok",
        pokok,
        pending.getPokokComponent(),
        saved.getId(),
        loan,
        createdByUserId,
        authorizedByUserId,
        kodeCabangKontrak);
    postKomponenPelunasan(
        tgl,
        JournalEventTypes.EARLY_PAYOFF_BUNGA,
        "bunga",
        bunga,
        pending.getBungaComponent(),
        saved.getId(),
        loan,
        createdByUserId,
        authorizedByUserId,
        kodeCabangKontrak);
    postKomponenPelunasan(
        tgl,
        JournalEventTypes.EARLY_PAYOFF_PENALTY,
        "penalty",
        penalty,
        pending.getPenaltyAmount(),
        saved.getId(),
        loan,
        createdByUserId,
        authorizedByUserId,
        kodeCabangKontrak);
    postKomponenPelunasan(
        tgl,
        JournalEventTypes.EARLY_PAYOFF_DENDA,
        "denda",
        denda,
        pending.getDendaComponent(),
        saved.getId(),
        loan,
        createdByUserId,
        authorizedByUserId,
        kodeCabangKontrak);

    return toResponse(saved, balance.getSaldoTitipan());
  }

  private void postKomponenPelunasan(
      LocalDate tgl,
      String eventType,
      String komponen,
      ProductCoaPair pair,
      BigDecimal nominal,
      Long sourceId,
      LoanContract loan,
      Long createdByUserId,
      Long authorizedByUserId,
      String kodeCabangKontrak) {
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      return;
    }
    jurnalService.postPair(
        tgl,
        eventType,
        pelunasanKomponenKeterangan(komponen, loan),
        null,
        pair.coaDebitId(),
        pair.coaCreditId(),
        nominal,
        JournalEventTypes.SRC_EARLY_PAYOFF,
        sourceId,
        loan.getId(),
        null,
        createdByUserId,
        authorizedByUserId,
        false,
        kodeCabangKontrak);
  }

  /**
   * One allocation per unpaid installment. Pokok = full {@code sisaPokok}; bunga/denda = waterfall
   * pour of final (possibly reduced) aggregates into mode-preview line capacities (oldest JTO
   * first). Penalty is journal-only — not allocated to installment rows.
   */
  private void writePelunasanAllocations(
      LoanContract loan,
      List<InstallmentSchedule> rows,
      BigDecimal titipanSebelumDebit,
      TransaksiEarlyPayoff pending,
      String modePenalty) {
    LocalDate businessDate = pending.getTanggalSistem();
    EarlyPayoffCalculator.Result modeCalc =
        EarlyPayoffCalculator.calculate(
            rows,
            pending.getModeBunga(),
            modePenalty,
            pending.getPenaltyPct(),
            businessDate);

    Map<Long, EarlyPayoffCalculator.LineBreakdown> capacityByScheduleId = new HashMap<>();
    for (EarlyPayoffCalculator.LineBreakdown line : modeCalc.lines()) {
      capacityByScheduleId.put(line.scheduleId(), line);
    }

    short kol = loan.getKolCif() != null ? loan.getKolCif() : KOL_DEFAULT;
    String urutan = requireUrutanPemotongan(kol);
    BigDecimal running = nz(titipanSebelumDebit);
    BigDecimal remainingBunga = nz(pending.getBungaComponent());
    BigDecimal remainingDenda = nz(pending.getDendaComponent());
    List<AutoDebetAllocation> allocs = new ArrayList<>();

    for (InstallmentSchedule row : rows) {
      if (InstallmentStatus.PAID.equals(row.getStatus())) {
        continue;
      }
      EarlyPayoffCalculator.LineBreakdown cap = capacityByScheduleId.get(row.getId());
      BigDecimal capBunga = cap == null ? BigDecimal.ZERO : nz(cap.bungaHitung());
      BigDecimal capDenda = cap == null ? BigDecimal.ZERO : nz(cap.dendaHitung());

      BigDecimal potongP =
          cap != null ? nz(cap.pokokHitung()) : nz(row.getSisaPokok());
      BigDecimal potongB = remainingBunga.min(capBunga);
      BigDecimal potongD = remainingDenda.min(capDenda);
      remainingBunga = remainingBunga.subtract(potongB);
      remainingDenda = remainingDenda.subtract(potongD);

      BigDecimal totalPotong = potongP.add(potongB).add(potongD);
      if (totalPotong.compareTo(BigDecimal.ZERO) <= 0) {
        continue;
      }

      BigDecimal sebelum = running;
      BigDecimal sesudah = sebelum.subtract(totalPotong);
      running = sesudah;

      AutoDebetAllocation alloc = new AutoDebetAllocation();
      alloc.setEodRunId(null);
      alloc.setBusinessDate(businessDate);
      alloc.setLoanContractId(loan.getId());
      alloc.setInstallmentScheduleId(row.getId());
      alloc.setNoAngsuran(row.getNoAngsuran());
      alloc.setKolSaatItu(kol);
      alloc.setUrutanPemotongan(urutan);
      alloc.setPotongPokok(potongP);
      alloc.setPotongBunga(potongB);
      alloc.setPotongDenda(potongD);
      alloc.setTotalPotong(totalPotong);
      alloc.setSaldoTitipanSebelum(sebelum);
      alloc.setSaldoTitipanSesudah(sesudah);
      alloc.setStatusBarisSebelum(row.getStatus());
      alloc.setStatusBarisSesudah(InstallmentStatus.PAID);
      alloc.setSumber(AutoDebetAllocation.SUMBER_PELUNASAN_DIPERCEPAT);
      alloc.setKeterangan(pelunasanAllocationKeterangan(loan));
      allocs.add(alloc);
    }

    if (!allocs.isEmpty()) {
      autoDebetAllocationRepository.saveAll(allocs);
    }
  }

  private String requireUrutanPemotongan(short kol) {
    Kolektibilitas k =
        kolektibilitasRepository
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

  private static BigDecimal nz(BigDecimal v) {
    return v == null ? BigDecimal.ZERO : v;
  }

  private TransaksiEarlyPayoff newPending(
      LoanContract loan,
      Long pengajuId,
      EarlyPayoffCalculator.Result calc,
      BigDecimal saldoTitipan) {
    TransaksiEarlyPayoff ep = new TransaksiEarlyPayoff();
    ep.setLoanContractId(loan.getId());
    ep.setNomorRekeningKredit(loan.getNomorRekeningKredit());
    ep.setUserPengajuId(pengajuId);
    ep.setModeBunga(calc.modeBunga());
    ep.setPenaltyPct(calc.penaltyPct());
    ep.setPokokComponent(calc.pokokComponent());
    ep.setBungaComponent(calc.bungaComponent());
    ep.setDasarPenalty(calc.dasarPenalty());
    ep.setPenaltyAmount(calc.penaltyAmount());
    ep.setDendaComponent(calc.dendaComponent());
    ep.setTotal(calc.total());
    ep.setSaldoTitipanSaatAju(saldoTitipan);
    ep.setTanggalSistem(calc.tanggalSistem());
    ep.setStatus(TransaksiEarlyPayoff.STATUS_MENUNGGU_OTOR);
    return earlyPayoffRepository.save(ep);
  }

  private EarlyPayoffCalculator.Result compute(
      Long loanId, String modeBunga, String modePenalty, BigDecimal penaltyPct) {
    List<InstallmentSchedule> rows =
        scheduleRepository.findByLoanContractIdOrderByNoAngsuranAsc(loanId);
    return EarlyPayoffCalculator.calculate(
        rows, modeBunga, modePenalty, penaltyPct, systemDate());
  }

  /**
   * Cap bunga/denda ke hasil mode (0..max). Tolak dengan ApiException jika di luar rentang.
   */
  private EarlyPayoffCalculator.Result applyComponentOverrides(
      EarlyPayoffCalculator.Result modeCalc,
      BigDecimal bungaComponent,
      BigDecimal dendaComponent) {
    if (bungaComponent.compareTo(modeCalc.bungaComponent()) > 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Bunga tidak boleh melebihi maksimal mode ("
              + modeCalc.bungaComponent().toPlainString()
              + ").");
    }
    if (dendaComponent.compareTo(modeCalc.dendaComponent()) > 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Denda tidak boleh melebihi maksimal mode ("
              + modeCalc.dendaComponent().toPlainString()
              + ").");
    }
    try {
      return EarlyPayoffCalculator.withDendaOverride(
          EarlyPayoffCalculator.withBungaOverride(modeCalc, bungaComponent), dendaComponent);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
  }

  private OtorisasiRequest createRequest(
      String status,
      String jalur,
      LoanContract loan,
      UserAccount pengaju,
      UserAccount assignee,
      EarlyPayoffCalculator.Result calc,
      Long earlyPayoffId,
      Instant decidedAt) {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT);
    req.setStatus(status);
    req.setJalur(jalur);
    req.setLoanContractId(loan.getId());
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(
        buildSnapshotRingkas(loan, pengaju, assignee, calc, earlyPayoffId));
    if (decidedAt != null) {
      req.setDecidedAt(decidedAt);
    }
    return requestRepository.save(req);
  }

  private void writeSnapshot(
      OtorisasiRequest req, String keputusan, Long pengajuId, Long otorId, String catatan) {
    OtorisasiSnapshot snap = new OtorisasiSnapshot();
    snap.setOtorisasiRequestId(req.getId());
    snap.setKeputusan(keputusan);
    snap.setUserPengajuId(pengajuId);
    snap.setUserOtorId(otorId);
    snap.setCatatan(catatan);
    snap.setPayloadJson(req.getSnapshotRingkas() != null ? req.getSnapshotRingkas() : "{}");
    snapshotRepository.save(snap);
  }

  private String buildSnapshotRingkas(
      LoanContract loan,
      UserAccount pengaju,
      UserAccount assignee,
      EarlyPayoffCalculator.Result calc,
      Long earlyPayoffId) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT);
    map.put("earlyPayoffId", earlyPayoffId);
    map.put("loanContractId", loan.getId());
    map.put("nomorRekeningKredit", loan.getNomorRekeningKredit());
    map.put("noReferensiInternal", loan.getNoReferensiInternal());
    map.put("nomorKontrak", loan.getNomorKontrak());
    map.put("modeBunga", calc.modeBunga());
    map.put("modePenalty", calc.modePenalty());
    map.put("penaltyPct", calc.penaltyPct());
    map.put("pokokComponent", calc.pokokComponent());
    map.put("sisaPokokEf", calc.sisaPokokEf());
    map.put("bungaComponent", calc.bungaComponent());
    map.put("dasarPenalty", calc.dasarPenalty());
    map.put("penaltyAmount", calc.penaltyAmount());
    map.put("dendaComponent", calc.dendaComponent());
    map.put("total", calc.total());
    map.put("cutoffJto", calc.cutoffJto() == null ? null : calc.cutoffJto().toString());
    map.put("n", calc.n());
    map.put("N", calc.N());
    map.put("tanggalSistem", calc.tanggalSistem().toString());
    if (pengaju != null) {
      map.put("pengajuId", pengaju.getId());
      map.put("pengajuUsername", pengaju.getUsername());
      map.put("pengajuNama", pengaju.getFullName());
    }
    if (assignee != null) {
      map.put("assigneeId", assignee.getId());
      map.put("assigneeUsername", assignee.getUsername());
      map.put("assigneeNama", assignee.getFullName());
    }
    try {
      return objectMapper.writeValueAsString(map);
    } catch (JsonProcessingException e) {
      return "{\"loanContractId\":" + loan.getId() + "}";
    }
  }

  private UserAccount requireKandidatAssignee(Long assigneeUserId) {
    boolean ok =
        kandidatService.listKandidat(HakOtorisasiCodes.OTOR_PELUNASAN_DIPERCEPAT).stream()
            .anyMatch(k -> k.userId().equals(assigneeUserId));
    if (!ok) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi OTOR_PELUNASAN_DIPERCEPAT (aktif + HAK).");
    }
    return userAccountRepository
        .findById(assigneeUserId)
        .orElseThrow(
            () -> new ApiException(HttpStatus.BAD_REQUEST, "User assignee tidak ditemukan."));
  }

  private void verifyAssigneePassword(UserAccount assignee, String password) {
    passwordAuthGuard.requirePassword(
        assignee,
        password,
        "Password tukang otor wajib diisi.",
        "Password tukang otor salah.");
  }

  private String normalizeJalur(String jalur) {
    if (jalur == null || jalur.isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Jalur otorisasi wajib diisi (REMOTE atau MEJA).");
    }
    String j = jalur.trim().toUpperCase();
    if (!OtorisasiJalur.REMOTE.equals(j) && !OtorisasiJalur.MEJA.equals(j)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jalur otorisasi harus REMOTE atau MEJA.");
    }
    return j;
  }

  private BigDecimal normalizePenaltyPct(BigDecimal pct) {
    if (pct == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Penalty % wajib diisi.");
    }
    if (pct.compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Penalty % tidak boleh negatif.");
    }
    return pct.setScale(4, RoundingMode.HALF_UP);
  }

  private BigDecimal normalizeBungaComponent(BigDecimal bunga) {
    if (bunga == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga wajib diisi.");
    }
    if (bunga.compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Bunga tidak boleh negatif.");
    }
    return bunga.setScale(0, RoundingMode.HALF_UP);
  }

  private BigDecimal normalizeDendaComponent(BigDecimal denda) {
    if (denda == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Denda wajib diisi.");
    }
    if (denda.compareTo(BigDecimal.ZERO) < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Denda tidak boleh negatif.");
    }
    return denda.setScale(0, RoundingMode.HALF_UP);
  }

  private LoanContract requireActiveByNorek(String norekRaw) {
    if (norekRaw == null || norekRaw.isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
    String norek = norekRaw.trim();
    LoanContract loan =
        loanContractRepository
            .findByNomorRekeningKredit(norek)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Nomor rekening kredit tidak ditemukan atau belum aktif."));
    if (LoanContractStatus.PAID_OFF.equals(loan.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Kredit sudah lunas");
    }
    if (!LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
    return loan;
  }

  private ContractBalance requireBalance(Long loanContractId) {
    return balanceRepository
        .findById(loanContractId)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.CONFLICT,
                    "Saldo titipan belum tersedia untuk kredit ini (belum aktif?)."));
  }

  private PelunasanDipercepatSettings requireGlobalSettings() {
    return pelunasanSettingsRepository
        .findById(PELUNASAN_SINGLETON)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.CONFLICT, "Pengaturan pelunasan dipercepat belum di-seed."));
  }

  /**
   * Mode bunga + mode penalty + penalty%: prefer setting per produk; fallback singleton global
   * untuk mode bunga / penalty% (preview soft). Mode penalty tanpa kolom global → default
   * {@link EarlyPayoffCalculator#MODE_PENALTY_SISA_POKOK_EFEKTIF}.
   */
  private ModePenalty resolveModePenalty(LoanContract loan) {
    if (loan.getProductId() != null) {
      Product p = productRepository.findById(loan.getProductId()).orElse(null);
      if (p != null
          && p.getModeBungaPelunasan() != null
          && !p.getModeBungaPelunasan().isBlank()
          && p.getPenaltyPctDefault() != null) {
        return new ModePenalty(
            p.getModeBungaPelunasan(),
            resolveModePenaltyOrDefault(p.getModePenaltyPelunasan()),
            p.getPenaltyPctDefault());
      }
    }
    PelunasanDipercepatSettings g = requireGlobalSettings();
    return new ModePenalty(
        g.getModeBunga(),
        EarlyPayoffCalculator.MODE_PENALTY_SISA_POKOK_EFEKTIF,
        g.getPenaltyPctDefault());
  }

  private static String resolveModePenaltyOrDefault(String modePenalty) {
    if (modePenalty == null || modePenalty.isBlank()) {
      return EarlyPayoffCalculator.MODE_PENALTY_SISA_POKOK_EFEKTIF;
    }
    return modePenalty.trim().toUpperCase(Locale.ROOT);
  }

  private record ModePenalty(String modeBunga, String modePenalty, BigDecimal penaltyPct) {}

  private LocalDate systemDate() {
    return systemDateService.current();
  }

  private TransaksiPelunasanPreviewResponse toPreview(
      LoanContract loan,
      ContractBalance balance,
      ModePenalty settings,
      EarlyPayoffCalculator.Result calc) {
    Debitur debtor = debiturRepository.findById(loan.getDebtorId()).orElse(null);
    List<TransaksiPelunasanLineResponse> lines =
        calc.lines().stream()
            .map(
                l ->
                    new TransaksiPelunasanLineResponse(
                        l.scheduleId(),
                        l.noAngsuran(),
                        l.tglJatuhTempo(),
                        l.status(),
                        l.pokokJadwal(),
                        l.bungaJadwal(),
                        l.dendaJadwal(),
                        l.pokokHitung(),
                        l.bungaHitung(),
                        l.dendaHitung(),
                        l.catatanBunga()))
            .toList();
    return new TransaksiPelunasanPreviewResponse(
        loan.getId(),
        loan.getNomorRekeningKredit(),
        loan.getNomorKontrak(),
        loan.getNoReferensiInternal(),
        loan.getDebtorId(),
        debtor == null ? null : debtor.getCif(),
        debtor == null ? null : debtor.getNamaLengkap(),
        loan.getStatus(),
        balance.getSaldoTitipan(),
        calc.tanggalSistem(),
        calc.modeBunga(),
        calc.modePenalty(),
        settings.penaltyPct(),
        calc.penaltyPct(),
        calc.cutoffJto(),
        calc.n(),
        calc.N(),
        calc.pokokComponent(),
        calc.sisaPokokEf(),
        calc.bungaComponent(),
        calc.bungaComponent(),
        calc.dasarPenalty(),
        calc.penaltyAmount(),
        calc.dendaComponent(),
        calc.dendaComponent(),
        calc.total(),
        balance.getSaldoTitipan().compareTo(calc.total()) >= 0,
        lines);
  }

  private TransaksiEarlyPayoffResponse toResponse(TransaksiEarlyPayoff ep, BigDecimal saldoTitipan) {
    return new TransaksiEarlyPayoffResponse(
        ep.getId(),
        ep.getLoanContractId(),
        ep.getNomorRekeningKredit(),
        ep.getModeBunga(),
        ep.getPenaltyPct(),
        ep.getPokokComponent(),
        ep.getBungaComponent(),
        ep.getDasarPenalty(),
        ep.getPenaltyAmount(),
        ep.getDendaComponent(),
        ep.getTotal(),
        ep.getSaldoTitipanSaatAju(),
        ep.getTanggalSistem(),
        ep.getStatus(),
        ep.getOtorisasiRequestId(),
        saldoTitipan,
        ep.getCreatedAt());
  }

  private OtorisasiRequestResponse toRequestResponse(OtorisasiRequest r) {
    return new OtorisasiRequestResponse(
        r.getId(),
        r.getJenis(),
        r.getStatus(),
        r.getJalur(),
        r.getLoanContractId(),
        r.getUserPengajuId(),
        r.getAssigneeUserId(),
        r.getKeterangan(),
        r.getCreatedAt(),
        r.getDecidedAt(),
        r.isViaEdge());
  }

  /**
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan pelunasan yang sudah
   * POSTED.
   */
  private PrintValidasiHeader resolvePrintValidasi(TransaksiEarlyPayoffResponse earlyPayoff) {
    if (earlyPayoff == null || earlyPayoff.id() == null) {
      return null;
    }
    try {
      return printValidasiService.resolvePelunasanPosted(earlyPayoff.id());
    } catch (RuntimeException ex) {
      return null;
    }
  }
}
