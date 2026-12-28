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
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.pembukuan.service.MasterPembukuanService;
import com.motokredit.master.pembukuan.web.dto.MasterPembukuanPersediaanResponse;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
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
import com.motokredit.otorisasi.service.OtorisasiPersediaanService;
import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;
import com.motokredit.printvalidasi.PrintValidasiService;
import com.motokredit.pembukuan.persediaan.domain.PersediaanJenis;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.pembukuan.rincianaba.domain.RincianAba;
import com.motokredit.pembukuan.rincianaba.domain.RincianAbaJenis;
import com.motokredit.pembukuan.rincianaba.service.RincianAbaService;
import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import com.motokredit.transaksi.domain.TransaksiLedgerLokalLine;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalLineRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiLedgerLokalRequest;
import com.motokredit.transaksi.web.dto.LedgerLokalLineRequest;
import com.motokredit.transaksi.web.dto.LedgerLokalDemandHintResponse;
import com.motokredit.transaksi.web.dto.LedgerLokalDepositoHintResponse;
import com.motokredit.transaksi.web.dto.LedgerLokalPersediaanHintResponse;
import com.motokredit.transaksi.web.dto.LedgerLokalTabunganHintResponse;
import com.motokredit.transaksi.web.dto.TransaksiLedgerLokalLineResponse;
import com.motokredit.transaksi.web.dto.TransaksiLedgerLokalMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiLedgerLokalResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Jurnal lokal multi Debet/Kredit COA leaf (tanpa rekening kredit). Overlimit → OTOR_TRANSAKSI +
 * limitJenis=LEDGER (dibandingkan total = Σ Debet = Σ Kredit).
 */
@Service
public class TransaksiLedgerLokalService {

  private final TransaksiLedgerLokalRepository repository;
  private final TransaksiLedgerLokalLineRepository lineRepository;
  private final CoaService coaService;
  private final HakLimitService hakLimitService;
  private final OtorisasiKandidatService kandidatService;
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final UserAccountRepository userAccountRepository;
  private final PasswordAuthGuard passwordAuthGuard;
  private final ObjectMapper objectMapper;
  private final SystemDateService systemDateService;
  private final JurnalService jurnalService;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final JurnalPreviewHelper jurnalPreviewHelper;
  private final RincianAbaService rincianAbaService;
  private final MasterTransaksiService masterTransaksiService;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final OtorisasiPersediaanService otorisasiPersediaanService;
  private final PersediaanJualMenungguQuery persediaanJualMenungguQuery;
  private final TransaksiPersediaanRepository persediaanRepository;
  private final MasterPembukuanService masterPembukuanService;
  private final PrintValidasiService printValidasiService;

  public TransaksiLedgerLokalService(
      TransaksiLedgerLokalRepository repository,
      TransaksiLedgerLokalLineRepository lineRepository,
      CoaService coaService,
      HakLimitService hakLimitService,
      OtorisasiKandidatService kandidatService,
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      UserAccountRepository userAccountRepository,
      PasswordAuthGuard passwordAuthGuard,
      ObjectMapper objectMapper,
      SystemDateService systemDateService,
      JurnalService jurnalService,
      CabangTrxJurnalService cabangTrxJurnalService,
      JurnalPreviewHelper jurnalPreviewHelper,
      RincianAbaService rincianAbaService,
      MasterTransaksiService masterTransaksiService,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      OtorisasiPersediaanService otorisasiPersediaanService,
      PersediaanJualMenungguQuery persediaanJualMenungguQuery,
      TransaksiPersediaanRepository persediaanRepository,
      MasterPembukuanService masterPembukuanService,
      PrintValidasiService printValidasiService) {
    this.repository = repository;
    this.lineRepository = lineRepository;
    this.coaService = coaService;
    this.hakLimitService = hakLimitService;
    this.kandidatService = kandidatService;
    this.requestRepository = requestRepository;
    this.snapshotRepository = snapshotRepository;
    this.userAccountRepository = userAccountRepository;
    this.passwordAuthGuard = passwordAuthGuard;
    this.objectMapper = objectMapper;
    this.systemDateService = systemDateService;
    this.jurnalService = jurnalService;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.jurnalPreviewHelper = jurnalPreviewHelper;
    this.rincianAbaService = rincianAbaService;
    this.masterTransaksiService = masterTransaksiService;
    this.authorizedByResolver = authorizedByResolver;
    this.otorisasiPersediaanService = otorisasiPersediaanService;
    this.persediaanJualMenungguQuery = persediaanJualMenungguQuery;
    this.persediaanRepository = persediaanRepository;
    this.masterPembukuanService = masterPembukuanService;
    this.printValidasiService = printValidasiService;
  }

  /**
   * Hint UI demand-deposit: jenis (TABUNGAN|GIRO|null), leafUnderDemand, hasAktif, saldo.
   * shared by Tabungan & Giro.
   */
  @Transactional(readOnly = true)
  public LedgerLokalDemandHintResponse demandHint(Long coaId) {
    if (coaId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA wajib dipilih.");
    }
    coaService.requireLeafForTransaksi(coaId, "COA");
    String jenis = rincianAbaService.resolveDemandJenis(coaId);
    boolean under = jenis != null;
    boolean hasAktif = under && rincianAbaService.hasAktif(coaId, jenis);
    BigDecimal saldo = masterTransaksiService.getCoaLeafSaldo(coaId).saldo();
    return new LedgerLokalDemandHintResponse(coaId, jenis, under, hasAktif, saldo);
  }

  /**
   * FE-compat wrapper Tabungan di atas {@link #demandHint(Long)}.
   * Endpoint generik: {@code /demand-hint/{coaId}} (shared by Tabungan & Giro).
   */
  @Transactional(readOnly = true)
  public LedgerLokalTabunganHintResponse tabunganHint(Long coaId) {
    LedgerLokalDemandHintResponse d = demandHint(coaId);
    boolean under = RincianAbaJenis.TABUNGAN.equals(d.jenis());
    return new LedgerLokalTabunganHintResponse(coaId, under, under && d.hasAktif(), d.saldo());
  }

  /** Hint UI: leaf di bawah Deposito? jumlah/list AKTIF? saldo COA saat ini. */
  @Transactional(readOnly = true)
  public LedgerLokalDepositoHintResponse depositoHint(Long coaId) {
    if (coaId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA wajib dipilih.");
    }
    coaService.requireLeafForTransaksi(coaId, "COA");
    boolean under = rincianAbaService.isLeafUnderDeposito(coaId);
    List<LedgerLokalDepositoHintResponse.AktifOption> aktif =
        under
            ? rincianAbaService.listAktifByCoa(coaId).stream()
                .map(
                    r ->
                        new LedgerLokalDepositoHintResponse.AktifOption(
                            r.getId(),
                            r.getNomorRekening(),
                            r.getNominal(),
                            r.getBungaPa(),
                            r.getJangkaWaktuBulan(),
                            r.getTanggalBuka(),
                            r.getTanggalJatuhTempo()))
                .toList()
            : List.of();
    BigDecimal saldo = masterTransaksiService.getCoaLeafSaldo(coaId).saldo();
    return new LedgerLokalDepositoHintResponse(coaId, under, aktif.size(), saldo, aktif);
  }

  /**
   * Hint UI jual tunai: leaf di bawah induk Persediaan Kendaraan, plus unit yang boleh dipilih.
   * Induk belum diisi → bukan persediaan kendaraan dan daftar kosong.
   */
  @Transactional(readOnly = true)
  public LedgerLokalPersediaanHintResponse persediaanHint(Long coaId) {
    if (coaId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "COA wajib dipilih.");
    }
    coaService.requireLeafForTransaksi(coaId, "COA");
    if (!isLeafUnderPersediaanKendaraan(coaId)) {
      return new LedgerLokalPersediaanHintResponse(coaId, false, List.of());
    }
    List<LedgerLokalPersediaanHintResponse.UnitOption> units =
        persediaanRepository
            .findByJenisAndStatusAndCoaDebetIdOrderByIdDesc(
                PersediaanJenis.KENDARAAN.name(), PersediaanStatus.AKTIF, coaId)
            .stream()
            .filter(u -> unitBolehDipilih(u, coaId))
            .map(
                u ->
                    new LedgerLokalPersediaanHintResponse.UnitOption(
                        u.getId(), ringkasanKendaraan(u), u.getHarga(), u.getKodeCabang().trim()))
            .toList();
    return new LedgerLokalPersediaanHintResponse(coaId, true, units);
  }

  @Transactional(readOnly = true)
  public List<TransaksiLedgerLokalResponse> listHistori(Long tellerUserId) {
    List<TransaksiLedgerLokal> headers =
        repository.findByUserTransaksiIdAndTanggalTransaksiOrderByCreatedAtDesc(
            tellerUserId, systemDate());
    if (headers.isEmpty()) {
      return List.of();
    }
    Map<Long, List<TransaksiLedgerLokalLine>> byLedger =
        lineRepository
            .findByLedgerIdInOrderByLedgerIdAscLineNoAsc(
                headers.stream().map(TransaksiLedgerLokal::getId).toList())
            .stream()
            .collect(Collectors.groupingBy(TransaksiLedgerLokalLine::getLedgerId));
    return headers.stream()
        .map(h -> toResponse(h, byLedger.getOrDefault(h.getId(), List.of())))
        .toList();
  }

  /**
   * Leaf COA untuk picker Ledger Lokal — Kas Teller sibling/assign orang lain dan COA Titipan
   * Nasabah (Master Transaksi) di-hide.
   */
  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listCoaLeavesForPicker(Long tellerUserId) {
    return masterTransaksiService.listLeavesForTransaksiPicker(tellerUserId);
  }

  @Transactional
  public TransaksiLedgerLokalMutationResponse create(
      UserAccount teller, CreateTransaksiLedgerLokalRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request Ledger Lokal wajib diisi.");
    }
    List<NormalizedLine> lines = normalizeAndValidateLines(teller.getId(), request.lines());
    BigDecimal total =
        lines.stream()
            .filter(l -> TransaksiLedgerLokalLine.SIDE_DEBET.equals(l.side()))
            .map(NormalizedLine::nominal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    String txnCode = TransaksiTxnCodes.LEDGER_LOKAL;

    if (!needsOtorisasi(teller.getId(), total)) {
      TransaksiLedgerLokalResponse movement = postPosted(teller.getId(), txnCode, lines, null);
      return TransaksiLedgerLokalMutationResponse.posted(
          "Transaksi Ledger Lokal berhasil dicatat.", movement, resolvePrintValidasi(movement));
    }

    if (request.assigneeUserId() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nominal melebihi limit transaksi. Pilih tukang otor.");
    }

    UserAccount assignee = requireKandidatAssignee(request.assigneeUserId(), total);
    String jalur = normalizeJalur(request.jalur());

    if (OtorisasiJalur.REMOTE.equals(jalur)) {
      OtorisasiRequest saved =
          createRequest(
              OtorisasiRequestStatus.MENUNGGU,
              OtorisasiJalur.REMOTE,
              teller,
              assignee,
              total,
              lines,
              null);
      return TransaksiLedgerLokalMutationResponse.menunggu(
          "Permintaan otorisasi Ledger Lokal berhasil dikirim.", toRequestResponse(saved));
    }

    verifyAssigneePassword(assignee, request.password());
    Instant now = Instant.now();
    OtorisasiRequest saved =
        createRequest(
            OtorisasiRequestStatus.DISETUJUI,
            OtorisasiJalur.MEJA,
            teller,
            assignee,
            total,
            lines,
            now);
    writeSnapshot(saved, OtorisasiKeputusan.SETUJU, teller.getId(), assignee.getId(), null);

    TransaksiLedgerLokalResponse movement =
        postPosted(teller.getId(), txnCode, lines, saved.getId());
    return TransaksiLedgerLokalMutationResponse.posted(
        "Otorisasi langsung berhasil (Setuju). Ledger Lokal POSTED.",
        movement,
        resolvePrintValidasi(movement));
  }

  @Transactional
  public TransaksiLedgerLokalResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    List<NormalizedLine> lines = parseLinesFromSnapshot(req.getUserPengajuId(), payload, req.getId());
    String txnCode = stringVal(payload, "txnCode");
    if (txnCode == null || txnCode.isBlank()) {
      txnCode = TransaksiTxnCodes.LEDGER_LOKAL;
    }

    return postPosted(req.getUserPengajuId(), txnCode, lines, req.getId());
  }

  /** Dry-run jurnal Ledger Lokal multi-line dari snapshot otor — tanpa POST/GL. */
  @Transactional(readOnly = true)
  public List<JurnalPreviewHelper.PreviewLine> previewJurnalFromOtor(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    List<NormalizedLine> lines = parseLinesFromSnapshot(req.getUserPengajuId(), payload, req.getId());
    String txnCode = stringVal(payload, "txnCode");
    if (txnCode == null || txnCode.isBlank()) {
      txnCode = TransaksiTxnCodes.LEDGER_LOKAL;
    }
    String ketSistem = TransaksiTxnCodes.labelOf(txnCode);
    List<JurnalService.MultiLineSpec> specs = toJournalUserSpecs(lines, ketSistem);
    List<JurnalService.MultiLineSpec> augmented =
        cabangTrxJurnalService.augmentWithNetRakPerCabang(specs);
    return new ArrayList<>(
        jurnalPreviewHelper.fromMulti(
            augmented, JournalEventTypes.TRANSAKSI_LEDGER_LOKAL, "LEDGER"));
  }

  @Transactional(readOnly = true)
  public boolean needsOtorisasi(Long tellerUserId, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(tellerUserId);
    BigDecimal limit = lim.limitLedger();
    if (limit == null) {
      return true;
    }
    return nominal.compareTo(limit) > 0;
  }

  private TransaksiLedgerLokalResponse postPosted(
      Long userTransaksiId,
      String txnCode,
      List<NormalizedLine> lines,
      Long otorisasiRequestId) {
    BigDecimal totalDebet =
        lines.stream()
            .filter(l -> TransaksiLedgerLokalLine.SIDE_DEBET.equals(l.side()))
            .map(NormalizedLine::nominal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

    TransaksiLedgerLokal row = new TransaksiLedgerLokal();
    row.setUserTransaksiId(userTransaksiId);
    row.setTxnCode(txnCode);
    row.setNominal(totalDebet);
    row.setTanggalTransaksi(systemDate());
    row.setStatus(TransaksiLedgerLokal.STATUS_POSTED);
    row.setOtorisasiRequestId(otorisasiRequestId);
    // Jejak komplemen wajib untuk reverse posting baru; snapshot otor bukan sumber kebenaran.
    row.setKomplemenJejakTersimpan(true);
    TransaksiLedgerLokal saved = repository.save(row);

    saved.setKodeTransaksi(
        TransaksiTxnKodeHelper.assignUnique(
            txnCode, saved.getCreatedAt(), saved.getId(), repository::existsByKodeTransaksi));
    saved = repository.save(saved);

    List<TransaksiLedgerLokalLine> savedLines = new ArrayList<>();
    int lineNo = 1;
    for (NormalizedLine nl : lines) {
      TransaksiLedgerLokalLine line = new TransaksiLedgerLokalLine();
      line.setLedgerId(saved.getId());
      line.setLineNo(lineNo++);
      line.setSide(nl.side());
      line.setCoaId(nl.coaId());
      line.setNominal(nl.nominal());
      line.setKeterangan(nl.keterangan());
      isiJejakKomplemen(line, nl);
      savedLines.add(lineRepository.save(line));
    }

    String ketSistem = TransaksiTxnCodes.labelOf(txnCode);
    List<JurnalService.MultiLineSpec> journalLines = toJournalUserSpecs(lines, ketSistem);
    cabangTrxJurnalService.postLedgerLokal(
        systemDate(),
        JournalEventTypes.TRANSAKSI_LEDGER_LOKAL,
        ketSistem,
        null,
        journalLines,
        JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL,
        saved.getId(),
        null,
        userTransaksiId,
        authorizedByResolver.resolveAuthorizedByUserId(otorisasiRequestId));

    applyPersediaanTerjual(lines);
    applyRincianAbaDemand(lines, savedLines, saved.getId(), userTransaksiId);
    applyRincianAbaDeposito(lines, savedLines, saved.getId(), userTransaksiId);
    return toResponse(saved, savedLines);
  }

  /** Simpan jejak komplemen di baris ledger saat POSTED. Pola Phase R2: kolom pada baris. */
  private static void isiJejakKomplemen(TransaksiLedgerLokalLine line, NormalizedLine nl) {
    line.setPersediaanId(nl.persediaanId());
    line.setPembukaanRekening(nl.pembukaanRekening());
    line.setPenutupanRekening(nl.penutupanRekening());
    line.setPenempatanDeposito(nl.penempatanDeposito());
    line.setPencairanDeposito(nl.pencairanDeposito());
    line.setNomorRekening(nl.nomorRekening());
    line.setRincianAbaId(nl.rincianAbaId());
    if (nl.penempatanDeposito() || nl.pencairanDeposito()) {
      line.setAbaJenis(RincianAbaJenis.DEPOSITO);
    } else {
      line.setAbaJenis(nl.demandJenis());
    }
  }

  /**
   * Buka/tutup Rincian ABA demand-deposit setelah jurnal FINAL berhasil. shared by Tabungan &
   * Giro.
   */
  private void applyRincianAbaDemand(
      List<NormalizedLine> lines,
      List<TransaksiLedgerLokalLine> savedLines,
      Long ledgerId,
      Long actorUserId) {
    String sourceType = JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL;
    for (int i = 0; i < lines.size(); i++) {
      NormalizedLine nl = lines.get(i);
      TransaksiLedgerLokalLine savedLine = savedLines.get(i);
      if (nl.pembukaanRekening()) {
        RincianAba opened =
            rincianAbaService.openFromLedger(
                nl.coaId(),
                nl.demandJenis(),
                nl.nomorRekening(),
                nl.bungaPa(),
                nl.keterangan(),
                sourceType,
                ledgerId,
                actorUserId,
                nl.kodeCabang());
        savedLine.setRincianAbaId(opened.getId());
        savedLine.setNomorRekening(opened.getNomorRekening());
        savedLine.setAbaJenis(opened.getJenis());
        lineRepository.save(savedLine);
      } else if (nl.penutupanRekening()) {
        RincianAba aktif = rincianAbaService.findAktifDemand(nl.coaId(), nl.demandJenis());
        if (aktif != null) {
          savedLine.setRincianAbaId(aktif.getId());
          savedLine.setNomorRekening(aktif.getNomorRekening());
          savedLine.setAbaJenis(aktif.getJenis());
          lineRepository.save(savedLine);
        }
        rincianAbaService.closeFromLedger(
            nl.coaId(), nl.demandJenis(), sourceType, ledgerId, actorUserId);
      }
    }
  }

  /** Penempatan/pencairan Rincian ABA Deposito setelah jurnal FINAL berhasil. */
  private void applyRincianAbaDeposito(
      List<NormalizedLine> lines,
      List<TransaksiLedgerLokalLine> savedLines,
      Long ledgerId,
      Long actorUserId) {
    String sourceType = JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL;
    for (int i = 0; i < lines.size(); i++) {
      NormalizedLine nl = lines.get(i);
      TransaksiLedgerLokalLine savedLine = savedLines.get(i);
      if (nl.penempatanDeposito()) {
        RincianAba opened =
            rincianAbaService.openDepositoFromLedger(
                nl.coaId(),
                nl.nomorRekening(),
                nl.bungaPa(),
                nl.jangkaWaktuBulan(),
                nl.tanggalBuka(),
                nl.nominal(),
                nl.keterangan(),
                sourceType,
                ledgerId,
                actorUserId,
                nl.kodeCabang());
        savedLine.setRincianAbaId(opened.getId());
        savedLine.setNomorRekening(opened.getNomorRekening());
        savedLine.setAbaJenis(RincianAbaJenis.DEPOSITO);
        lineRepository.save(savedLine);
      } else if (nl.pencairanDeposito()) {
        savedLine.setRincianAbaId(nl.rincianAbaId());
        savedLine.setAbaJenis(RincianAbaJenis.DEPOSITO);
        lineRepository.save(savedLine);
        rincianAbaService.closeDepositoFromLedger(
            nl.rincianAbaId(), nl.coaId(), sourceType, ledgerId, actorUserId);
      }
    }
  }

  private List<NormalizedLine> normalizeAndValidateLines(
      Long tellerUserId, List<LedgerLokalLineRequest> raw) {
    return normalizeAndValidateLines(tellerUserId, raw, null);
  }

  private List<NormalizedLine> normalizeAndValidateLines(
      Long tellerUserId, List<LedgerLokalLineRequest> raw, Long excludeRequestId) {
    if (raw == null || raw.isEmpty()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Minimal satu baris Debet dan satu baris Kredit.");
    }
    if (raw.size() > Short.MAX_VALUE) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Jumlah baris jurnal melebihi batas yang diizinkan.");
    }
    UserAccount teller =
        userAccountRepository
            .findById(tellerUserId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.BAD_REQUEST, "User teller tidak ditemukan."));
    String homeCabang = cabangTrxJurnalService.resolveHomePoster(teller);
    List<NormalizedLine> out = new ArrayList<>();
    BigDecimal sumDebet = BigDecimal.ZERO;
    BigDecimal sumKredit = BigDecimal.ZERO;
    int countDebet = 0;
    int countKredit = 0;
    int idx = 0;
    for (LedgerLokalLineRequest r : raw) {
      idx++;
      if (r == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Baris ke-" + idx + " tidak valid.");
      }
      String side = r.side() == null ? "" : r.side().trim().toUpperCase();
      if (!TransaksiLedgerLokalLine.SIDE_DEBET.equals(side)
          && !TransaksiLedgerLokalLine.SIDE_KREDIT.equals(side)) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Sisi baris ke-" + idx + " harus D atau C.");
      }
      String ket = r.keterangan() == null ? "" : r.keterangan().trim();
      if (ket.isEmpty()) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Keterangan baris ke-" + idx + " wajib diisi.");
      }
      if (ket.length() > 1000) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST, "Keterangan baris ke-" + idx + " maksimal 1000 karakter.");
      }
      BigDecimal nominal = normalizeNominal(r.nominal());
      String label =
          TransaksiLedgerLokalLine.SIDE_DEBET.equals(side)
              ? "COA Debet baris ke-" + idx
              : "COA Kredit baris ke-" + idx;
      Long coaId = requireLeafId(tellerUserId, r.coaId(), label);
      String kodeCabang =
          r.kodeCabang() == null || r.kodeCabang().isBlank()
              ? homeCabang
              : r.kodeCabang().trim();
      // Kredit persediaan: cabang klien diabaikan dan ditimpa dari unit saat aturan jual.
      if (!(TransaksiLedgerLokalLine.SIDE_KREDIT.equals(side)
          && isLeafUnderPersediaanKendaraan(coaId))) {
        cabangTrxJurnalService.assertCabangSiapUntukTag(kodeCabang);
      }
      boolean penutupan = Boolean.TRUE.equals(r.penutupanRekening());
      String norek = r.nomorRekening() == null ? null : r.nomorRekening().trim();
      if (norek != null && norek.isEmpty()) {
        norek = null;
      }
      out.add(
          new NormalizedLine(
              side,
              coaId,
              nominal,
              ket,
              kodeCabang,
              norek,
              r.bungaPa(),
              penutupan,
              false,
              null,
              r.jangkaWaktuBulan(),
              r.tanggalBuka(),
              r.rincianAbaId(),
              false,
              false,
              r.persediaanId()));
      if (TransaksiLedgerLokalLine.SIDE_DEBET.equals(side)) {
        sumDebet = sumDebet.add(nominal);
        countDebet++;
      } else {
        sumKredit = sumKredit.add(nominal);
        countKredit++;
      }
    }
    if (countDebet == 0 || countKredit == 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Minimal satu baris Debet dan satu baris Kredit.");
    }
    if (sumDebet.compareTo(BigDecimal.ZERO) <= 0
        || sumKredit.compareTo(BigDecimal.ZERO) <= 0
        || sumDebet.compareTo(sumKredit) != 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Total Debet dan Kredit harus sama dan lebih dari 0.");
    }
    List<NormalizedLine> normalized =
        applyPersediaanJualRules(
            applyDepositoRules(applyDemandDepositRules(out)), excludeRequestId);
    requireSumberTidakNegatif(tellerUserId, normalized);
    return normalized;
  }

  /** Sumber dana (COA yang saldonya berkurang) tidak boleh jadi negatif — termasuk Kas Teller. */
  private void requireSumberTidakNegatif(Long tellerUserId, List<NormalizedLine> lines) {
    Map<Long, BigDecimal> debetByCoa = new LinkedHashMap<>();
    Map<Long, BigDecimal> kreditByCoa = new LinkedHashMap<>();
    for (NormalizedLine l : lines) {
      if (TransaksiLedgerLokalLine.SIDE_DEBET.equals(l.side())) {
        debetByCoa.merge(l.coaId(), l.nominal(), BigDecimal::add);
      } else {
        kreditByCoa.merge(l.coaId(), l.nominal(), BigDecimal::add);
      }
    }
    masterTransaksiService.requireSaldoTidakNegatifUntukMutasiPerCoa(
        tellerUserId, debetByCoa, kreditByCoa);
  }

  /**
   * Deteksi pembukaan/penutupan demand-deposit (Tabungan | Giro). Flag disimpan di snapshot
   * otorisasi dan diterapkan hanya pada post FINAL. shared by Tabungan & Giro.
   */
  private List<NormalizedLine> applyDemandDepositRules(List<NormalizedLine> lines) {
    Map<Long, Long> coaLineCount = new LinkedHashMap<>();
    for (NormalizedLine l : lines) {
      coaLineCount.merge(l.coaId(), 1L, Long::sum);
    }

    Set<Long> openedCoa = new HashSet<>();
    List<NormalizedLine> out = new ArrayList<>(lines.size());
    int idx = 0;
    for (NormalizedLine l : lines) {
      idx++;
      String demandJenis = rincianAbaService.resolveDemandJenis(l.coaId());
      boolean underDemand = demandJenis != null;
      boolean underDeposito = rincianAbaService.isLeafUnderDeposito(l.coaId());
      boolean hasAktif =
          underDemand && rincianAbaService.hasAktif(l.coaId(), demandJenis);
      String jenisLabel = underDemand ? RincianAbaService.demandJenisLabel(demandJenis) : null;
      boolean pembukaan = false;
      boolean penutupan = l.penutupanRekening();
      String norek = l.nomorRekening();
      BigDecimal bunga = l.bungaPa();

      if (TransaksiLedgerLokalLine.SIDE_DEBET.equals(l.side()) && underDemand && !hasAktif) {
        pembukaan = true;
        if (norek == null || norek.isBlank()) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Debet ke-"
                  + idx
                  + ": Nomor rekening wajib diisi (Transaksi Pembukaan Rekening "
                  + jenisLabel
                  + ").");
        }
        if (norek.length() > 64) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Debet ke-" + idx + ": Nomor rekening maksimal 64 karakter.");
        }
        if (bunga == null) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Debet ke-"
                  + idx
                  + ": Bunga (% p.a.) wajib diisi (Transaksi Pembukaan Rekening "
                  + jenisLabel
                  + ").");
        }
        if (bunga.compareTo(BigDecimal.ZERO) < 0) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Baris Debet ke-" + idx + ": Bunga tidak boleh negatif.");
        }
        try {
          rincianAbaService.assertNomorRekeningUniqueInLeaf(l.coaId(), norek, demandJenis);
        } catch (ApiException ex) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Baris Debet ke-" + idx + ": " + ex.getMessage());
        }
        if (!openedCoa.add(l.coaId())) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Tidak boleh membuka rekening "
                  + jenisLabel
                  + " yang sama lebih dari sekali dalam satu jurnal.");
        }
        if (penutupan) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Debet ke-" + idx + ": Penutupan Rekening hanya untuk baris Kredit.");
        }
      } else if (!(underDeposito && TransaksiLedgerLokalLine.SIDE_DEBET.equals(l.side()))) {
        // Bukan pembukaan demand-deposit — abaikan field buka kecuali kandidat Penempatan
        // Deposito (diproses di applyDepositoRules). shared by Tabungan & Giro.
        norek = null;
        bunga = null;
      }

      if (penutupan) {
        if (!TransaksiLedgerLokalLine.SIDE_KREDIT.equals(l.side())) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris ke-" + idx + ": Penutupan Rekening hanya untuk baris Kredit.");
        }
        if (!underDemand) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-"
                  + idx
                  + ": Penutupan Rekening hanya untuk leaf Tabungan atau Giro.");
        }
        if (!hasAktif) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-"
                  + idx
                  + ": Tidak ada rekening "
                  + jenisLabel
                  + " aktif untuk COA ini.");
        }
        BigDecimal saldo = masterTransaksiService.getCoaLeafSaldo(l.coaId()).saldo();
        if (l.nominal().compareTo(saldo) != 0) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-"
                  + idx
                  + ": Penutupan Rekening hanya jika nominal Kredit sama dengan saldo COA.");
        }
        if (coaLineCount.getOrDefault(l.coaId(), 0L) > 1) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-"
                  + idx
                  + ": Penutupan Rekening tidak boleh digabung dengan baris lain pada COA yang sama.");
        }
      }

      out.add(
          new NormalizedLine(
              l.side(),
              l.coaId(),
              l.nominal(),
              l.keterangan(),
              l.kodeCabang(),
              norek,
              bunga,
              penutupan,
              pembukaan,
              demandJenis,
              l.jangkaWaktuBulan(),
              l.tanggalBuka(),
              l.rincianAbaId(),
              false,
              false,
              l.persediaanId()));
    }
    return out;
  }

  /**
   * Deteksi penempatan/pencairan Deposito. Setiap Debet leaf Deposito = penempatan; setiap Kredit
   * leaf Deposito = pencairan. Flag disimpan di snapshot otorisasi; apply hanya pada post FINAL.
   */
  private List<NormalizedLine> applyDepositoRules(List<NormalizedLine> lines) {
    Set<Long> pickedCloseIds = new HashSet<>();
    Set<String> placedNorekKeys = new HashSet<>();
    List<NormalizedLine> out = new ArrayList<>(lines.size());
    int idx = 0;
    for (NormalizedLine l : lines) {
      idx++;
      boolean underDeposito = rincianAbaService.isLeafUnderDeposito(l.coaId());
      boolean penempatan = false;
      boolean pencairan = false;
      String norek = l.nomorRekening();
      BigDecimal bunga = l.bungaPa();
      Integer jangka = l.jangkaWaktuBulan();
      LocalDate tglBuka = l.tanggalBuka();
      Long rincianAbaId = l.rincianAbaId();

      if (underDeposito && TransaksiLedgerLokalLine.SIDE_DEBET.equals(l.side())) {
        penempatan = true;
        if (l.penutupanRekening() || l.pembukaanRekening()) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Debet ke-"
                  + idx
                  + ": Leaf Deposito tidak boleh digabung dengan aturan Tabungan.");
        }
        if (norek == null || norek.isBlank()) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Debet ke-"
                  + idx
                  + ": Nomor rekening wajib diisi (Penempatan Deposito).");
        }
        if (norek.length() > 64) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Debet ke-" + idx + ": Nomor rekening maksimal 64 karakter.");
        }
        if (bunga == null) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Debet ke-" + idx + ": Bunga (% p.a.) wajib diisi (Penempatan Deposito).");
        }
        if (bunga.compareTo(BigDecimal.ZERO) < 0) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Baris Debet ke-" + idx + ": Bunga tidak boleh negatif.");
        }
        if (jangka == null || jangka < 1) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Debet ke-"
                  + idx
                  + ": Jangka waktu (bulan) wajib diisi minimal 1 (Penempatan Deposito).");
        }
        if (tglBuka == null) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Debet ke-" + idx + ": Tanggal buka wajib diisi (Penempatan Deposito).");
        }
        String norekKey = l.coaId() + "|" + norek.toLowerCase();
        if (!placedNorekKeys.add(norekKey)) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Debet ke-"
                  + idx
                  + ": Nomor rekening Deposito duplikat dalam jurnal yang sama pada COA ini.");
        }
        try {
          rincianAbaService.assertNomorRekeningUniqueInLeaf(l.coaId(), norek);
        } catch (ApiException ex) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Baris Debet ke-" + idx + ": " + ex.getMessage());
        }
        rincianAbaId = null;
      } else if (underDeposito && TransaksiLedgerLokalLine.SIDE_KREDIT.equals(l.side())) {
        pencairan = true;
        if (l.penutupanRekening() || l.pembukaanRekening()) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-"
                  + idx
                  + ": Leaf Deposito tidak boleh digabung dengan aturan Tabungan.");
        }
        if (rincianAbaId == null) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-"
                  + idx
                  + ": Deposito aktif wajib dipilih (Pencairan Deposito).");
        }
        RincianAba aktif;
        try {
          aktif = rincianAbaService.requireAktifDepositoOnCoa(rincianAbaId, l.coaId());
        } catch (ApiException ex) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Baris Kredit ke-" + idx + ": " + ex.getMessage());
        }
        if (aktif.getNominal() == null || aktif.getNominal().compareTo(l.nominal()) != 0) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-"
                  + idx
                  + ": Nominal pencairan harus sama dengan nominal penempatan Deposito.");
        }
        if (!pickedCloseIds.add(rincianAbaId)) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-"
                  + idx
                  + ": Deposito yang sama tidak boleh dicairkan lebih dari sekali dalam satu jurnal.");
        }
        norek = null;
        bunga = null;
        jangka = null;
        tglBuka = null;
      } else {
        // Bukan baris Deposito — abaikan field khusus Deposito jika ikut terkirim.
        jangka = null;
        tglBuka = null;
        rincianAbaId = null;
      }

      out.add(
          new NormalizedLine(
              l.side(),
              l.coaId(),
              l.nominal(),
              l.keterangan(),
              l.kodeCabang(),
              norek,
              bunga,
              l.penutupanRekening(),
              l.pembukaanRekening(),
              l.demandJenis(),
              jangka,
              tglBuka,
              rincianAbaId,
              penempatan,
              pencairan,
              l.persediaanId()));
    }
    return out;
  }

  /**
   * Jual tunai kendaraan. Debet leaf di bawah induk persediaan ditolak. Kredit mewajibkan satu
   * unit AKTIF, nominal = harga buku, dan cabang baris ditimpa dari unit. Dipanggil ulang saat
   * preview dan Setuju; {@code excludeRequestId} supaya jurnal MENUNGGU tidak mengunci dirinya.
   */
  private List<NormalizedLine> applyPersediaanJualRules(
      List<NormalizedLine> lines, Long excludeRequestId) {
    Long parentId = persediaanKendaraanParentId();
    Set<Long> tree =
        parentId == null ? Set.of() : coaService.collectSelfAndDescendantIds(parentId);
    Set<Long> pickedUnitIds = new HashSet<>();
    List<NormalizedLine> out = new ArrayList<>(lines.size());
    int idx = 0;
    for (NormalizedLine l : lines) {
      idx++;
      final int baris = idx;
      boolean under = isLeafUnderPersediaanKendaraan(l.coaId(), parentId, tree);
      Long persediaanId = l.persediaanId();
      String kodeCabang = l.kodeCabang();

      if (under && TransaksiLedgerLokalLine.SIDE_DEBET.equals(l.side())) {
        throw new ApiException(
            HttpStatus.BAD_REQUEST,
            "Baris Debet ke-"
                + idx
                + ": Debet ke Persediaan Kendaraan ditolak. Stok masuk hanya lewat catat motor.");
      }
      if (under && TransaksiLedgerLokalLine.SIDE_KREDIT.equals(l.side())) {
        if (persediaanId == null) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-" + idx + ": Unit kendaraan wajib dipilih (Jual Tunai).");
        }
        TransaksiPersediaan unit =
            persediaanRepository
                .findById(persediaanId)
                .orElseThrow(
                    () ->
                        new ApiException(
                            HttpStatus.BAD_REQUEST,
                            "Baris Kredit ke-" + baris + ": Unit kendaraan tidak ditemukan."));
        if (!PersediaanJenis.KENDARAAN.name().equals(unit.getJenis())) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-" + idx + ": Hanya unit kendaraan yang boleh dijual di sini.");
        }
        if (!PersediaanStatus.AKTIF.equals(unit.getStatus())) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-"
                  + idx
                  + ": Unit kendaraan harus berstatus AKTIF.");
        }
        if (!Objects.equals(unit.getCoaDebetId(), l.coaId())) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-" + idx + ": Unit kendaraan tidak berada pada COA baris ini.");
        }
        if (otorisasiPersediaanService.isMenunggu(unit.getId())) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-"
                  + idx
                  + ": Unit sedang menunggu otorisasi Persediaan.");
        }
        if (persediaanJualMenungguQuery.isJualMenunggu(unit.getId(), excludeRequestId)) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-"
                  + idx
                  + ": Unit sedang menunggu jual di permintaan Ledger Lokal lain.");
        }
        if (unit.getHarga() == null || unit.getHarga().compareTo(l.nominal()) != 0) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-"
                  + idx
                  + ": Nominal harus sama dengan harga buku unit.");
        }
        String kodeUnit = unit.getKodeCabang() == null ? "" : unit.getKodeCabang().trim();
        if (kodeUnit.isEmpty()) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-" + idx + ": Kode cabang unit kosong.");
        }
        if (!pickedUnitIds.add(unit.getId())) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST,
              "Baris Kredit ke-"
                  + idx
                  + ": Unit yang sama tidak boleh dijual lebih dari sekali dalam satu jurnal.");
        }
        try {
          cabangTrxJurnalService.assertCabangSiapUntukTag(kodeUnit);
        } catch (ApiException ex) {
          throw new ApiException(
              HttpStatus.BAD_REQUEST, "Baris Kredit ke-" + idx + ": " + ex.getMessage());
        }
        kodeCabang = kodeUnit;
      } else {
        persediaanId = null;
      }

      out.add(
          new NormalizedLine(
              l.side(),
              l.coaId(),
              l.nominal(),
              l.keterangan(),
              kodeCabang,
              l.nomorRekening(),
              l.bungaPa(),
              l.penutupanRekening(),
              l.pembukaanRekening(),
              l.demandJenis(),
              l.jangkaWaktuBulan(),
              l.tanggalBuka(),
              l.rincianAbaId(),
              l.penempatanDeposito(),
              l.pencairanDeposito(),
              persediaanId));
    }
    return out;
  }

  /** Tulis TERJUAL setelah jurnal final sukses. Satu kegagalan membatalkan seluruh posting. */
  private void applyPersediaanTerjual(List<NormalizedLine> lines) {
    for (NormalizedLine nl : lines) {
      if (nl.persediaanId() == null) {
        continue;
      }
      TransaksiPersediaan unit =
          persediaanRepository
              .findById(nl.persediaanId())
              .orElseThrow(
                  () ->
                      new ApiException(
                          HttpStatus.CONFLICT,
                          "Unit kendaraan tidak ditemukan. Penjualan dibatalkan."));
      if (!PersediaanJenis.KENDARAAN.name().equals(unit.getJenis())
          || !PersediaanStatus.AKTIF.equals(unit.getStatus())) {
        throw new ApiException(
            HttpStatus.CONFLICT,
            "Unit kendaraan tidak lagi dapat dijual. Penjualan dibatalkan.");
      }
      unit.setStatus(PersediaanStatus.TERJUAL);
      unit.touchUpdatedAt();
      persediaanRepository.save(unit);
    }
  }

  private boolean unitBolehDipilih(TransaksiPersediaan unit, Long coaId) {
    if (unit == null || unit.getId() == null) {
      return false;
    }
    if (!PersediaanJenis.KENDARAAN.name().equals(unit.getJenis())) {
      return false;
    }
    if (!PersediaanStatus.AKTIF.equals(unit.getStatus())) {
      return false;
    }
    if (!Objects.equals(coaId, unit.getCoaDebetId())) {
      return false;
    }
    if (unit.getHarga() == null || unit.getHarga().compareTo(BigDecimal.ZERO) <= 0) {
      return false;
    }
    if (unit.getKodeCabang() == null || unit.getKodeCabang().isBlank()) {
      return false;
    }
    if (otorisasiPersediaanService.isMenunggu(unit.getId())) {
      return false;
    }
    return !persediaanJualMenungguQuery.isJualMenunggu(unit.getId(), null);
  }

  private boolean isLeafUnderPersediaanKendaraan(Long leafId) {
    Long parentId = persediaanKendaraanParentId();
    if (parentId == null) {
      return false;
    }
    return isLeafUnderPersediaanKendaraan(
        leafId, parentId, coaService.collectSelfAndDescendantIds(parentId));
  }

  private static boolean isLeafUnderPersediaanKendaraan(
      Long leafId, Long parentId, Set<Long> tree) {
    if (leafId == null || parentId == null || tree == null) {
      return false;
    }
    if (Objects.equals(parentId, leafId)) {
      return false;
    }
    return tree.contains(leafId);
  }

  private Long persediaanKendaraanParentId() {
    MasterPembukuanPersediaanResponse cfg = masterPembukuanService.getPersediaan();
    return cfg == null ? null : cfg.kendaraanCoaId();
  }

  private static String ringkasanKendaraan(TransaksiPersediaan row) {
    String joined =
        String.join(
            " ",
            nullToEmpty(row.getJenisKendaraan()),
            nullToEmpty(row.getMerk()),
            nullToEmpty(row.getTipe()),
            nullToEmpty(row.getNomorPolisi()));
    String trimmed = joined.trim();
    return trimmed.isEmpty() ? "Kendaraan #" + row.getId() : trimmed;
  }

  private static String nullToEmpty(String value) {
    return value == null ? "" : value.trim();
  }

  @SuppressWarnings("unchecked")
  private List<NormalizedLine> parseLinesFromSnapshot(
      Long tellerUserId, Map<String, Object> payload, Long excludeRequestId) {
    Object raw = payload.get("lines");
    if (!(raw instanceof List<?> list) || list.isEmpty()) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Snapshot Ledger Lokal tidak punya baris (lines).");
    }
    List<LedgerLokalLineRequest> requests = new ArrayList<>();
    for (Object item : list) {
      if (!(item instanceof Map<?, ?> m)) {
        throw new ApiException(HttpStatus.CONFLICT, "Snapshot baris Ledger Lokal tidak valid.");
      }
      Map<String, Object> map = (Map<String, Object>) m;
      String side = stringVal(map, "side");
      Long coaId = longVal(map, "coaId");
      BigDecimal nominal = decimalVal(map, "nominal");
      String keterangan = stringVal(map, "keterangan");
      String nomorRekening = stringVal(map, "nomorRekening");
      BigDecimal bungaPa = optionalDecimalVal(map, "bungaPa");
      Boolean penutupan =
          map.get("penutupanRekening") == null
              ? null
              : Boolean.parseBoolean(String.valueOf(map.get("penutupanRekening")));
      Integer jangkaWaktuBulan = optionalIntegerVal(map, "jangkaWaktuBulan");
      LocalDate tanggalBuka = optionalLocalDateVal(map, "tanggalBuka");
      Long rincianAbaId = optionalLongVal(map, "rincianAbaId");
      String kodeCabang = stringVal(map, "kodeCabang");
      Long persediaanId = optionalLongVal(map, "persediaanId");
      requests.add(
          new LedgerLokalLineRequest(
              side,
              coaId,
              nominal,
              keterangan,
              nomorRekening,
              bungaPa,
              penutupan,
              jangkaWaktuBulan,
              tanggalBuka,
              rincianAbaId,
              kodeCabang,
              persediaanId));
    }
    return normalizeAndValidateLines(tellerUserId, requests, excludeRequestId);
  }

  private Long requireLeafId(Long tellerUserId, Long coaId, String label) {
    if (coaId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, label + " wajib dipilih.");
    }
    ChartOfAccount leaf = coaService.requireLeafForTransaksi(coaId, label);
    if (leaf.isRak()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Leaf RAK tidak boleh dipilih manual di Ledger Lokal.");
    }
    if (leaf.isKhasanah()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Leaf Khasanah tidak boleh dipilih manual di Ledger Lokal.");
    }
    Long leafId = leaf.getId();
    masterTransaksiService.requireKasTellerLeafAllowedForUser(tellerUserId, leafId);
    masterTransaksiService.requireTitipanNasabahLeafNotForLedgerLokal(leafId);
    return leafId;
  }

  private static List<JurnalService.MultiLineSpec> toJournalUserSpecs(
      List<NormalizedLine> lines, String ketSistem) {
    return lines.stream()
        .map(
            l ->
                new JurnalService.MultiLineSpec(
                    l.coaId(),
                    l.side(),
                    l.nominal(),
                    ketSistem,
                    l.keterangan(),
                    l.kodeCabang()))
        .toList();
  }

  private OtorisasiRequest createRequest(
      String status,
      String jalur,
      UserAccount pengaju,
      UserAccount assignee,
      BigDecimal total,
      List<NormalizedLine> lines,
      Instant decidedAt) {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_TRANSAKSI);
    req.setStatus(status);
    req.setJalur(jalur);
    req.setLoanContractId(null);
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(buildSnapshotRingkas(pengaju, assignee, total, lines));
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
      BigDecimal total,
      List<NormalizedLine> lines) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.OTOR_TRANSAKSI);
    map.put("limitJenis", LimitJenisCodes.LEDGER);
    map.put("txnCode", TransaksiTxnCodes.LEDGER_LOKAL);
    map.put("nominal", total);
    map.put("tanggalSistem", systemDate().toString());
    List<Map<String, Object>> lineMaps = new ArrayList<>();
    for (NormalizedLine l : lines) {
      Map<String, Object> lm = new LinkedHashMap<>();
      lm.put("side", l.side());
      lm.put("coaId", l.coaId());
      lm.put("nominal", l.nominal());
      lm.put("keterangan", l.keterangan());
      lm.put("kodeCabang", l.kodeCabang());
      if (l.pembukaanRekening()) {
        lm.put("pembukaanRekening", true);
        lm.put("nomorRekening", l.nomorRekening());
        lm.put("bungaPa", l.bungaPa());
      }
      if (l.penutupanRekening()) {
        lm.put("penutupanRekening", true);
      }
      if (l.penempatanDeposito()) {
        lm.put("penempatanDeposito", true);
        lm.put("nomorRekening", l.nomorRekening());
        lm.put("bungaPa", l.bungaPa());
        lm.put("jangkaWaktuBulan", l.jangkaWaktuBulan());
        lm.put("tanggalBuka", l.tanggalBuka() == null ? null : l.tanggalBuka().toString());
      }
      if (l.pencairanDeposito()) {
        lm.put("pencairanDeposito", true);
        lm.put("rincianAbaId", l.rincianAbaId());
      }
      if (l.persediaanId() != null) {
        lm.put("persediaanId", l.persediaanId());
      }
      lineMaps.add(lm);
    }
    map.put("lines", lineMaps);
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
      return "{\"limitJenis\":\"LEDGER\",\"nominal\":" + total + "}";
    }
  }

  private Map<String, Object> parseSnapshot(String json) {
    if (json == null || json.isBlank()) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Snapshot Ledger Lokal kosong; tidak bisa Setuju.");
    }
    try {
      return objectMapper.readValue(json, new TypeReference<>() {});
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Ledger Lokal tidak valid.");
    }
  }

  private static String stringVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static BigDecimal decimalVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Ledger Lokal tidak punya " + key + ".");
    }
    if (v instanceof BigDecimal bd) {
      return bd;
    }
    if (v instanceof Number n) {
      return BigDecimal.valueOf(n.doubleValue());
    }
    return new BigDecimal(String.valueOf(v));
  }

  private static BigDecimal optionalDecimalVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      return null;
    }
    if (v instanceof BigDecimal bd) {
      return bd;
    }
    if (v instanceof Number n) {
      return BigDecimal.valueOf(n.doubleValue());
    }
    String s = String.valueOf(v).trim();
    if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
      return null;
    }
    return new BigDecimal(s);
  }

  private static Integer optionalIntegerVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      return null;
    }
    if (v instanceof Number n) {
      return n.intValue();
    }
    String s = String.valueOf(v).trim();
    if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
      return null;
    }
    return Integer.parseInt(s);
  }

  private static Long optionalLongVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      return null;
    }
    if (v instanceof Number n) {
      return n.longValue();
    }
    String s = String.valueOf(v).trim();
    if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
      return null;
    }
    return Long.parseLong(s);
  }

  private static LocalDate optionalLocalDateVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      return null;
    }
    if (v instanceof LocalDate d) {
      return d;
    }
    String s = String.valueOf(v).trim();
    if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
      return null;
    }
    return LocalDate.parse(s);
  }

  private static Long longVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Ledger Lokal tidak punya " + key + ".");
    }
    if (v instanceof Number n) {
      return n.longValue();
    }
    return Long.parseLong(String.valueOf(v));
  }

  private UserAccount requireKandidatAssignee(Long assigneeUserId, BigDecimal nominal) {
    if (!kandidatService.isKandidatDenganLimit(
        assigneeUserId, HakOtorisasiCodes.OTOR_TRANSAKSI, nominal, LimitJenisCodes.LEDGER)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi transaksi dengan limit Ledger mencukupi.");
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

  private BigDecimal normalizeNominal(BigDecimal nominal) {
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
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan Ledger Lokal yang sudah
   * POSTED.
   */
  private PrintValidasiHeader resolvePrintValidasi(TransaksiLedgerLokalResponse movement) {
    if (movement == null || movement.id() == null) {
      return null;
    }
    try {
      return printValidasiService.resolveLedgerLokalPosted(movement.id());
    } catch (RuntimeException ex) {
      return null;
    }
  }

  private TransaksiLedgerLokalResponse toResponse(
      TransaksiLedgerLokal r, List<TransaksiLedgerLokalLine> lines) {
    List<TransaksiLedgerLokalLineResponse> lineResponses =
        lines.stream()
            .map(
                l ->
                    new TransaksiLedgerLokalLineResponse(
                        l.getLineNo(),
                        l.getSide(),
                        l.getCoaId(),
                        l.getNominal(),
                        l.getKeterangan()))
            .toList();
    return new TransaksiLedgerLokalResponse(
        r.getId(),
        r.getTxnCode(),
        r.getNominal(),
        r.getTanggalTransaksi(),
        r.getStatus(),
        r.getKodeTransaksi(),
        r.getCreatedAt(),
        lineResponses);
  }

  /**
   * Baris jurnal ternormalisasi. {@code demandJenis} = TABUNGAN|GIRO saat leaf di bawah induk
   * demand-deposit (dipakai open/close FINAL). shared by Tabungan & Giro.
   */
  private record NormalizedLine(
      String side,
      Long coaId,
      BigDecimal nominal,
      String keterangan,
      String kodeCabang,
      String nomorRekening,
      BigDecimal bungaPa,
      boolean penutupanRekening,
      boolean pembukaanRekening,
      String demandJenis,
      Integer jangkaWaktuBulan,
      LocalDate tanggalBuka,
      Long rincianAbaId,
      boolean penempatanDeposito,
      boolean pencairanDeposito,
      Long persediaanId) {}
}
