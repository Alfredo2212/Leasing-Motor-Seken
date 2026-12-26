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
import com.motokredit.accounting.service.JurnalKeteranganHelper;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.domain.Debitur;
import com.motokredit.debitur.repo.DebiturRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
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
import com.motokredit.transaksi.domain.TransaksiTransfer;
import com.motokredit.transaksi.domain.TransaksiTxnCodes;
import com.motokredit.transaksi.repo.TransaksiTransferRepository;
import com.motokredit.transaksi.web.dto.CreateTransaksiPemindahbukuanRequest;
import com.motokredit.transaksi.web.dto.TransaksiPemindahbukuanMutationResponse;
import com.motokredit.transaksi.web.dto.TransaksiRekeningLookupResponse;
import com.motokredit.transaksi.web.dto.TransaksiTransferResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import com.motokredit.auth.password.PasswordAuthGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pemindahbukuan saldo titipan antar rekening ACTIVE. Gate: Titipan Nasabah global.
 * PHASE 13.3 — tag sumber×tujuan saja (home teller tidak menambah tag) via {@link
 * CabangTrxJurnalService}.
 */
@Service
public class TransaksiPemindahbukuanService {

  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final DebiturRepository debiturRepository;
  private final TransaksiTransferRepository transferRepository;
  private final MasterTransaksiService masterTransaksiService;
  private final HakLimitService hakLimitService;
  private final OtorisasiKandidatService kandidatService;
  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final UserAccountRepository userAccountRepository;
  private final PasswordAuthGuard passwordAuthGuard;
  private final ObjectMapper objectMapper;
  private final SystemDateService systemDateService;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final JurnalPreviewHelper jurnalPreviewHelper;
  private final JurnalKeteranganHelper jurnalKeteranganHelper;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final PrintValidasiService printValidasiService;

  public TransaksiPemindahbukuanService(
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      DebiturRepository debiturRepository,
      TransaksiTransferRepository transferRepository,
      MasterTransaksiService masterTransaksiService,
      HakLimitService hakLimitService,
      OtorisasiKandidatService kandidatService,
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      UserAccountRepository userAccountRepository,
      PasswordAuthGuard passwordAuthGuard,
      ObjectMapper objectMapper,
      SystemDateService systemDateService,
      CabangTrxJurnalService cabangTrxJurnalService,
      JurnalPreviewHelper jurnalPreviewHelper,
      JurnalKeteranganHelper jurnalKeteranganHelper,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      PrintValidasiService printValidasiService) {
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.debiturRepository = debiturRepository;
    this.transferRepository = transferRepository;
    this.masterTransaksiService = masterTransaksiService;
    this.hakLimitService = hakLimitService;
    this.kandidatService = kandidatService;
    this.requestRepository = requestRepository;
    this.snapshotRepository = snapshotRepository;
    this.userAccountRepository = userAccountRepository;
    this.passwordAuthGuard = passwordAuthGuard;
    this.objectMapper = objectMapper;
    this.systemDateService = systemDateService;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.jurnalPreviewHelper = jurnalPreviewHelper;
    this.jurnalKeteranganHelper = jurnalKeteranganHelper;
    this.authorizedByResolver = authorizedByResolver;
    this.printValidasiService = printValidasiService;
  }

  @Transactional(readOnly = true)
  public TransaksiRekeningLookupResponse lookupByNorek(String norek) {
    LoanContract loan = requireByNorekForTitipanKeluar(norek);
    ContractBalance balance = requireBalance(loan.getId());
    Debitur d = debiturRepository.findById(loan.getDebtorId()).orElse(null);
    return new TransaksiRekeningLookupResponse(
        loan.getId(),
        loan.getNomorRekeningKredit(),
        loan.getNomorKontrak(),
        loan.getNoReferensiInternal(),
        loan.getStatus(),
        loan.getDebtorId(),
        d == null ? null : d.getCif(),
        d == null ? null : d.getNamaLengkap(),
        balance.getSaldoTitipan(),
        systemDate());
  }

  @Transactional(readOnly = true)
  public List<TransaksiTransferResponse> listByLoan(Long loanContractId) {
    requireBalance(loanContractId);
    return transferRepository.findByLoanInvolvedOrderByCreatedAtDesc(loanContractId).stream()
        .map(this::toResponseFresh)
        .toList();
  }

  @Transactional
  public TransaksiPemindahbukuanMutationResponse create(
      UserAccount teller, CreateTransaksiPemindahbukuanRequest request) {
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request pemindahbukuan wajib diisi.");
    }

    String keterangan = request.keterangan() == null ? "" : request.keterangan().trim();
    if (keterangan.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Keterangan wajib diisi.");
    }

    BigDecimal nominal = normalizeNominal(request.nominal());
    LoanContract sumber = requireByNorekForTitipanKeluar(request.nomorRekeningSumber());
    LoanContract tujuan = requireByNorekForTitipanMasuk(request.nomorRekeningTujuan());
    if (sumber.getId().equals(tujuan.getId())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Rekening sumber dan tujuan harus berbeda.");
    }
    // PHASE 13.3 — gate cabang sumber × tujuan (home teller tidak menambah tag)
    cabangTrxJurnalService.assertCabangSiapUntukTag(
        cabangTrxJurnalService.resolveKodeCabangNorek(sumber),
        cabangTrxJurnalService.resolveKodeCabangNorek(tujuan));

    Long coaTitipanId = masterTransaksiService.requireTitipanNasabahCoaId();
    requireSaldoCukup(sumber.getId(), nominal);

    if (!needsOtorisasi(teller.getId(), nominal)) {
      TransaksiTransferResponse transfer =
          postPosted(teller.getId(), sumber, tujuan, nominal, keterangan, coaTitipanId, null);
      return TransaksiPemindahbukuanMutationResponse.posted(
          "Pemindahbukuan berhasil. Saldo titipan diperbarui.",
          transfer,
          resolvePrintValidasi(transfer));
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
              sumber,
              tujuan,
              teller,
              assignee,
              nominal,
              keterangan,
              null);
      return TransaksiPemindahbukuanMutationResponse.menunggu(
          "Permintaan otorisasi pemindahbukuan berhasil dikirim. Saldo belum berubah.",
          toRequestResponse(saved));
    }

    verifyAssigneePassword(assignee, request.password());
    Instant now = Instant.now();
    OtorisasiRequest saved =
        createRequest(
            OtorisasiRequestStatus.DISETUJUI,
            OtorisasiJalur.MEJA,
            sumber,
            tujuan,
            teller,
            assignee,
            nominal,
            keterangan,
            now);
    writeSnapshot(saved, OtorisasiKeputusan.SETUJU, teller.getId(), assignee.getId(), null);

    TransaksiTransferResponse transfer =
        postPosted(teller.getId(), sumber, tujuan, nominal, keterangan, coaTitipanId, saved.getId());
    return TransaksiPemindahbukuanMutationResponse.posted(
        "Otorisasi langsung berhasil (Setuju). Pemindahbukuan POSTED; saldo titipan diperbarui.",
        transfer,
        resolvePrintValidasi(transfer));
  }

  @Transactional
  public TransaksiTransferResponse applyOtorSetuju(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    String norekSumber = stringVal(payload, "nomorRekeningSumber");
    String norekTujuan = stringVal(payload, "nomorRekeningTujuan");
    BigDecimal nominal = decimalVal(payload, "nominal");
    String keterangan = stringVal(payload, "keterangan");
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Snapshot pemindahbukuan tidak punya keterangan.");
    }

    Long pengajuId = req.getUserPengajuId();
    LoanContract sumber = requireByNorekForTitipanKeluar(norekSumber);
    LoanContract tujuan = requireByNorekForTitipanMasuk(norekTujuan);
    if (sumber.getId().equals(tujuan.getId())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Snapshot pemindahbukuan: rekening sumber dan tujuan sama.");
    }

    BigDecimal nom = normalizeNominal(nominal);
    requireSaldoCukup(sumber.getId(), nom);
    Long coaTitipanId = masterTransaksiService.requireTitipanNasabahCoaId();

    return postPosted(
        pengajuId, sumber, tujuan, nom, keterangan.trim(), coaTitipanId, req.getId());
  }

  /** Dry-run jurnal pemindahbukuan — Dr/Cr COA titipan sama (allowSameCoa). */
  @Transactional(readOnly = true)
  public List<JurnalPreviewHelper.PreviewLine> previewJurnalFromOtor(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_TRANSAKSI.equals(req.getJenis())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request bukan otorisasi transaksi.");
    }
    Map<String, Object> payload = parseSnapshot(req.getSnapshotRingkas());
    String norekSumber = stringVal(payload, "nomorRekeningSumber");
    String norekTujuan = stringVal(payload, "nomorRekeningTujuan");
    BigDecimal nominal = decimalVal(payload, "nominal");
    String keterangan = stringVal(payload, "keterangan");
    if (keterangan == null || keterangan.isBlank()) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Snapshot pemindahbukuan tidak punya keterangan.");
    }
    LoanContract sumber = requireByNorekForTitipanKeluar(norekSumber);
    LoanContract tujuan = requireByNorekForTitipanMasuk(norekTujuan);
    if (sumber.getId().equals(tujuan.getId())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Snapshot pemindahbukuan: rekening sumber dan tujuan sama.");
    }
    Long coaTitipanId = masterTransaksiService.requireTitipanNasabahCoaId();
    String sumberCabang = cabangTrxJurnalService.resolveKodeCabangNorek(sumber);
    String tujuanCabang = cabangTrxJurnalService.resolveKodeCabangNorek(tujuan);
    return new ArrayList<>(
        jurnalPreviewHelper.fromMulti(
            cabangTrxJurnalService.buildPemindahbukuanLines(
                sumberCabang,
                tujuanCabang,
                coaTitipanId,
                normalizeNominal(nominal),
                keteranganSistemPemindahbukuan(sumber, tujuan),
                keterangan.trim()),
            JournalEventTypes.TRANSAKSI_TRANSFER,
            "PEMINDAHBUKUAN"));
  }

  @Transactional(readOnly = true)
  public boolean needsOtorisasi(Long tellerUserId, BigDecimal nominal) {
    UserLimitsDto lim = hakLimitService.resolveLimits(tellerUserId);
    BigDecimal limit = lim.limitPemindahbukuan();
    if (limit == null) {
      return true;
    }
    return nominal.compareTo(limit) > 0;
  }

  private TransaksiTransferResponse postPosted(
      Long userTransaksiId,
      LoanContract sumber,
      LoanContract tujuan,
      BigDecimal nominal,
      String keterangan,
      Long coaTitipanId,
      Long otorisasiRequestId) {
    ContractBalance balSumber = requireBalance(sumber.getId());
    ContractBalance balTujuan = requireBalance(tujuan.getId());
    requireSaldoCukup(balSumber, nominal);

    balSumber.setSaldoTitipan(balSumber.getSaldoTitipan().subtract(nominal));
    balSumber.touchUpdatedAt();
    balTujuan.setSaldoTitipan(balTujuan.getSaldoTitipan().add(nominal));
    balTujuan.touchUpdatedAt();
    balanceRepository.save(balSumber);
    balanceRepository.save(balTujuan);

    TransaksiTransfer transfer = new TransaksiTransfer();
    transfer.setLoanContractIdSumber(sumber.getId());
    transfer.setLoanContractIdTujuan(tujuan.getId());
    transfer.setUserTransaksiId(userTransaksiId);
    transfer.setNomorRekeningSumber(sumber.getNomorRekeningKredit());
    transfer.setNomorRekeningTujuan(tujuan.getNomorRekeningKredit());
    transfer.setNominal(nominal);
    transfer.setKeterangan(keterangan);
    transfer.setTanggalTransfer(systemDate());
    transfer.setStatus(TransaksiTransfer.STATUS_POSTED);
    transfer.setCoaTitipanId(coaTitipanId);
    transfer.setOtorisasiRequestId(otorisasiRequestId);
    TransaksiTransfer saved = transferRepository.save(transfer);

    String txnCode = TransaksiTxnCodes.PEMINDAHBUKUAN;
    saved.setTxnCode(txnCode);
    saved.setKodeTransaksi(
        TransaksiTxnKodeHelper.assignUnique(
            txnCode, saved.getCreatedAt(), saved.getId(), transferRepository::existsByKodeTransaksi));
    saved = transferRepository.save(saved);

    String sumberCabang = cabangTrxJurnalService.resolveKodeCabangNorek(sumber);
    String tujuanCabang = cabangTrxJurnalService.resolveKodeCabangNorek(tujuan);
    cabangTrxJurnalService.postPemindahbukuan(
        systemDate(),
        JournalEventTypes.TRANSAKSI_TRANSFER,
        keteranganSistemPemindahbukuan(sumber, tujuan),
        keterangan,
        sumberCabang,
        tujuanCabang,
        coaTitipanId,
        nominal,
        JournalEventTypes.SRC_TRANSAKSI_TRANSFER,
        saved.getId(),
        sumber.getId(),
        userTransaksiId,
        authorizedByResolver.resolveAuthorizedByUserId(otorisasiRequestId));

    return toResponse(saved, balSumber.getSaldoTitipan(), balTujuan.getSaldoTitipan());
  }

  private String keteranganSistemPemindahbukuan(LoanContract sumber, LoanContract tujuan) {
    return TransaksiTxnCodes.labelOf(TransaksiTxnCodes.PEMINDAHBUKUAN)
        + " "
        + jurnalKeteranganHelper.kreditAnDebitur(sumber)
        + " → "
        + jurnalKeteranganHelper.anDebitur(tujuan);
  }

  private void requireSaldoCukup(Long loanContractId, BigDecimal nominal) {
    requireSaldoCukup(requireBalance(loanContractId), nominal);
  }

  private void requireSaldoCukup(ContractBalance balance, BigDecimal nominal) {
    if (balance.getSaldoTitipan().compareTo(nominal) < 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Saldo titipan sumber tidak mencukupi. Saldo: "
              + balance.getSaldoTitipan().toPlainString()
              + ", nominal: "
              + nominal.toPlainString()
              + ".");
    }
  }

  private OtorisasiRequest createRequest(
      String status,
      String jalur,
      LoanContract sumber,
      LoanContract tujuan,
      UserAccount pengaju,
      UserAccount assignee,
      BigDecimal nominal,
      String keterangan,
      Instant decidedAt) {
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_TRANSAKSI);
    req.setStatus(status);
    req.setJalur(jalur);
    req.setLoanContractId(sumber.getId());
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(
        buildSnapshotRingkas(sumber, tujuan, pengaju, assignee, nominal, keterangan));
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
      LoanContract sumber,
      LoanContract tujuan,
      UserAccount pengaju,
      UserAccount assignee,
      BigDecimal nominal,
      String keterangan) {
    Map<String, Object> map = new LinkedHashMap<>();
    map.put("jenis", HakOtorisasiCodes.OTOR_TRANSAKSI);
    map.put("limitJenis", LimitJenisCodes.PEMINDAHBUKUAN);
    map.put("loanContractIdSumber", sumber.getId());
    map.put("loanContractIdTujuan", tujuan.getId());
    map.put("nomorRekeningSumber", sumber.getNomorRekeningKredit());
    map.put("nomorRekeningTujuan", tujuan.getNomorRekeningKredit());
    map.put("noReferensiInternalSumber", sumber.getNoReferensiInternal());
    map.put("noReferensiInternalTujuan", tujuan.getNoReferensiInternal());
    map.put("nomorKontrakSumber", sumber.getNomorKontrak());
    map.put("nomorKontrakTujuan", tujuan.getNomorKontrak());
    map.put("nominal", nominal);
    map.put("keterangan", keterangan);
    map.put("tanggalSistem", systemDate().toString());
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
      return "{\"loanContractIdSumber\":"
          + sumber.getId()
          + ",\"limitJenis\":\"PEMINDAHBUKUAN\"}";
    }
  }

  private Map<String, Object> parseSnapshot(String json) {
    if (json == null || json.isBlank()) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Snapshot pemindahbukuan kosong; tidak bisa Setuju.");
    }
    try {
      return objectMapper.readValue(json, new TypeReference<>() {});
    } catch (JsonProcessingException e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot pemindahbukuan tidak valid.");
    }
  }

  private static String stringVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    return v == null ? null : String.valueOf(v);
  }

  private static BigDecimal decimalVal(Map<String, Object> map, String key) {
    Object v = map.get(key);
    if (v == null) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Snapshot pemindahbukuan tidak punya " + key + ".");
    }
    if (v instanceof BigDecimal bd) {
      return bd;
    }
    if (v instanceof Number n) {
      return BigDecimal.valueOf(n.doubleValue());
    }
    return new BigDecimal(String.valueOf(v));
  }

  private UserAccount requireKandidatAssignee(Long assigneeUserId, BigDecimal nominal) {
    if (!kandidatService.isKandidatDenganLimit(
        assigneeUserId,
        HakOtorisasiCodes.OTOR_TRANSAKSI,
        nominal,
        LimitJenisCodes.PEMINDAHBUKUAN)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "User bukan kandidat otorisasi transaksi dengan limit pemindahbukuan mencukupi.");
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

  private LoanContract loadLoanByNorek(String norekRaw) {
    if (norekRaw == null || norekRaw.isBlank()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
    String norek = norekRaw.trim();
    return loanContractRepository
        .findByNomorRekeningKredit(norek)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.NOT_FOUND,
                    "Nomor rekening kredit tidak ditemukan atau belum aktif."));
  }

  private LoanContract requireByNorekForTitipanKeluar(String norekRaw) {
    LoanContract loan = loadLoanByNorek(norekRaw);
    com.motokredit.loan.policy.LoanTitipanPolicy.assertTitipanKeluarDiizinkan(loan);
    return loan;
  }

  private LoanContract requireByNorekForTitipanMasuk(String norekRaw) {
    LoanContract loan = loadLoanByNorek(norekRaw);
    com.motokredit.loan.policy.LoanTitipanPolicy.assertUangMasukTitipanDiizinkan(loan);
    if (!LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Nomor rekening kredit tidak ditemukan atau belum aktif.");
    }
    if (loan.getNomorRekeningKredit() == null || loan.getNomorRekeningKredit().isBlank()) {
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

  private TransaksiTransferResponse toResponseFresh(TransaksiTransfer t) {
    BigDecimal saldoSumber =
        balanceRepository
            .findById(t.getLoanContractIdSumber())
            .map(ContractBalance::getSaldoTitipan)
            .orElse(null);
    BigDecimal saldoTujuan =
        balanceRepository
            .findById(t.getLoanContractIdTujuan())
            .map(ContractBalance::getSaldoTitipan)
            .orElse(null);
    return toResponse(t, saldoSumber, saldoTujuan);
  }

  /**
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan pemindahbukuan yang
   * sudah POSTED.
   */
  private PrintValidasiHeader resolvePrintValidasi(TransaksiTransferResponse transfer) {
    if (transfer == null || transfer.id() == null) {
      return null;
    }
    try {
      return printValidasiService.resolvePemindahbukuanPosted(transfer.id());
    } catch (RuntimeException ex) {
      return null;
    }
  }

  private TransaksiTransferResponse toResponse(
      TransaksiTransfer t, BigDecimal saldoSumber, BigDecimal saldoTujuan) {
    return new TransaksiTransferResponse(
        t.getId(),
        t.getLoanContractIdSumber(),
        t.getLoanContractIdTujuan(),
        t.getNomorRekeningSumber(),
        t.getNomorRekeningTujuan(),
        t.getNominal(),
        t.getKeterangan(),
        t.getTanggalTransfer(),
        t.getStatus(),
        t.getCoaTitipanId(),
        saldoSumber,
        saldoTujuan,
        t.getTxnCode(),
        t.getKodeTransaksi(),
        t.getCreatedAt());
  }
}
