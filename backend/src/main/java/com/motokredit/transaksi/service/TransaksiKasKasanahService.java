package com.motokredit.transaksi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.LimitJenisCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.transaksi.service.MasterKasKasanahDenominasiService;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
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
import com.motokredit.transaksi.domain.KasKasanahDenominasi;
import com.motokredit.transaksi.domain.TransaksiKasKasanah;
import com.motokredit.transaksi.domain.TransaksiKasKasanahDenominasi;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.KasKasanahDenominasiRepository;
import com.motokredit.transaksi.repo.TransaksiKasKasanahDenominasiRepository;
import com.motokredit.transaksi.repo.TransaksiKasKasanahRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiKasKasanahDenominasiItemRequest;
import com.motokredit.transaksi.web.dto.CreateTransaksiKasKasanahRequest;
import com.motokredit.transaksi.web.dto.KasKasanahVaultResponse;
import com.motokredit.transaksi.web.dto.TransaksiKasKasanahMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiKasKasanahResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mutasi Kas Kasanah ↔ Kas Teller. Nominal = Σ(qty × pecahan). Overlimit → OTOR_TRANSAKSI +
 * limitJenis=KAS_KASANAH. PENERIMAAN: cek pecahan vault + saldo Kas Kasanah. PENGEMBALIAN: cek
 * saldo Kas Teller saja (pecahan teller tidak dicek).
 *
 * <p>PHASE 13.10 — kedua sisi kas tag home teller; 2 baris tanpa RAK (Cabang §13.10).
 */
@Service
public class TransaksiKasKasanahService {

  public static final String MSG_PENDING_OTOR_TRX =
      "Cabang ini memiliki otorisasi Kas Kasanah yang masih menunggu. Transaksi Kas Kasanah baru tidak dapat dilakukan.";

  public static final String MSG_MIN_SATU_PECAHAN =
      "Minimal satu pecahan dengan qty lebih dari 0.";

  public static final String MSG_PECAHAN_TIDAK_DITEMUKAN = "Pecahan denominasi tidak ditemukan.";

  public static final String MSG_QTY_TIDAK_VALID = "Qty denominasi tidak boleh negatif.";

  public static final String MSG_SNAPSHOT_PECAHAN =
      "Snapshot Kas Kasanah tidak punya baris pecahan.";

  /** Reverse ditolak jika transaksi asal tidak punya baris pecahan (data lama / tidak aman). */
  public static final String MSG_REVERSAL_TANPA_DENOMINASI =
      "Transaksi Kas Kasanah ini tidak punya data denominasi; tidak dapat di-reversal.";

  /** Reverse ditolak jika nilai pecahan di baris transaksi sudah tidak ada di master. */
  public static final String MSG_REVERSAL_PECAHAN_HILANG =
      "Pecahan denominasi transaksi tidak ditemukan; tidak dapat di-reversal.";

  private final TransaksiKasKasanahRepository repository;
  private final TransaksiKasKasanahDenominasiRepository transaksiDenominasiRepository;
  private final KasKasanahDenominasiRepository denominasiRepository;
  private final KasKasanahDenominasiStokService stokService;
  private final MasterKasKasanahDenominasiService masterDenominasiService;
  private final MasterTransaksiService masterTransaksiService;
  private final HakLimitService hakLimitService;
  private final OtorisasiKandidatService kandidatService;
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final UserAccountRepository userAccountRepository;
  private final PasswordAuthGuard passwordAuthGuard;
  private final ObjectMapper objectMapper;
  private final SystemDateService systemDateService;
  private final JurnalService jurnalService;
  private final JurnalPreviewHelper jurnalPreviewHelper;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final PrintValidasiService printValidasiService;

  public TransaksiKasKasanahService(
      TransaksiKasKasanahRepository repository,
      TransaksiKasKasanahDenominasiRepository transaksiDenominasiRepository,
      KasKasanahDenominasiRepository denominasiRepository,
      KasKasanahDenominasiStokService stokService,
      MasterKasKasanahDenominasiService masterDenominasiService,
      MasterTransaksiService masterTransaksiService,
      HakLimitService hakLimitService,
      OtorisasiKandidatService kandidatService,
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      UserAccountRepository userAccountRepository,
      PasswordAuthGuard passwordAuthGuard,
      ObjectMapper objectMapper,
      SystemDateService systemDateService,
      JurnalService jurnalService,
      JurnalPreviewHelper jurnalPreviewHelper,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      CabangTrxJurnalService cabangTrxJurnalService,
      PrintValidasiService printValidasiService) {
    this.repository = repository;
    this.transaksiDenominasiRepository = transaksiDenominasiRepository;
    this.denominasiRepository = denominasiRepository;
    this.stokService = stokService;
    this.masterDenominasiService = masterDenominasiService;
    this.masterTransaksiService = masterTransaksiService;
    this.hakLimitService = hakLimitService;
    this.kandidatService = kandidatService;
    this.requestRepository = requestRepository;
    this.snapshotRepository = snapshotRepository;
    this.userAccountRepository = userAccountRepository;
    this.passwordAuthGuard = passwordAuthGuard;
    this.objectMapper = objectMapper;
    this.systemDateService = systemDateService;
    this.jurnalService = jurnalService;
    this.jurnalPreviewHelper = jurnalPreviewHelper;
    this.authorizedByResolver = authorizedByResolver;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.printValidasiService = printValidasiService;
  }

  @Transactional(readOnly = true)
  public List<TransaksiKasKasanahResponse> listHistori(Long tellerUserId) {
    return repository
        .findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(tellerUserId, systemDate())
        .stream()
        .map(this::toResponse)
        .toList();
  }

  /** Vault home cabang teller login — pecahan + qty + flag pending otor cabang. */
  @Transactional(readOnly = true)
  public KasKasanahVaultResponse vaultHome(UserAccount teller) {
    String home = cabangTrxJurnalService.resolveHomePoster(teller);
    return new KasKasanahVaultResponse(
        home,
        masterDenominasiService.adaPendingOtorKasKasanah(home),
        stokService.bacaQtyCabang(home));
  }

  @Transactional
  public TransaksiKasKasanahMutationResponse create(
      UserAccount teller, CreateTransaksiKasKasanahRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request Kas Kasanah wajib diisi.");
    }
    String keterangan = request.keterangan() == null ? "" : request.keterangan().trim();
    if (keterangan.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Keterangan wajib diisi.");
    }

    String jenis;
    try {
      jenis = MasterTransaksiService.normalizeKasKasanahJenis(request.jenis());
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    String homeCabang = cabangTrxJurnalService.resolveHomePoster(teller);
    requireTidakPendingTrx(homeCabang);
    stokService.requireStokKlopDenganSaldoGl(homeCabang, false);

    List<DenomLine> lines = resolveLines(request.items());
    BigDecimal nominal = nominalOf(lines);
    assertSaldoDanPecahan(teller.getId(), homeCabang, jenis, nominal, lines);

    long[] pair = masterTransaksiService.resolveKasKasanahPair(teller.getId(), jenis);
    Long coaDebitId = pair[0];
    Long coaCreditId = pair[1];
    String txnCode = txnCodeOf(jenis);

    if (!needsOtorisasi(teller.getId(), nominal)) {
      TransaksiKasKasanahResponse movement =
          postPosted(
              teller.getId(),
              homeCabang,
              jenis,
              txnCode,
              nominal,
              keterangan,
              coaDebitId,
              coaCreditId,
              lines,
              null);
      return TransaksiKasKasanahMutationResponse.posted(
          "Transaksi Kas Kasanah berhasil dicatat.", movement, resolvePrintValidasi(movement));
    }

    if (request.assigneeUserId() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nominal melebihi limit transaksi. Pilih tukang otor.");
    }

    UserAccount assignee = requireKandidatAssignee(request.assigneeUserId(), nominal);
    String jalur = normalizeJalur(request.jalur());

    if (OtorisasiJalur.REMOTE.equals(jalur)) {
      OtorisasiRequest saved =
          createRequest(
              OtorisasiRequestStatus.MENUNGGU,
              OtorisasiJalur.REMOTE,
              teller,
              assignee,
              nominal,
              jenis,
              txnCode,
              keterangan,
              lines,
              null);
      return TransaksiKasKasanahMutationResponse.menunggu(
          "Permintaan otorisasi Kas Kasanah berhasil dikirim.", toRequestResponse(saved));
    }

    verifyAssigneePassword(assignee, request.password());
    Instant now = Instant.now();
    OtorisasiRequest saved =
        createRequest(
            OtorisasiRequestStatus.DISETUJUI,
            OtorisasiJalur.MEJA,
            teller,
            assignee,
            nominal,
            jenis,
            txnCode,
            keterangan,
            lines,
            now);
    writeSnapshot(saved, OtorisasiKeputusan.SETUJU, teller.getId(), assignee.getId(), null);

    TransaksiKasKasanahResponse movement =
        postPosted(
            teller.getId(),
            homeCabang,
            jenis,
            txnCode,
            nominal,
            keterangan,
            coaDebitId,
            coaCreditId,
            lines,
            saved.getId());
    return TransaksiKasKasanahMutationResponse.posted(
        "Otorisasi langsung berhasil (Setuju). Kas Kasanah POSTED.",
        movement,
        resolvePrintValidasi(movement));
  }

  @Transactional
  public TransaksiKasKasanahResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    String jenis;
    try {
      jenis = MasterTransaksiService.normalizeKasKasanahJenis(stringVal(payload, "jenisKas"));
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.CONFLICT, ex.getMessage());
    }
    BigDecimal nominal = normalizeNominal(decimalVal(payload, "nominal"));
    String keterangan = stringVal(payload, "keterangan");
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Kas Kasanah tidak punya keterangan.");
    }
    String txnCode = stringVal(payload, "txnCode");
    if (txnCode == null || txnCode.isBlank()) {
      txnCode = txnCodeOf(jenis);
    }

    List<DenomLine> lines = parseSnapshotLines(payload);
    BigDecimal fromLines = nominalOf(lines);
    if (fromLines.compareTo(nominal) != 0) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Snapshot Kas Kasanah: nominal tidak sama dengan total pecahan.");
    }

    Long pengajuId = req.getUserPengajuId();
    UserAccount pengaju =
        userAccountRepository
            .findById(pengajuId)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.BAD_REQUEST, "User transaksi Kas Kasanah tidak ditemukan."));
    String homeCabang = cabangTrxJurnalService.resolveHomePoster(pengaju);
    stokService.requireStokKlopDenganSaldoGl(homeCabang, false);
    assertSaldoDanPecahan(pengajuId, homeCabang, jenis, nominal, lines);

    long[] pair = masterTransaksiService.resolveKasKasanahPair(pengajuId, jenis);
    return postPosted(
        pengajuId,
        homeCabang,
        jenis,
        txnCode,
        nominal,
        keterangan.trim(),
        pair[0],
        pair[1],
        lines,
        req.getId());
  }

  /** Dry-run jurnal Kas Kasanah dari snapshot otor — tanpa cek saldo / POST / GL. */
  @Transactional(readOnly = true)
  public List<JurnalPreviewHelper.PreviewLine> previewJurnalFromOtor(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    String jenis;
    try {
      jenis = MasterTransaksiService.normalizeKasKasanahJenis(stringVal(payload, "jenisKas"));
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.CONFLICT, ex.getMessage());
    }
    BigDecimal nominal = normalizeNominal(decimalVal(payload, "nominal"));
    String keterangan = stringVal(payload, "keterangan");
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Kas Kasanah tidak punya keterangan.");
    }
    String txnCode = stringVal(payload, "txnCode");
    if (txnCode == null || txnCode.isBlank()) {
      txnCode = txnCodeOf(jenis);
    }
    long[] pair = masterTransaksiService.resolveKasKasanahPair(req.getUserPengajuId(), jenis);
    UserAccount pengaju = userAccountRepository.findById(req.getUserPengajuId()).orElse(null);
    String home =
        pengaju == null ? null : cabangTrxJurnalService.resolveHomePoster(pengaju);
    return new ArrayList<>(
        jurnalPreviewHelper.fromPair(
            pair[0],
            pair[1],
            nominal,
            TransaksiTxnCodes.labelOf(txnCode),
            keterangan.trim(),
            JournalEventTypes.TRANSAKSI_KAS_KASANAH,
            "KAS_KASANAH",
            false,
            home == null || home.isBlank() ? null : home.trim()));
  }

  @Transactional(readOnly = true)
  public boolean needsOtorisasi(Long tellerUserId, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(tellerUserId);
    BigDecimal limit = lim.limitKasKasanah();
    if (limit == null) {
      return true;
    }
    return nominal.compareTo(limit) > 0;
  }

  private void assertSaldoDanPecahan(
      Long tellerUserId,
      String homeCabang,
      String jenis,
      BigDecimal nominal,
      List<DenomLine> lines) {
    if (TransaksiKasKasanah.JENIS_PENERIMAAN.equals(jenis)) {
      Map<Long, Integer> butuh = new LinkedHashMap<>();
      for (DenomLine line : lines) {
        butuh.put(line.denominasiId(), line.qty());
      }
      stokService.requireVaultCukup(homeCabang, butuh);
      masterTransaksiService.requireSaldoKasKasanahCukup(tellerUserId, nominal);
    } else if (TransaksiKasKasanah.JENIS_PENGEMBALIAN.equals(jenis)) {
      masterTransaksiService.requireSaldoKasTellerCukup(tellerUserId, nominal);
    }
  }

  private TransaksiKasKasanahResponse postPosted(
      Long userTransaksiId,
      String homeCabang,
      String jenis,
      String txnCode,
      BigDecimal nominal,
      String keteranganUser,
      Long coaDebitId,
      Long coaCreditId,
      List<DenomLine> lines,
      Long otorisasiRequestId) {
    TransaksiKasKasanah row = new TransaksiKasKasanah();
    row.setUserTransaksiId(userTransaksiId);
    row.setJenis(jenis);
    row.setTxnCode(txnCode);
    row.setNominal(nominal);
    row.setKeterangan(keteranganUser);
    row.setTanggalTransaksi(systemDate());
    row.setStatus(TransaksiKasKasanah.STATUS_POSTED);
    row.setCoaDebitId(coaDebitId);
    row.setCoaCreditId(coaCreditId);
    row.setOtorisasiRequestId(otorisasiRequestId);
    TransaksiKasKasanah saved = repository.save(row);

    saved.setKodeTransaksi(
        TransaksiTxnKodeHelper.assignUnique(
            txnCode, saved.getCreatedAt(), saved.getId(), repository::existsByKodeTransaksi));
    saved = repository.save(saved);

    saveDenominasiLines(saved.getId(), lines);
    applyVaultQty(homeCabang, jenis, lines);

    UserAccount teller =
        userAccountRepository
            .findById(userTransaksiId)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.BAD_REQUEST, "User transaksi Kas Kasanah tidak ditemukan."));
    String homeResolved = cabangTrxJurnalService.resolveHomePoster(teller);
    cabangTrxJurnalService.assertCabangSiapUntukTag(homeResolved);

    String ketSistem = TransaksiTxnCodes.labelOf(txnCode);
    jurnalService.postPair(
        systemDate(),
        JournalEventTypes.TRANSAKSI_KAS_KASANAH,
        ketSistem,
        keteranganUser,
        coaDebitId,
        coaCreditId,
        nominal,
        JournalEventTypes.SRC_TRANSAKSI_KAS_KASANAH,
        saved.getId(),
        null,
        null,
        userTransaksiId,
        authorizedByResolver.resolveAuthorizedByUserId(otorisasiRequestId),
        false,
        homeResolved);

    return toResponse(saved);
  }

  private void saveDenominasiLines(Long transaksiId, List<DenomLine> lines) {
    for (DenomLine line : lines) {
      TransaksiKasKasanahDenominasi row = new TransaksiKasKasanahDenominasi();
      row.setTransaksiId(transaksiId);
      row.setPecahan(line.pecahan());
      row.setQty(line.qty());
      transaksiDenominasiRepository.save(row);
    }
  }

  private void applyVaultQty(String homeCabang, String jenis, List<DenomLine> lines) {
    for (DenomLine line : lines) {
      if (TransaksiKasKasanah.JENIS_PENERIMAAN.equals(jenis)) {
        stokService.kurangiQty(homeCabang, line.denominasiId(), line.qty());
      } else {
        stokService.tambahQty(homeCabang, line.denominasiId(), line.qty());
      }
    }
  }

  /**
   * Mirror stok pecahan saat reversal Kas Kasanah POSTED. Penerimaan asal → qty kembali ke vault
   * home teller asal. Pengembalian asal → qty keluar vault; gagal jika stok kurang. Wajib punya
   * baris pecahan dan pecahan masih ada di master.
   */
  @Transactional
  public void applyReversalDenominasi(TransaksiKasKasanah row) {
    DenominasiReversalPlan plan = rencanaReversalDenominasi(row);
    for (DenominasiReversalStep step : plan.steps()) {
      if (TransaksiKasKasanah.JENIS_PENERIMAAN.equals(plan.jenis())) {
        stokService.tambahQty(plan.homeCabang(), step.denominasiId(), step.qty());
      } else {
        stokService.kurangiQty(plan.homeCabang(), step.denominasiId(), step.qty());
      }
    }
  }

  /**
   * Dry-run pecahan reverse. Null jika mirror aman. Dipakai lookup/create sebelum apply; apply tetap
   * memanggil {@link #applyReversalDenominasi} agar gagal utuh.
   */
  @Transactional(readOnly = true)
  public String alasanReversalDenominasiTidakAman(TransaksiKasKasanah row) {
    try {
      DenominasiReversalPlan plan = rencanaReversalDenominasi(row);
      if (TransaksiKasKasanah.JENIS_PENGEMBALIAN.equals(plan.jenis())) {
        for (DenominasiReversalStep step : plan.steps()) {
          int punya = stokService.bacaQtyCabang(plan.homeCabang(), step.denominasiId());
          if (punya < step.qty()) {
            return KasKasanahDenominasiStokService.MSG_DENOMINASI_TIDAK_VALID;
          }
        }
      }
      return null;
    } catch (ApiException ex) {
      return ex.getMessage();
    }
  }

  private DenominasiReversalPlan rencanaReversalDenominasi(TransaksiKasKasanah row) {
    if (row == null || row.getId() == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Kas Kasanah sumber tidak ditemukan.");
    }
    List<TransaksiKasKasanahDenominasi> lines =
        transaksiDenominasiRepository.findByTransaksiIdOrderByPecahanDesc(row.getId());
    if (lines == null || lines.isEmpty()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_REVERSAL_TANPA_DENOMINASI);
    }

    UserAccount teller =
        userAccountRepository
            .findById(row.getUserTransaksiId())
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.CONFLICT, "User transaksi Kas Kasanah tidak ditemukan."));
    String homeCabang = cabangTrxJurnalService.resolveHomePoster(teller);
    String jenis = row.getJenis();
    if (!TransaksiKasKasanah.JENIS_PENERIMAAN.equals(jenis)
        && !TransaksiKasKasanah.JENIS_PENGEMBALIAN.equals(jenis)) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Jenis Kas Kasanah sumber tidak dikenali: " + jenis);
    }

    List<DenominasiReversalStep> steps = new ArrayList<>();
    for (TransaksiKasKasanahDenominasi line : lines) {
      if (line == null || line.getQty() <= 0) {
        continue;
      }
      KasKasanahDenominasi pecahan =
          denominasiRepository
              .findByNilai(line.getPecahan())
              .orElseThrow(
                  () -> new ApiException(HttpStatus.CONFLICT, MSG_REVERSAL_PECAHAN_HILANG));
      steps.add(new DenominasiReversalStep(pecahan.getId(), line.getQty()));
    }
    if (steps.isEmpty()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_REVERSAL_TANPA_DENOMINASI);
    }
    return new DenominasiReversalPlan(homeCabang, jenis, steps);
  }

  private record DenominasiReversalStep(long denominasiId, int qty) {}

  private record DenominasiReversalPlan(
      String homeCabang, String jenis, List<DenominasiReversalStep> steps) {}

  private List<DenomLine> resolveLines(List<CreateTransaksiKasKasanahDenominasiItemRequest> items) {
    if (items == null || items.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_MIN_SATU_PECAHAN);
    }
    Map<Long, Integer> qtyById = new LinkedHashMap<>();
    for (CreateTransaksiKasKasanahDenominasiItemRequest item : items) {
      if (item == null || item.denominasiId() == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_PECAHAN_TIDAK_DITEMUKAN);
      }
      if (item.qty() == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_QTY_TIDAK_VALID);
      }
      if (item.qty() < 0) {
        throw new ApiException(HttpStatus.BAD_REQUEST, MSG_QTY_TIDAK_VALID);
      }
      if (item.qty() == 0) {
        continue;
      }
      if (qtyById.containsKey(item.denominasiId())) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Pecahan denominasi duplikat.");
      }
      qtyById.put(item.denominasiId(), item.qty());
    }
    if (qtyById.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, MSG_MIN_SATU_PECAHAN);
    }

    List<DenomLine> lines = new ArrayList<>();
    for (Map.Entry<Long, Integer> e : qtyById.entrySet()) {
      KasKasanahDenominasi pecahan =
          denominasiRepository
              .findById(e.getKey())
              .orElseThrow(
                  () -> new ApiException(HttpStatus.BAD_REQUEST, MSG_PECAHAN_TIDAK_DITEMUKAN));
      lines.add(new DenomLine(pecahan.getId(), pecahan.getNilai(), e.getValue()));
    }
    lines.sort((a, b) -> Integer.compare(b.pecahan(), a.pecahan()));
    return lines;
  }

  private List<DenomLine> parseSnapshotLines(Map<String, Object> payload) {
    Object raw = payload.get("pecahan");
    if (!(raw instanceof List<?> list) || list.isEmpty()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_SNAPSHOT_PECAHAN);
    }
    List<DenomLine> lines = new ArrayList<>();
    for (Object el : list) {
      if (!(el instanceof Map<?, ?> map)) {
        throw new ApiException(HttpStatus.CONFLICT, MSG_SNAPSHOT_PECAHAN);
      }
      Long denominasiId = toLong(map.get("denominasiId"));
      Integer pecahan = toInt(map.get("pecahan"));
      Integer qty = toInt(map.get("qty"));
      if (denominasiId == null || pecahan == null || qty == null || qty <= 0 || pecahan <= 0) {
        throw new ApiException(HttpStatus.CONFLICT, MSG_SNAPSHOT_PECAHAN);
      }
      KasKasanahDenominasi row =
          denominasiRepository
              .findById(denominasiId)
              .orElseThrow(
                  () -> new ApiException(HttpStatus.CONFLICT, MSG_PECAHAN_TIDAK_DITEMUKAN));
      if (row.getNilai() != pecahan) {
        throw new ApiException(HttpStatus.CONFLICT, MSG_SNAPSHOT_PECAHAN);
      }
      lines.add(new DenomLine(denominasiId, pecahan, qty));
    }
    lines.sort((a, b) -> Integer.compare(b.pecahan(), a.pecahan()));
    return lines;
  }

  private static BigDecimal nominalOf(List<DenomLine> lines) {
    BigDecimal total = BigDecimal.ZERO;
    for (DenomLine line : lines) {
      total =
          total.add(
              BigDecimal.valueOf(line.pecahan()).multiply(BigDecimal.valueOf(line.qty())));
    }
    return normalizeNominal(total);
  }

  private void requireTidakPendingTrx(String kodeCabang) {
    if (masterDenominasiService.adaPendingOtorKasKasanah(kodeCabang)) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_PENDING_OTOR_TRX);
    }
  }

  private static String txnCodeOf(String jenis) {
    if (TransaksiKasKasanah.JENIS_PENERIMAAN.equals(jenis)) {
      return TransaksiTxnCodes.KAS_KASANAH_PENERIMAAN;
    }
    return TransaksiTxnCodes.KAS_KASANAH_PENGEMBALIAN;
  }

  private OtorisasiRequest createRequest(
      String status,
      String jalur,
      UserAccount pengaju,
      UserAccount assignee,
      BigDecimal nominal,
      String jenis,
      String txnCode,
      String keterangan,
      List<DenomLine> lines,
      Instant decidedAt) {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_TRANSAKSI);
    req.setStatus(status);
    req.setJalur(jalur);
    req.setLoanContractId(null);
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(
        buildSnapshotRingkas(pengaju, assignee, nominal, jenis, txnCode, keterangan, lines));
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
      UserAccount pengaju,
      UserAccount assignee,
      BigDecimal nominal,
      String jenis,
      String txnCode,
      String keterangan,
      List<DenomLine> lines) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.OTOR_TRANSAKSI);
    map.put("limitJenis", LimitJenisCodes.KAS_KASANAH);
    map.put("jenisKas", jenis);
    map.put("txnCode", txnCode);
    map.put("nominal", nominal);
    map.put("keterangan", keterangan);
    map.put("tanggalSistem", systemDate().toString());
    List<Map<String, Object>> pecahan = new ArrayList<>();
    for (DenomLine line : lines) {
      Map<String, Object> row = new LinkedHashMap<>();
      row.put("denominasiId", line.denominasiId());
      row.put("pecahan", line.pecahan());
      row.put("qty", line.qty());
      pecahan.add(row);
    }
    map.put("pecahan", pecahan);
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
      return "{\"limitJenis\":\"KAS_KASANAH\",\"jenis\":\"" + jenis + "\"}";
    }
  }

  private Map<String, Object> parseSnapshot(String json) {
    if (json == null || json.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Kas Kasanah kosong; tidak bisa Setuju.");
    }
    try {
      return objectMapper.readValue(json, new TypeReference<>() {});
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Kas Kasanah tidak valid.");
    }
  }

  private static String stringVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static BigDecimal decimalVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Kas Kasanah tidak punya " + key + ".");
    }
    if (v instanceof BigDecimal bd) {
      return bd;
    }
    if (v instanceof Number n) {
      return BigDecimal.valueOf(n.doubleValue());
    }
    return new BigDecimal(String.valueOf(v));
  }

  private static Long toLong(Object v) {
    if (v == null) {
      return null;
    }
    if (v instanceof Number n) {
      return n.longValue();
    }
    try {
      return Long.valueOf(String.valueOf(v));
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  private static Integer toInt(Object v) {
    if (v == null) {
      return null;
    }
    if (v instanceof Number n) {
      return n.intValue();
    }
    try {
      return Integer.valueOf(String.valueOf(v));
    } catch (NumberFormatException ex) {
      return null;
    }
  }

  private UserAccount requireKandidatAssignee(Long assigneeUserId, BigDecimal nominal) {
    if (!kandidatService.isKandidatDenganLimit(
        assigneeUserId, HakOtorisasiCodes.OTOR_TRANSAKSI, nominal, LimitJenisCodes.KAS_KASANAH)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi transaksi dengan limit Kas Kasanah mencukupi.");
    }
    return userAccountRepository
        .findById(assigneeUserId)
        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "User assignee tidak ditemukan."));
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

  private static BigDecimal normalizeNominal(BigDecimal nominal) {
    if (nominal == null || nominal.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nominal harus lebih dari 0.");
    }
    return nominal.setScale(2, RoundingMode.HALF_UP);
  }

  private LocalDate systemDate() {
    return systemDateService.current();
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
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan Kas Kasanah yang sudah
   * POSTED.
   */
  private PrintValidasiHeader resolvePrintValidasi(TransaksiKasKasanahResponse movement) {
    if (movement == null || movement.id() == null) {
      return null;
    }
    try {
      return printValidasiService.resolveKasKasanahPosted(movement.id());
    } catch (RuntimeException ex) {
      return null;
    }
  }

  private TransaksiKasKasanahResponse toResponse(TransaksiKasKasanah r) {
    return new TransaksiKasKasanahResponse(
        r.getId(),
        r.getJenis(),
        r.getTxnCode(),
        r.getNominal(),
        r.getKeterangan(),
        r.getTanggalTransaksi(),
        r.getStatus(),
        r.getCoaDebitId(),
        r.getCoaCreditId(),
        r.getKodeTransaksi(),
        r.getCreatedAt());
  }

  private record DenomLine(long denominasiId, int pecahan, int qty) {}
}
