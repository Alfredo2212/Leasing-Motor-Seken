package com.motokredit.pembukuan.bdd.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.LimitJenisCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.pembukuan.domain.MasterPembukuanJenis;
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
import com.motokredit.pembukuan.amor.AmorFlatScheduleGenerator;
import com.motokredit.pembukuan.amor.AmorLineStatuses;
import com.motokredit.pembukuan.amor.AmorMulaiMode;
import com.motokredit.pembukuan.amor.AmorScheduleLine;
import com.motokredit.pembukuan.amor.AmorValidatedPlan;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.amor.service.AmorFlatTransaksiSupport;
import com.motokredit.pembukuan.amor.web.dto.AmorFlatPreviewResponse;
import com.motokredit.pembukuan.bdd.domain.TransaksiBdd;
import com.motokredit.pembukuan.bdd.domain.TransaksiBddAmorLine;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddAmorLineRepository;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddRepository;
import com.motokredit.pembukuan.bdd.web.dto.BddIndukResponse;
import com.motokredit.pembukuan.bdd.web.dto.BddMutationResponse;
import com.motokredit.pembukuan.bdd.web.dto.BddPreviewRequest;
import com.motokredit.pembukuan.bdd.web.dto.CreateBddRequest;
import com.motokredit.pembukuan.bdd.web.dto.TransaksiBddResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;
import com.motokredit.printvalidasi.PrintValidasiService;
import java.math.BigDecimal;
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
 * Transaksi BDD — create/otorisasi + Pair 1 jurnal (tanpa nomor). Pair 2 via EOD (phase berikutnya).
 *
 * <p>PHASE 13.12 — tag {@code kode_cabang} = home pengaju via {@link CabangTrxJurnalService}.
 */
@Service
public class TransaksiBddService {

  private static final String KET_SISTEM_PAIR1 = "BDD Pair 1";

  private final AmorFlatTransaksiSupport amorSupport;
  private final TransaksiBddRepository bddRepository;
  private final TransaksiBddAmorLineRepository amorLineRepository;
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
  private final MasterTransaksiService masterTransaksiService;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final PrintValidasiService printValidasiService;

  public TransaksiBddService(
      AmorFlatTransaksiSupport amorSupport,
      TransaksiBddRepository bddRepository,
      TransaksiBddAmorLineRepository amorLineRepository,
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
      MasterTransaksiService masterTransaksiService,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      CabangTrxJurnalService cabangTrxJurnalService,
      PrintValidasiService printValidasiService) {
    this.amorSupport = amorSupport;
    this.bddRepository = bddRepository;
    this.amorLineRepository = amorLineRepository;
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
    this.masterTransaksiService = masterTransaksiService;
    this.authorizedByResolver = authorizedByResolver;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.printValidasiService = printValidasiService;
  }

  @Transactional(readOnly = true)
  public BddIndukResponse indukStatus() {
    return new BddIndukResponse(amorSupport.isIndukLengkap(MasterPembukuanJenis.BDD));
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listPair1DebetOptions() {
    return amorSupport.listPair1DebetOptions(MasterPembukuanJenis.BDD);
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listFreeLeafOptions() {
    return amorSupport.listFreeLeafOptions();
  }

  @Transactional(readOnly = true)
  public AmorFlatPreviewResponse preview(BddPreviewRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request preview wajib diisi.");
    }
    return amorSupport.preview(
        MasterPembukuanJenis.BDD,
        request.keterangan(),
        request.nominal(),
        request.jangkaWaktuBulan(),
        request.amorMulai(),
        request.coaPair1DebetId(),
        request.coaPair1KreditId(),
        request.coaPair2DebetId(),
        request.coaPair2KreditId());
  }

  @Transactional
  public BddMutationResponse create(UserAccount teller, CreateBddRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request BDD wajib diisi.");
    }
    AmorValidatedPlan plan =
        amorSupport.validateAndPlan(
            MasterPembukuanJenis.BDD,
            request.keterangan(),
            request.nominal(),
            request.jangkaWaktuBulan(),
            request.amorMulai(),
            request.coaPair1DebetId(),
            request.coaPair1KreditId(),
            request.coaPair2DebetId(),
            request.coaPair2KreditId());
    gateSaldoPair1(teller.getId(), plan);

    if (!needsOtorisasi(teller.getId(), plan.nominal())) {
      TransaksiBddResponse saved = activatePosted(teller.getId(), plan, null);
      return BddMutationResponse.aktif(
          "BDD berhasil dicatat.", saved, resolvePrintValidasi(saved.id()));
    }

    if (request.assigneeUserId() == null) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nominal melebihi limit transaksi. Pilih tukang otor.");
    }
    UserAccount assignee = requireKandidatAssignee(request.assigneeUserId(), plan.nominal());
    String jalur = normalizeJalur(request.jalur());

    if (OtorisasiJalur.REMOTE.equals(jalur)) {
      OtorisasiRequest saved =
          createRequest(
              OtorisasiRequestStatus.MENUNGGU,
              OtorisasiJalur.REMOTE,
              teller,
              assignee,
              plan,
              null);
      return BddMutationResponse.menunggu(
          "Permintaan otorisasi BDD berhasil dikirim.", toRequestResponse(saved));
    }

    verifyAssigneePassword(assignee, request.password());
    Instant now = Instant.now();
    OtorisasiRequest otor =
        createRequest(
            OtorisasiRequestStatus.DISETUJUI,
            OtorisasiJalur.MEJA,
            teller,
            assignee,
            plan,
            now);
    writeSnapshot(otor, OtorisasiKeputusan.SETUJU, teller.getId(), assignee.getId(), null);

    TransaksiBddResponse saved = activatePosted(teller.getId(), plan, otor.getId());
    return BddMutationResponse.aktif(
        "Otorisasi langsung berhasil (Setuju). BDD AKTIF.",
        saved,
        resolvePrintValidasi(saved.id()));
  }

  @Transactional
  public TransaksiBddResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    AmorValidatedPlan plan =
        amorSupport.validateAndPlan(
            MasterPembukuanJenis.BDD,
            stringVal(payload, "keterangan"),
            decimalVal(payload, "nominal"),
            intVal(payload, "jangkaWaktuBulan"),
            stringVal(payload, "amorMulai"),
            longVal(payload, "coaPair1DebetId"),
            longVal(payload, "coaPair1KreditId"),
            longVal(payload, "coaPair2DebetId"),
            longVal(payload, "coaPair2KreditId"));
    gateSaldoPair1(req.getUserPengajuId(), plan);
    return activatePosted(req.getUserPengajuId(), plan, req.getId());
  }

  /** Dry-run jurnal Pair 1 dari snapshot otor — tanpa POST/GL. */
  @Transactional(readOnly = true)
  public List<JurnalPreviewHelper.PreviewLine> previewJurnalFromOtor(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    AmorValidatedPlan plan =
        amorSupport.validateAndPlan(
            MasterPembukuanJenis.BDD,
            stringVal(payload, "keterangan"),
            decimalVal(payload, "nominal"),
            intVal(payload, "jangkaWaktuBulan"),
            stringVal(payload, "amorMulai"),
            longVal(payload, "coaPair1DebetId"),
            longVal(payload, "coaPair1KreditId"),
            longVal(payload, "coaPair2DebetId"),
            longVal(payload, "coaPair2KreditId"));
    return new ArrayList<>(
        jurnalPreviewHelper.fromPair(
            plan.coaPair1DebetId(),
            plan.coaPair1KreditId(),
            plan.nominal(),
            KET_SISTEM_PAIR1,
            plan.keterangan(),
            JournalEventTypes.TRANSAKSI_BDD,
            "BDD",
            false,
            previewHomeCabang(req.getUserPengajuId())));
  }

  @Transactional(readOnly = true)
  public boolean needsOtorisasi(Long tellerUserId, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(tellerUserId);
    BigDecimal limit = lim.limitBdd();
    if (limit == null) {
      return true;
    }
    return nominal.compareTo(limit) > 0;
  }

  private TransaksiBddResponse activatePosted(
      Long userTransaksiId, AmorValidatedPlan plan, Long otorisasiRequestId) {
    LocalDate tanggalSet = systemDateService.current();
    List<AmorScheduleLine> lines =
        AmorFlatScheduleGenerator.generate(
            plan.nominal(), plan.jangkaWaktuBulan(), plan.amorMulai(), tanggalSet);

    TransaksiBdd row = new TransaksiBdd();
    row.setUserTransaksiId(userTransaksiId);
    row.setKeterangan(plan.keterangan());
    row.setNominal(plan.nominal());
    row.setJangkaWaktuBulan(plan.jangkaWaktuBulan());
    row.setAmorMulai(plan.amorMulai().name());
    row.setTanggalSet(tanggalSet);
    row.setStatus(TransaksiAmorStatuses.AKTIF);
    row.setCoaPair1DebetId(plan.coaPair1DebetId());
    row.setCoaPair1KreditId(plan.coaPair1KreditId());
    row.setCoaPair2DebetId(plan.coaPair2DebetId());
    row.setCoaPair2KreditId(plan.coaPair2KreditId());
    row.setMasterParentCoaId(plan.masterParentCoaId());
    row.setOtorisasiRequestId(otorisasiRequestId);
    TransaksiBdd saved = bddRepository.save(row);

    for (AmorScheduleLine line : lines) {
      TransaksiBddAmorLine amor = new TransaksiBddAmorLine();
      amor.setTransaksiBddId(saved.getId());
      amor.setNoBulan(line.noBulan());
      amor.setTglJatuhTempo(line.tglJatuhTempo());
      amor.setNominal(line.nominal());
      amor.setStatus(AmorLineStatuses.PENDING);
      amorLineRepository.save(amor);
    }

    String homeCabang = resolveHomeCabangByUserId(userTransaksiId);
    JournalEntry entry =
        jurnalService.postPair(
            tanggalSet,
            JournalEventTypes.TRANSAKSI_BDD,
            KET_SISTEM_PAIR1,
            plan.keterangan(),
            plan.coaPair1DebetId(),
            plan.coaPair1KreditId(),
            plan.nominal(),
            JournalEventTypes.SRC_TRANSAKSI_BDD,
            saved.getId(),
            null,
            null,
            userTransaksiId,
            authorizedByResolver.resolveAuthorizedByUserId(otorisasiRequestId),
            false,
            homeCabang);
    if (entry == null || entry.getId() == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Gagal posting jurnal Pair 1 BDD.");
    }

    saved.setPair1JournalEntryId(entry.getId());
    saved.touchUpdatedAt();
    saved = bddRepository.save(saved);
    return toResponse(saved);
  }

  private void gateSaldoPair1(Long userId, AmorValidatedPlan plan) {
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        userId, plan.coaPair1DebetId(), plan.nominal(), BigDecimal.ZERO);
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        userId, plan.coaPair1KreditId(), BigDecimal.ZERO, plan.nominal());
  }

  /** Tag yang sama dengan posting Pair 1, tanpa gate assert — preview tetap tampil. */
  private String previewHomeCabang(Long userId) {
    if (userId == null) {
      return null;
    }
    UserAccount poster = userAccountRepository.findById(userId).orElse(null);
    if (poster == null) {
      return null;
    }
    String home = cabangTrxJurnalService.resolveHomePoster(poster);
    return home == null || home.isBlank() ? null : home.trim();
  }

  private String resolveHomeCabang(UserAccount poster) {
    String home = cabangTrxJurnalService.resolveHomePoster(poster);
    cabangTrxJurnalService.assertCabangSiapUntukTag(home);
    return home;
  }

  private String resolveHomeCabangByUserId(Long userTransaksiId) {
    UserAccount poster =
        userTransaksiId == null
            ? null
            : userAccountRepository.findById(userTransaksiId).orElse(null);
    return resolveHomeCabang(poster);
  }

  private OtorisasiRequest createRequest(
      String status,
      String jalur,
      UserAccount pengaju,
      UserAccount assignee,
      AmorValidatedPlan plan,
      Instant decidedAt) {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_TRANSAKSI);
    req.setStatus(status);
    req.setJalur(jalur);
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(buildSnapshotRingkas(pengaju, assignee, plan));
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
      UserAccount pengaju, UserAccount assignee, AmorValidatedPlan plan) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.OTOR_TRANSAKSI);
    map.put("limitJenis", LimitJenisCodes.BDD);
    map.put("transaksiJenisLabel", "BDD");
    map.put("keterangan", plan.keterangan());
    map.put("nominal", plan.nominal());
    map.put("jangkaWaktuBulan", plan.jangkaWaktuBulan());
    map.put("amorMulai", plan.amorMulai().name());
    map.put(
        "amorMulaiLabel",
        plan.amorMulai() == AmorMulaiMode.AKHIR_BULAN_INI
            ? "Akhir bulan ini"
            : "Akhir bulan berikutnya");
    map.put("modeAmor", AmorFlatTransaksiSupport.MODE_AMOR_FLAT);
    map.put("coaPair1DebetId", plan.coaPair1DebetId());
    map.put("coaPair1KreditId", plan.coaPair1KreditId());
    map.put("coaPair2DebetId", plan.coaPair2DebetId());
    map.put("coaPair2KreditId", plan.coaPair2KreditId());
    map.put("masterParentCoaId", plan.masterParentCoaId());
    map.put("tanggalSistem", plan.tanggalSet().toString());
    if (!plan.jadwal().isEmpty()) {
      AmorScheduleLine first = plan.jadwal().get(0);
      AmorScheduleLine last = plan.jadwal().get(plan.jadwal().size() - 1);
      map.put("jtPertama", first.tglJatuhTempo().toString());
      map.put("jtTerakhir", last.tglJatuhTempo().toString());
      map.put("totalJadwal", AmorFlatScheduleGenerator.sumNominal(plan.jadwal()));
    }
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
      return "{\"limitJenis\":\"BDD\"}";
    }
  }

  private Map<String, Object> parseSnapshot(String json) {
    if (json == null || json.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot BDD kosong; tidak bisa Setuju.");
    }
    try {
      return objectMapper.readValue(json, new TypeReference<>() {});
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot BDD tidak valid.");
    }
  }

  private static String stringVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static BigDecimal decimalVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot BDD tidak punya " + key + ".");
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
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot BDD tidak punya " + key + ".");
    }
    if (v instanceof Number n) {
      return n.longValue();
    }
    return Long.parseLong(String.valueOf(v));
  }

  private static Integer intVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot BDD tidak punya " + key + ".");
    }
    if (v instanceof Number n) {
      return n.intValue();
    }
    return Integer.parseInt(String.valueOf(v));
  }

  private UserAccount requireKandidatAssignee(Long assigneeUserId, BigDecimal nominal) {
    if (!kandidatService.isKandidatDenganLimit(
        assigneeUserId, HakOtorisasiCodes.OTOR_TRANSAKSI, nominal, LimitJenisCodes.BDD)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi transaksi dengan limit BDD mencukupi.");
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

  private TransaksiBddResponse toResponse(TransaksiBdd e) {
    return new TransaksiBddResponse(
        e.getId(),
        e.getKeterangan(),
        e.getNominal(),
        e.getJangkaWaktuBulan(),
        e.getAmorMulai(),
        e.getTanggalSet(),
        e.getStatus(),
        e.getCoaPair1DebetId(),
        e.getCoaPair1KreditId(),
        e.getCoaPair2DebetId(),
        e.getCoaPair2KreditId(),
        e.getPair1JournalEntryId(),
        e.getCreatedAt());
  }

  /**
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan BDD yang sudah AKTIF.
   */
  private PrintValidasiHeader resolvePrintValidasi(Long bddId) {
    if (printValidasiService == null || bddId == null) {
      return null;
    }
    try {
      return printValidasiService.resolveBddPosted(bddId);
    } catch (RuntimeException ex) {
      return null;
    }
  }
}
