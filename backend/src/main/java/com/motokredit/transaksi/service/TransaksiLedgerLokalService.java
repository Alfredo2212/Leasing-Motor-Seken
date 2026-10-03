package com.motokredit.transaksi.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.LimitJenisCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.coa.service.CoaService;
import com.motokredit.otorisasi.domain.OtorisasiJalur;
import com.motokredit.otorisasi.domain.OtorisasiKeputusan;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.domain.OtorisasiSnapshot;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.otorisasi.service.OtorisasiKandidatService;
import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.transaksi.domain.TransaksiLedgerLokal;
import com.motokredit.transaksi.domain.TransaksiLedgerLokalLine;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalLineRepository;
import com.motokredit.transaksi.repo.TransaksiLedgerLokalRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiLedgerLokalRequest;
import com.motokredit.transaksi.web.dto.LedgerLokalLineRequest;
import com.motokredit.transaksi.web.dto.TransaksiLedgerLokalLineResponse;
import com.motokredit.transaksi.web.dto.TransaksiLedgerLokalMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiLedgerLokalResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
  private final JurnalPreviewHelper jurnalPreviewHelper;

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
      JurnalPreviewHelper jurnalPreviewHelper) {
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
    this.jurnalPreviewHelper = jurnalPreviewHelper;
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

  @Transactional
  public TransaksiLedgerLokalMutationResponse create(
      UserAccount teller, CreateTransaksiLedgerLokalRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request Ledger Lokal wajib diisi.");
    }
    List<NormalizedLine> lines = normalizeAndValidateLines(request.lines());
    BigDecimal total =
        lines.stream()
            .filter(l -> TransaksiLedgerLokalLine.SIDE_DEBET.equals(l.side()))
            .map(NormalizedLine::nominal)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    String txnCode = TransaksiTxnCodes.LEDGER_LOKAL;

    if (!needsOtorisasi(teller.getId(), total)) {
      TransaksiLedgerLokalResponse movement = postPosted(teller.getId(), txnCode, lines, null);
      return TransaksiLedgerLokalMutationResponse.posted(
          "Transaksi Ledger Lokal berhasil dicatat.", movement);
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
        "Otorisasi langsung berhasil (Setuju). Ledger Lokal POSTED.", movement);
  }

  @Transactional
  public TransaksiLedgerLokalResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    List<NormalizedLine> lines = parseLinesFromSnapshot(payload);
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
    List<NormalizedLine> lines = parseLinesFromSnapshot(payload);
    String txnCode = stringVal(payload, "txnCode");
    if (txnCode == null || txnCode.isBlank()) {
      txnCode = TransaksiTxnCodes.LEDGER_LOKAL;
    }
    String ketSistem = TransaksiTxnCodes.labelOf(txnCode);
    List<JurnalService.MultiLineSpec> specs =
        lines.stream()
            .map(
                l ->
                    new JurnalService.MultiLineSpec(
                        l.coaId(), l.side(), l.nominal(), ketSistem, l.keterangan()))
            .toList();
    return new ArrayList<>(
        jurnalPreviewHelper.fromMulti(specs, JournalEventTypes.TRANSAKSI_LEDGER_LOKAL, "LEDGER"));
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
      savedLines.add(lineRepository.save(line));
    }

    String ketSistem = TransaksiTxnCodes.labelOf(txnCode);
    List<JurnalService.MultiLineSpec> journalLines =
        savedLines.stream()
            .map(
                l ->
                    new JurnalService.MultiLineSpec(
                        l.getCoaId(),
                        l.getSide(),
                        l.getNominal(),
                        ketSistem,
                        l.getKeterangan()))
            .toList();
    jurnalService.postMulti(
        systemDate(),
        JournalEventTypes.TRANSAKSI_LEDGER_LOKAL,
        ketSistem,
        null,
        journalLines,
        JournalEventTypes.SRC_TRANSAKSI_LEDGER_LOKAL,
        saved.getId(),
        null,
        null,
        userTransaksiId);

    return toResponse(saved, savedLines);
  }

  private List<NormalizedLine> normalizeAndValidateLines(List<LedgerLokalLineRequest> raw) {
    if (raw == null || raw.isEmpty()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Minimal satu baris Debet dan satu baris Kredit.");
    }
    if (raw.size() > Short.MAX_VALUE) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Jumlah baris jurnal melebihi batas yang diizinkan.");
    }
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
      Long coaId = requireLeafId(r.coaId(), label);
      out.add(new NormalizedLine(side, coaId, nominal, ket));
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
    return out;
  }

  @SuppressWarnings("unchecked")
  private List<NormalizedLine> parseLinesFromSnapshot(Map<String, Object> payload) {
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
      requests.add(new LedgerLokalLineRequest(side, coaId, nominal, keterangan));
    }
    return normalizeAndValidateLines(requests);
  }

  private Long requireLeafId(Long coaId, String label) {
    if (coaId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, label + " wajib dipilih.");
    }
    return coaService.requireLeafForTransaksi(coaId, label).getId();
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
        r.getDecidedAt());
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

  private record NormalizedLine(String side, Long coaId, BigDecimal nominal, String keterangan) {}
}
