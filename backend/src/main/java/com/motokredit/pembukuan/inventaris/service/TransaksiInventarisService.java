package com.motokredit.pembukuan.inventaris.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.access.LimitJenisCodes;
import com.motokredit.access.service.HakLimitService;
import com.motokredit.access.web.dto.UserLimitsDto;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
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
import com.motokredit.otorisasi.web.dto.OtorisasiRequestResponse;
import com.motokredit.pembukuan.amor.AmorFlatScheduleGenerator;
import com.motokredit.pembukuan.amor.AmorLineStatuses;
import com.motokredit.pembukuan.amor.AmorMulaiMode;
import com.motokredit.pembukuan.amor.AmorScheduleLine;
import com.motokredit.pembukuan.amor.AmorValidatedPlan;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.amor.service.AmorFlatTransaksiSupport;
import com.motokredit.pembukuan.amor.web.dto.AmorFlatPreviewResponse;
import com.motokredit.pembukuan.inventaris.domain.InventarisJenis;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventarisAmorLine;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisAmorLineRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisRepository;
import com.motokredit.pembukuan.inventaris.web.dto.CreateInventarisRequest;
import com.motokredit.pembukuan.inventaris.web.dto.InventarisMutationResponse;
import com.motokredit.pembukuan.inventaris.web.dto.InventarisPreviewRequest;
import com.motokredit.pembukuan.inventaris.web.dto.TransaksiInventarisResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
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
 * Transaksi Inventaris — create/otorisasi + Pair 1 jurnal + nomor INV. Pair 2 via EOD (phase
 * berikutnya).
 */
@Service
public class TransaksiInventarisService {

  private static final String KET_SISTEM_PAIR1 = "Inventaris Pair 1";

  private final AmorFlatTransaksiSupport amorSupport;
  private final TransaksiInventarisRepository inventarisRepository;
  private final TransaksiInventarisAmorLineRepository amorLineRepository;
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

  @PersistenceContext private EntityManager entityManager;

  public TransaksiInventarisService(
      AmorFlatTransaksiSupport amorSupport,
      TransaksiInventarisRepository inventarisRepository,
      TransaksiInventarisAmorLineRepository amorLineRepository,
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
      OtorisasiAuthorizedByResolver authorizedByResolver) {
    this.amorSupport = amorSupport;
    this.inventarisRepository = inventarisRepository;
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
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listPair1DebetOptions(String jenisRaw) {
    InventarisJenis jenis = InventarisJenis.fromCode(jenisRaw);
    return amorSupport.listPair1DebetOptions(jenis.toMasterJenis());
  }

  @Transactional(readOnly = true)
  public List<CoaNodeResponse> listFreeLeafOptions() {
    return amorSupport.listFreeLeafOptions();
  }

  @Transactional(readOnly = true)
  public AmorFlatPreviewResponse preview(InventarisPreviewRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request preview wajib diisi.");
    }
    InventarisJenis jenis = InventarisJenis.fromCode(request.jenis());
    return amorSupport.preview(
        jenis.toMasterJenis(),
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
  public InventarisMutationResponse create(UserAccount teller, CreateInventarisRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request Inventaris wajib diisi.");
    }
    InventarisJenis jenis = InventarisJenis.fromCode(request.jenis());
    AmorValidatedPlan plan =
        amorSupport.validateAndPlan(
            jenis.toMasterJenis(),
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
      TransaksiInventarisResponse saved =
          activatePosted(teller.getId(), jenis, plan, null);
      return InventarisMutationResponse.aktif(
          "Inventaris berhasil dicatat. Nomor: " + saved.nomorInventaris() + ".", saved);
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
              jenis,
              plan,
              null);
      return InventarisMutationResponse.menunggu(
          "Permintaan otorisasi Inventaris berhasil dikirim.", toRequestResponse(saved));
    }

    verifyAssigneePassword(assignee, request.password());
    Instant now = Instant.now();
    OtorisasiRequest otor =
        createRequest(
            OtorisasiRequestStatus.DISETUJUI,
            OtorisasiJalur.MEJA,
            teller,
            assignee,
            jenis,
            plan,
            now);
    writeSnapshot(otor, OtorisasiKeputusan.SETUJU, teller.getId(), assignee.getId(), null);

    TransaksiInventarisResponse saved =
        activatePosted(teller.getId(), jenis, plan, otor.getId());
    return InventarisMutationResponse.aktif(
        "Otorisasi langsung berhasil (Setuju). Inventaris AKTIF. Nomor: "
            + saved.nomorInventaris()
            + ".",
        saved);
  }

  @Transactional
  public TransaksiInventarisResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    InventarisJenis jenis = InventarisJenis.fromCode(stringVal(payload, "inventarisJenis"));
    AmorValidatedPlan plan =
        amorSupport.validateAndPlan(
            jenis.toMasterJenis(),
            stringVal(payload, "keterangan"),
            decimalVal(payload, "nominal"),
            intVal(payload, "jangkaWaktuBulan"),
            stringVal(payload, "amorMulai"),
            longVal(payload, "coaPair1DebetId"),
            longVal(payload, "coaPair1KreditId"),
            longVal(payload, "coaPair2DebetId"),
            longVal(payload, "coaPair2KreditId"));
    gateSaldoPair1(req.getUserPengajuId(), plan);
    return activatePosted(req.getUserPengajuId(), jenis, plan, req.getId());
  }

  /** Dry-run jurnal Pair 1 dari snapshot otor — tanpa POST/GL. */
  @Transactional(readOnly = true)
  public List<JurnalPreviewHelper.PreviewLine> previewJurnalFromOtor(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    InventarisJenis jenis = InventarisJenis.fromCode(stringVal(payload, "inventarisJenis"));
    AmorValidatedPlan plan =
        amorSupport.validateAndPlan(
            jenis.toMasterJenis(),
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
            JournalEventTypes.TRANSAKSI_INVENTARIS,
            "INVENTARIS",
            false));
  }

  @Transactional(readOnly = true)
  public boolean needsOtorisasi(Long tellerUserId, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(tellerUserId);
    BigDecimal limit = lim.limitInventaris();
    if (limit == null) {
      return true;
    }
    return nominal.compareTo(limit) > 0;
  }

  private TransaksiInventarisResponse activatePosted(
      Long userTransaksiId,
      InventarisJenis jenis,
      AmorValidatedPlan plan,
      Long otorisasiRequestId) {
    LocalDate tanggalSet = systemDateService.current();
    List<AmorScheduleLine> lines =
        AmorFlatScheduleGenerator.generate(
            plan.nominal(),
            plan.jangkaWaktuBulan(),
            plan.amorMulai(),
            tanggalSet,
            true);

    TransaksiInventaris row = new TransaksiInventaris();
    row.setJenis(jenis.name());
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
    TransaksiInventaris saved = inventarisRepository.save(row);

    for (AmorScheduleLine line : lines) {
      TransaksiInventarisAmorLine amor = new TransaksiInventarisAmorLine();
      amor.setTransaksiInventarisId(saved.getId());
      amor.setNoBulan(line.noBulan());
      amor.setTglJatuhTempo(line.tglJatuhTempo());
      amor.setNominal(line.nominal());
      amor.setStatus(AmorLineStatuses.PENDING);
      amorLineRepository.save(amor);
    }

    JournalEntry entry =
        jurnalService.postPair(
            tanggalSet,
            JournalEventTypes.TRANSAKSI_INVENTARIS,
            KET_SISTEM_PAIR1,
            plan.keterangan(),
            plan.coaPair1DebetId(),
            plan.coaPair1KreditId(),
            plan.nominal(),
            JournalEventTypes.SRC_TRANSAKSI_INVENTARIS,
            saved.getId(),
            null,
            null,
            userTransaksiId,
            authorizedByResolver.resolveAuthorizedByUserId(otorisasiRequestId),
            false);
    if (entry == null || entry.getId() == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Gagal posting jurnal Pair 1 Inventaris.");
    }

    saved.setPair1JournalEntryId(entry.getId());
    saved.setNomorInventaris(nextNomorInventaris());
    saved.touchUpdatedAt();
    saved = inventarisRepository.save(saved);
    return toResponse(saved);
  }

  private String nextNomorInventaris() {
    Number next =
        (Number)
            entityManager
                .createNativeQuery(
                    "UPDATE inventaris_nomor_seq SET next_value = next_value + 1 WHERE id = 1"
                        + " RETURNING next_value - 1")
                .getSingleResult();
    long value = next.longValue();
    if (value < 1 || value > 99999) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Sequence nomor Inventaris habis / tidak valid.");
    }
    return String.format("INV%05d", value);
  }

  private void gateSaldoPair1(Long userId, AmorValidatedPlan plan) {
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        userId, plan.coaPair1DebetId(), plan.nominal(), BigDecimal.ZERO);
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        userId, plan.coaPair1KreditId(), BigDecimal.ZERO, plan.nominal());
  }

  private OtorisasiRequest createRequest(
      String status,
      String jalur,
      UserAccount pengaju,
      UserAccount assignee,
      InventarisJenis jenis,
      AmorValidatedPlan plan,
      Instant decidedAt) {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_TRANSAKSI);
    req.setStatus(status);
    req.setJalur(jalur);
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(buildSnapshotRingkas(pengaju, assignee, jenis, plan));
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
      InventarisJenis jenis,
      AmorValidatedPlan plan) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.OTOR_TRANSAKSI);
    map.put("limitJenis", LimitJenisCodes.INVENTARIS);
    map.put("inventarisJenis", jenis.name());
    map.put(
        "inventarisJenisLabel",
        jenis == InventarisJenis.BERWUJUD ? "Berwujud" : "Tidak Berwujud");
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
      return "{\"limitJenis\":\"INVENTARIS\"}";
    }
  }

  private Map<String, Object> parseSnapshot(String json) {
    if (json == null || json.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Inventaris kosong; tidak bisa Setuju.");
    }
    try {
      return objectMapper.readValue(json, new TypeReference<>() {});
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Inventaris tidak valid.");
    }
  }

  private static String stringVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static BigDecimal decimalVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Inventaris tidak punya " + key + ".");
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
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Inventaris tidak punya " + key + ".");
    }
    if (v instanceof Number n) {
      return n.longValue();
    }
    return Long.parseLong(String.valueOf(v));
  }

  private static Integer intVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot Inventaris tidak punya " + key + ".");
    }
    if (v instanceof Number n) {
      return n.intValue();
    }
    return Integer.parseInt(String.valueOf(v));
  }

  private UserAccount requireKandidatAssignee(Long assigneeUserId, BigDecimal nominal) {
    if (!kandidatService.isKandidatDenganLimit(
        assigneeUserId, HakOtorisasiCodes.OTOR_TRANSAKSI, nominal, LimitJenisCodes.INVENTARIS)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi transaksi dengan limit Inventaris mencukupi.");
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
        r.getDecidedAt());
  }

  private TransaksiInventarisResponse toResponse(TransaksiInventaris e) {
    return new TransaksiInventarisResponse(
        e.getId(),
        e.getNomorInventaris(),
        e.getJenis(),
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
}
