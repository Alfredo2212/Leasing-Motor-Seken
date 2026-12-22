package com.motokredit.otorisasi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.motokredit.access.HakOtorisasiCodes;
import com.motokredit.accounting.domain.JournalEntry;
import com.motokredit.accounting.domain.JournalEventTypes;
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.agunan.domain.Agunan;
import com.motokredit.agunan.domain.AgunanFoto;
import com.motokredit.agunan.domain.AgunanStatus;
import com.motokredit.agunan.repo.AgunanFotoRepository;
import com.motokredit.agunan.repo.AgunanRepository;
import com.motokredit.agunan.service.AgunanFileStorageService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.loan.domain.ContractBalance;
import com.motokredit.loan.domain.LoanContract;
import com.motokredit.loan.domain.LoanContractStatus;
import com.motokredit.loan.repo.ContractBalanceRepository;
import com.motokredit.loan.repo.LoanContractRepository;
import com.motokredit.master.transaksi.service.MasterTransaksiService;
import com.motokredit.master.transaksi.web.dto.MasterTransaksiTitipanResponse;
import com.motokredit.otorisasi.domain.OtorisasiJalur;
import com.motokredit.otorisasi.domain.OtorisasiKeputusan;
import com.motokredit.otorisasi.domain.OtorisasiRequest;
import com.motokredit.otorisasi.domain.OtorisasiRequestStatus;
import com.motokredit.otorisasi.domain.OtorisasiSnapshot;
import com.motokredit.otorisasi.repo.OtorisasiRequestRepository;
import com.motokredit.otorisasi.repo.OtorisasiSnapshotRepository;
import com.motokredit.pembukuan.amor.service.AmorFlatTransaksiSupport;
import com.motokredit.pembukuan.persediaan.domain.PersediaanJenis;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaanFoto;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanFotoRepository;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
import com.motokredit.pembukuan.persediaan.service.PersediaanFileStorageService;
import com.motokredit.pembukuan.persediaan.service.PersediaanJejakService;
import com.motokredit.pembukuan.persediaan.service.PersediaanMutasiPoster;
import com.motokredit.pembukuan.persediaan.web.dto.ConvertPersediaanRequest;
import com.motokredit.pembukuan.persediaan.web.dto.UpdatePersediaanRequest;
import com.motokredit.transaksi.service.PersediaanJualMenungguQuery;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Pengkinian Persediaan via {@link HakOtorisasiCodes#OTOR_PERSEDIAAN}. Live tidak berubah sampai
 * Setuju. COA create terkunci. Δ harga → jurnal {@code PERSEDIAAN_ADJUST} ke leaf create yang sama.
 */
@Service
public class OtorisasiPersediaanService {

  private static final String MSG_SUDAH_MENUNGGU =
      "Sudah ada pengkinian / convert Persediaan yang menunggu otorisasi.";
  private static final String MSG_JUAL_MENUNGGU =
      "Unit sedang menunggu jual di Ledger Lokal.";
  private static final String MSG_BUKAN_PERSEDIAAN = "Snapshot bukan pengkinian Persediaan.";
  private static final String SUBJEK = "PERSEDIAAN";
  private static final String SUBJEK_CONVERT = "PERSEDIAAN_CONVERT";
  private static final String SUBJEK_MUTASI = "PERSEDIAAN_MUTASI";
  private static final String KET_ADJUST = "Persediaan — penyesuaian harga";
  private static final String KET_CONVERT = "Persediaan — convert ke Agunan";
  private static final int MAX_FOTO = 12;

  private final OtorisasiRequestRepository requestRepository;
  private final OtorisasiSnapshotRepository snapshotRepository;
  private final TransaksiPersediaanRepository persediaanRepository;
  private final TransaksiPersediaanFotoRepository fotoRepository;
  private final UserAccountRepository userAccountRepository;
  private final PasswordAuthGuard passwordAuthGuard;
  private final OtorisasiKandidatService kandidatService;
  private final ObjectMapper objectMapper;
  private final JurnalService jurnalService;
  private final SystemDateService systemDateService;
  private final MasterTransaksiService masterTransaksiService;
  private final PersediaanFileStorageService fileStorage;
  private final OtorisasiEmailService otorisasiEmailService;
  private final AmorFlatTransaksiSupport amorSupport;
  private final LoanContractRepository loanContractRepository;
  private final ContractBalanceRepository balanceRepository;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final AgunanRepository agunanRepository;
  private final AgunanFotoRepository agunanFotoRepository;
  private final AgunanFileStorageService agunanFileStorage;
  private final PersediaanMutasiPoster persediaanMutasiPoster;
  private final PersediaanJualMenungguQuery persediaanJualMenungguQuery;
  private final PersediaanJejakService persediaanJejakService;

  public OtorisasiPersediaanService(
      OtorisasiRequestRepository requestRepository,
      OtorisasiSnapshotRepository snapshotRepository,
      TransaksiPersediaanRepository persediaanRepository,
      TransaksiPersediaanFotoRepository fotoRepository,
      UserAccountRepository userAccountRepository,
      PasswordAuthGuard passwordAuthGuard,
      OtorisasiKandidatService kandidatService,
      ObjectMapper objectMapper,
      JurnalService jurnalService,
      SystemDateService systemDateService,
      MasterTransaksiService masterTransaksiService,
      PersediaanFileStorageService fileStorage,
      OtorisasiEmailService otorisasiEmailService,
      AmorFlatTransaksiSupport amorSupport,
      LoanContractRepository loanContractRepository,
      ContractBalanceRepository balanceRepository,
      CabangTrxJurnalService cabangTrxJurnalService,
      AgunanRepository agunanRepository,
      AgunanFotoRepository agunanFotoRepository,
      AgunanFileStorageService agunanFileStorage,
      PersediaanMutasiPoster persediaanMutasiPoster,
      PersediaanJualMenungguQuery persediaanJualMenungguQuery,
      PersediaanJejakService persediaanJejakService) {
    this.requestRepository = requestRepository;
    this.snapshotRepository = snapshotRepository;
    this.persediaanRepository = persediaanRepository;
    this.fotoRepository = fotoRepository;
    this.userAccountRepository = userAccountRepository;
    this.passwordAuthGuard = passwordAuthGuard;
    this.kandidatService = kandidatService;
    this.objectMapper = objectMapper;
    this.jurnalService = jurnalService;
    this.systemDateService = systemDateService;
    this.masterTransaksiService = masterTransaksiService;
    this.fileStorage = fileStorage;
    this.otorisasiEmailService = otorisasiEmailService;
    this.amorSupport = amorSupport;
    this.loanContractRepository = loanContractRepository;
    this.balanceRepository = balanceRepository;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.agunanRepository = agunanRepository;
    this.agunanFotoRepository = agunanFotoRepository;
    this.agunanFileStorage = agunanFileStorage;
    this.persediaanMutasiPoster = persediaanMutasiPoster;
    this.persediaanJualMenungguQuery = persediaanJualMenungguQuery;
    this.persediaanJejakService = persediaanJejakService;
  }

  public record AjukanResult(String message, Long otorisasiRequestId) {}

  private record StagedFoto(String path, String originalFilename) {}

  @Transactional(readOnly = true)
  public boolean isMenunggu(Long persediaanId) {
    return persediaanId != null
        && requestRepository.existsByPersediaanIdAndJenisAndStatus(
            persediaanId, HakOtorisasiCodes.OTOR_PERSEDIAAN, OtorisasiRequestStatus.MENUNGGU);
  }

  private void tolakJikaJualLedgerLokalMenunggu(Long persediaanId) {
    if (persediaanJualMenungguQuery.isJualMenunggu(persediaanId, null)) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_JUAL_MENUNGGU);
    }
  }

  public boolean isMutasi(OtorisasiRequest req) {
    if (req == null || req.getSnapshotRingkas() == null || req.getSnapshotRingkas().isBlank()) {
      return false;
    }
    try {
      JsonNode root = objectMapper.readTree(req.getSnapshotRingkas());
      return SUBJEK_MUTASI.equals(text(root, "subjek"));
    } catch (Exception e) {
      return false;
    }
  }

  public boolean isConvert(OtorisasiRequest req) {
    if (req == null || req.getSnapshotRingkas() == null || req.getSnapshotRingkas().isBlank()) {
      return false;
    }
    try {
      JsonNode root = objectMapper.readTree(req.getSnapshotRingkas());
      return SUBJEK_CONVERT.equals(text(root, "subjek"));
    } catch (Exception e) {
      return false;
    }
  }

  /** Caption list Inbox/Pending — label snapshot atau fallback ID. */
  @Transactional(readOnly = true)
  public String listCaption(OtorisasiRequest req) {
    if (req == null) {
      return null;
    }
    try {
      if (req.getSnapshotRingkas() != null && !req.getSnapshotRingkas().isBlank()) {
        JsonNode root = objectMapper.readTree(req.getSnapshotRingkas());
        String label = text(root, "label");
        if (label != null && !label.isBlank()) {
          if (SUBJEK_MUTASI.equals(text(root, "subjek"))) {
            String arah = text(root, "arah");
            return ("JUAL".equalsIgnoreCase(arah) ? "Jual stok: " : "Tambah stok: ") + label;
          }
          return isConvert(req) ? "Convert → Agunan: " + label : label;
        }
        String subjek = text(root, "subjek");
        if (SUBJEK_CONVERT.equals(subjek)) {
          return "Convert Persediaan → Agunan";
        }
      }
    } catch (Exception ignored) {
      // fall through
    }
    if (req.getPersediaanId() != null) {
      return "Persediaan #" + req.getPersediaanId();
    }
    return "Persediaan";
  }

  @Transactional(readOnly = true)
  public boolean isSubjekPersediaan(OtorisasiRequest req) {
    if (req == null || !HakOtorisasiCodes.OTOR_PERSEDIAAN.equals(req.getJenis())) {
      return false;
    }
    if (req.getPersediaanId() != null) {
      return true;
    }
    try {
      JsonNode root = objectMapper.readTree(req.getSnapshotRingkas());
      String subjek = text(root, "subjek");
      return SUBJEK.equals(subjek) || SUBJEK_CONVERT.equals(subjek);
    } catch (Exception e) {
      return false;
    }
  }

  @Transactional
  public AjukanResult ajukan(
      TransaksiPersediaan live,
      UpdatePersediaanRequest request,
      MultipartFile[] fotosBaru,
      UserAccount pengaju) {
    if (live == null || request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request pengkinian Persediaan wajib diisi.");
    }
    if (!PersediaanStatus.AKTIF.equals(live.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Hanya Persediaan AKTIF yang dapat dikinikan.");
    }
    if (isMenunggu(live.getId())) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_SUDAH_MENUNGGU);
    }
    tolakJikaJualLedgerLokalMenunggu(live.getId());

    BigDecimal hargaBaru =
        request.harga() == null
            ? live.getHarga()
            : AmorFlatTransaksiSupport.requireIntegerRupiah(request.harga());

    ArrayNode perubahan = objectMapper.createArrayNode();
    collectPerubahan(live, request, hargaBaru, perubahan);

    List<Long> hapusIds =
        request.hapusFotoIds() == null
            ? List.of()
            : request.hapusFotoIds().stream().filter(Objects::nonNull).toList();
    int fotoBaruCount = 0;
    if (fotosBaru != null) {
      for (MultipartFile f : fotosBaru) {
        if (f != null && !f.isEmpty()) {
          fileStorage.assertUploadableImage(f);
          fotoBaruCount++;
        }
      }
    }
    if (perubahan.isEmpty() && hapusIds.isEmpty() && fotoBaruCount == 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Tidak ada perubahan untuk dikinikan.");
    }
    long existingCount = fotoRepository.countByPersediaanId(live.getId());
    long hapusValid = 0;
    for (Long fotoId : hapusIds) {
      var foto = fotoRepository.findById(fotoId).orElse(null);
      if (foto != null && Objects.equals(foto.getPersediaanId(), live.getId())) {
        hapusValid++;
      }
    }
    if (existingCount - hapusValid + fotoBaruCount > MAX_FOTO) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Maksimal " + MAX_FOTO + " foto.");
    }

    String jalur = normalizeJalur(request.pengkinianJalur());
    UserAccount assignee = requireAssignee(request.pengkinianAssigneeUserId(), pengaju);
    boolean meja = OtorisasiJalur.MEJA.equals(jalur);
    if (meja) {
      passwordAuthGuard.requirePassword(
          assignee,
          request.pengkinianPassword(),
          "Password tukang otor wajib diisi.",
          "Password tukang otor salah.");
    }

    Instant now = Instant.now();
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_PERSEDIAAN);
    req.setStatus(meja ? OtorisasiRequestStatus.DISETUJUI : OtorisasiRequestStatus.MENUNGGU);
    req.setJalur(jalur);
    req.setPersediaanId(live.getId());
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(writeSnapshot(live, hargaBaru, perubahan, hapusIds, List.of()));
    if (meja) {
      req.setDecidedAt(now);
    }

    OtorisasiRequest saved;
    try {
      saved = requestRepository.saveAndFlush(req);
    } catch (DataIntegrityViolationException ex) {
      if (isMenunggu(live.getId())) {
        throw new ApiException(HttpStatus.CONFLICT, MSG_SUDAH_MENUNGGU);
      }
      throw ex;
    }

    List<StagedFoto> staged = new ArrayList<>();
    if (fotoBaruCount > 0) {
      for (MultipartFile f : fotosBaru) {
        if (f == null || f.isEmpty()) {
          continue;
        }
        String path = fileStorage.storeFoto(live.getId(), f);
        if (path != null) {
          staged.add(new StagedFoto(path, f.getOriginalFilename()));
        }
      }
      saved.setSnapshotRingkas(writeSnapshot(live, hargaBaru, perubahan, hapusIds, staged));
      saved.touchUpdatedAt();
      requestRepository.save(saved);
    }

    if (meja) {
      writeKeputusanSnapshot(saved, pengaju.getId(), assignee.getId(), null);
      apply(saved);
      otorisasiEmailService.sendStatusCore(saved);
      return new AjukanResult("Pengkinian Persediaan disetujui dan diterapkan.", saved.getId());
    }
    otorisasiEmailService.sendRequestCore(saved);
    return new AjukanResult("Pengkinian Persediaan menunggu otorisasi.", saved.getId());
  }

  @Transactional
  public void apply(OtorisasiRequest req) {
    JsonNode root = readRequired(req);
    String subjek = text(root, "subjek");
    if (SUBJEK_CONVERT.equals(subjek)) {
      applyConvert(req, root);
      return;
    }
    if (SUBJEK_MUTASI.equals(subjek)) {
      applyMutasi(req, root);
      return;
    }
    if (!SUBJEK.equals(subjek)) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_BUKAN_PERSEDIAAN);
    }
    applyPengkinian(req, root);
  }

  @Transactional
  public AjukanResult ajukanConvert(
      TransaksiPersediaan live, ConvertPersediaanRequest request, UserAccount pengaju) {
    if (live == null || request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request convert Persediaan wajib diisi.");
    }
    if (!PersediaanJenis.KENDARAAN.name().equals(live.getJenis())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Hanya Persediaan Kendaraan yang dapat dijadikan Agunan.");
    }
    if (!PersediaanStatus.AKTIF.equals(live.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Hanya Persediaan AKTIF yang dapat dikonversi.");
    }
    if (isMenunggu(live.getId())) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_SUDAH_MENUNGGU);
    }
    tolakJikaJualLedgerLokalMenunggu(live.getId());
    if (request.loanContractId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kontrak kredit wajib dipilih.");
    }
    LoanContract loan =
        loanContractRepository
            .findById(request.loanContractId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kontrak tidak ditemukan."));
    if (!LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Kontrak harus berstatus ACTIVE.");
    }
    BigDecimal taksasi = AmorFlatTransaksiSupport.requireIntegerRupiah(request.nilaiTaksasi());
    Long titipanCoaId = masterTransaksiService.requireTitipanNasabahCoaId();
    if (Objects.equals(titipanCoaId, live.getCoaDebetId())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA Titipan Nasabah tidak boleh sama dengan leaf Persediaan.");
    }
    BigDecimal harga = live.getHarga();
    requireSaldoTitipanCukup(loan.getId(), harga);
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        pengaju.getId(), titipanCoaId, harga, BigDecimal.ZERO);
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        pengaju.getId(), live.getCoaDebetId(), BigDecimal.ZERO, harga);
    String kodeCabangPersediaan = requireKodeCabangPersediaan(live);
    String kodeCabangNorek = cabangTrxJurnalService.resolveKodeCabangNorek(loan);
    String ketUser = keteranganConvert(live);
    cabangTrxJurnalService.buildPenarikanLines(
        kodeCabangPersediaan,
        kodeCabangNorek,
        live.getCoaDebetId(),
        titipanCoaId,
        harga,
        KET_CONVERT,
        ketUser);
    MasterTransaksiTitipanResponse titipan = masterTransaksiService.getTitipanNasabah();

    String jalur = normalizeJalur(request.pengkinianJalur());
    UserAccount assignee = requireAssignee(request.pengkinianAssigneeUserId(), pengaju);
    boolean meja = OtorisasiJalur.MEJA.equals(jalur);
    if (meja) {
      passwordAuthGuard.requirePassword(
          assignee,
          request.pengkinianPassword(),
          "Password tukang otor wajib diisi.",
          "Password tukang otor salah.");
    }

    ObjectNode root = objectMapper.createObjectNode();
    root.put("jenis", HakOtorisasiCodes.OTOR_PERSEDIAAN);
    root.put("subjek", SUBJEK_CONVERT);
    root.put("persediaanId", live.getId());
    root.put("loanContractId", loan.getId());
    root.put("nilaiTaksasi", taksasi);
    root.put("coaTitipanId", titipanCoaId);
    root.put("coaTitipanLabel", titipan.titipanNasabahCoaLabel());
    root.put("nomorRekeningKredit", loan.getNomorRekeningKredit());
    root.put("kodeCabangPersediaan", kodeCabangPersediaan);
    root.put("kodeCabangNorek", kodeCabangNorek);
    root.put("coaKreditPersediaanId", live.getCoaDebetId());
    root.put("harga", harga);
    root.put("label", labelOf(live));
    String snapshot;
    try {
      snapshot = objectMapper.writeValueAsString(root);
    } catch (Exception e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menulis snapshot convert.");
    }

    Instant now = Instant.now();
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_PERSEDIAAN);
    req.setStatus(meja ? OtorisasiRequestStatus.DISETUJUI : OtorisasiRequestStatus.MENUNGGU);
    req.setJalur(jalur);
    req.setPersediaanId(live.getId());
    req.setLoanContractId(loan.getId());
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(snapshot);
    if (meja) {
      req.setDecidedAt(now);
    }

    OtorisasiRequest saved;
    try {
      saved = requestRepository.saveAndFlush(req);
    } catch (DataIntegrityViolationException ex) {
      if (isMenunggu(live.getId())) {
        throw new ApiException(HttpStatus.CONFLICT, MSG_SUDAH_MENUNGGU);
      }
      throw ex;
    }

    if (meja) {
      writeKeputusanSnapshot(saved, pengaju.getId(), assignee.getId(), null);
      apply(saved);
      otorisasiEmailService.sendStatusCore(saved);
      return new AjukanResult("Convert Persediaan → Agunan disetujui dan diterapkan.", saved.getId());
    }
    otorisasiEmailService.sendRequestCore(saved);
    return new AjukanResult("Convert Persediaan → Agunan menunggu otorisasi.", saved.getId());
  }

  @Transactional
  public AjukanResult ajukanMutasi(
      TransaksiPersediaan live,
      String arah,
      Integer kuantitas,
      BigDecimal hargaTotal,
      Long coaLawanId,
      UserAccount pengaju,
      Long assigneeUserId,
      String jalurRaw,
      String password) {
    if (live == null) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Persediaan tidak ditemukan.");
    }
    if (isMenunggu(live.getId())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Sudah ada permintaan otorisasi Persediaan yang menunggu untuk baris ini.");
    }
    amorSupport.requireFreeLeaf(coaLawanId, "lawan");
    if (Objects.equals(coaLawanId, live.getCoaDebetId())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA lawan tidak boleh sama dengan COA Persediaan.");
    }
    String jalur = normalizeJalur(jalurRaw);
    UserAccount assignee = requireAssignee(assigneeUserId, pengaju);
    boolean meja = OtorisasiJalur.MEJA.equals(jalur);
    if (meja) {
      passwordAuthGuard.requirePassword(
          assignee,
          password,
          "Password tukang otor wajib diisi.",
          "Password tukang otor salah.");
    }
    boolean jual = "JUAL".equalsIgnoreCase(arah);
    ObjectNode root = objectMapper.createObjectNode();
    root.put("jenis", HakOtorisasiCodes.OTOR_PERSEDIAAN);
    root.put("subjek", SUBJEK_MUTASI);
    root.put("persediaanId", live.getId());
    root.put("arah", jual ? "JUAL" : "TAMBAH");
    root.put("kuantitas", kuantitas);
    root.put("hargaTotal", hargaTotal == null ? "" : hargaTotal.toPlainString());
    root.put("coaLawanId", coaLawanId);
    root.put("coaPersediaanId", live.getCoaDebetId());
    root.put("label", labelOf(live));
    String snapshot;
    try {
      snapshot = objectMapper.writeValueAsString(root);
    } catch (Exception e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menulis snapshot posting stok.");
    }

    Instant now = Instant.now();
    OtorisasiRequest req = new OtorisasiRequest();
    req.setJenis(HakOtorisasiCodes.OTOR_PERSEDIAAN);
    req.setStatus(meja ? OtorisasiRequestStatus.DISETUJUI : OtorisasiRequestStatus.MENUNGGU);
    req.setJalur(jalur);
    req.setPersediaanId(live.getId());
    req.setUserPengajuId(pengaju.getId());
    req.setAssigneeUserId(assignee.getId());
    req.setSnapshotRingkas(snapshot);
    if (meja) {
      req.setDecidedAt(now);
    }
    OtorisasiRequest saved;
    try {
      saved = requestRepository.saveAndFlush(req);
    } catch (DataIntegrityViolationException ex) {
      if (isMenunggu(live.getId())) {
        throw new ApiException(
            HttpStatus.CONFLICT,
            "Sudah ada permintaan otorisasi Persediaan yang menunggu untuk baris ini.");
      }
      throw ex;
    }
    if (meja) {
      writeKeputusanSnapshot(saved, pengaju.getId(), assignee.getId(), null);
      apply(saved);
      otorisasiEmailService.sendStatusCore(saved);
      return new AjukanResult(
          jual
              ? "Penjualan stok disetujui dan diposting."
              : "Penambahan stok disetujui dan diposting.",
          saved.getId());
    }
    otorisasiEmailService.sendRequestCore(saved);
    return new AjukanResult(
        jual ? "Penjualan stok menunggu otorisasi." : "Penambahan stok menunggu otorisasi.",
        saved.getId());
  }

  private void applyMutasi(OtorisasiRequest req, JsonNode root) {
    Long persediaanId =
        root.path("persediaanId").isNumber()
            ? root.get("persediaanId").longValue()
            : req.getPersediaanId();
    TransaksiPersediaan live =
        persediaanRepository
            .findById(persediaanId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Persediaan tidak ditemukan."));
    Integer kuantitas = root.path("kuantitas").isNumber() ? root.get("kuantitas").intValue() : null;
    String hargaTxt = text(root, "hargaTotal");
    BigDecimal hargaTotal;
    try {
      hargaTotal = hargaTxt == null || hargaTxt.isBlank() ? null : new BigDecimal(hargaTxt);
    } catch (NumberFormatException ex) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot posting stok tidak memuat harga.");
    }
    Long coaLawanId = root.path("coaLawanId").isNumber() ? root.get("coaLawanId").longValue() : null;
    persediaanMutasiPoster.apply(
        live,
        text(root, "arah"),
        kuantitas,
        hargaTotal,
        coaLawanId,
        req.getUserPengajuId(),
        req.getAssigneeUserId());
  }

  private void applyConvert(OtorisasiRequest req, JsonNode root) {
    Long persediaanId =
        root.path("persediaanId").isNumber()
            ? root.get("persediaanId").longValue()
            : req.getPersediaanId();
    TransaksiPersediaan live =
        persediaanRepository
            .findById(persediaanId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Persediaan tidak ditemukan."));
    if (!PersediaanStatus.AKTIF.equals(live.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Persediaan sudah tidak AKTIF — convert ditolak.");
    }
    if (!PersediaanJenis.KENDARAAN.name().equals(live.getJenis())) {
      throw new ApiException(HttpStatus.CONFLICT, "Convert hanya untuk Kendaraan.");
    }

    Long loanId = root.path("loanContractId").asLong();
    LoanContract loan =
        loanContractRepository
            .findById(loanId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Kontrak tidak ditemukan."));
    if (!LoanContractStatus.ACTIVE.equals(loan.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Kontrak harus berstatus ACTIVE saat convert diterapkan.");
    }
    BigDecimal taksasi = new BigDecimal(text(root, "nilaiTaksasi"));
    BigDecimal harga = live.getHarga();
    Long coaKreditPersediaanId = live.getCoaDebetId();
    Long coaTitipanId =
        root.path("coaTitipanId").isNumber() ? root.get("coaTitipanId").longValue() : null;
    boolean jalurTitipan = coaTitipanId != null;
    JournalEntry convertJournal;
    if (jalurTitipan) {
      convertJournal =
          postConvertTitipan(req, live, loan, coaTitipanId, coaKreditPersediaanId, harga);
    } else {
      Long coaDebetKeluarId = root.path("coaDebetKeluarId").asLong();
      masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
          req.getUserPengajuId(), coaDebetKeluarId, harga, BigDecimal.ZERO);
      masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
          req.getUserPengajuId(), coaKreditPersediaanId, BigDecimal.ZERO, harga);
      convertJournal =
          jurnalService.postPair(
              systemDateService.current(),
              JournalEventTypes.PERSEDIAAN_CONVERT,
              KET_CONVERT,
              keteranganConvert(live),
              coaDebetKeluarId,
              coaKreditPersediaanId,
              harga,
              JournalEventTypes.SRC_PERSEDIAAN_CONVERT,
              live.getId(),
              loanId,
              null,
              req.getUserPengajuId(),
              req.getAssigneeUserId(),
              false);
    }
    if (convertJournal == null || convertJournal.getId() == null) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal posting jurnal Persediaan.");
    }

    Agunan a = new Agunan();
    a.setLoanContractId(loanId);
    a.setStatus(AgunanStatus.COMPLETE);
    a.setJenisKendaraan(live.getJenisKendaraan());
    a.setMerk(live.getMerk());
    a.setTipe(live.getTipe());
    a.setTahunPembuatan(live.getTahunPembuatan());
    a.setNomorPolisi(live.getNomorPolisi());
    a.setNomorMesin(live.getNomorMesin());
    a.setNomorRangka(live.getNomorRangka());
    a.setWarna(live.getWarna());
    a.setStnkNomor(live.getStnkNomor());
    a.setStnkBerlakuMulai(live.getStnkBerlakuMulai());
    a.setStnkBerlakuSampai(live.getStnkBerlakuSampai());
    a.setBpkbAtasNama(live.getBpkbAtasNama());
    a.setBpkbNomor(live.getBpkbNomor());
    a.setBpkbTanggalDikeluarkan(live.getBpkbTanggalDikeluarkan());
    a.setBpkbPemilik(live.getBpkbPemilik());
    a.setKeterangan(live.getKeterangan());
    a.setNilaiTaksasi(taksasi);
    a = agunanRepository.save(a);

    int urutan = 0;
    for (TransaksiPersediaanFoto pf :
        fotoRepository.findByPersediaanIdOrderByUrutanAscIdAsc(live.getId())) {
      Path source = fileStorage.resolveExistingFile(pf.getFilePath());
      String dest =
          agunanFileStorage.copyFromExternalFile(a.getId(), source, pf.getOriginalFilename());
      AgunanFoto af = new AgunanFoto();
      af.setAgunanId(a.getId());
      af.setFilePath(dest);
      af.setOriginalFilename(pf.getOriginalFilename());
      af.setUrutan(urutan++);
      agunanFotoRepository.save(af);
    }

    live.setStatus(PersediaanStatus.DIPINDAHKAN_AGUNAN);
    live.touchUpdatedAt();
    persediaanRepository.save(live);
    persediaanJejakService.catatConvert(
        live,
        a.getId(),
        jalurTitipan,
        loanId,
        harga,
        convertJournal.getId(),
        req.getUserPengajuId());
  }

  /**
   * Debet leaf Titipan Nasabah (rekening kontrak) / Kredit leaf persediaan = harga buku.
   * Cabang sama: 2 baris. Lintas: pola penarikan + RAK, sisi kas diganti leaf persediaan.
   */
  private JournalEntry postConvertTitipan(
      OtorisasiRequest req,
      TransaksiPersediaan live,
      LoanContract loan,
      Long snapshotTitipanId,
      Long coaPersediaanId,
      BigDecimal harga) {
    Long titipanCoaId = masterTransaksiService.requireTitipanNasabahCoaId();
    if (!titipanCoaId.equals(snapshotTitipanId)) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "COA Titipan Nasabah berubah sejak pengajuan. Ajukan convert ulang.");
    }
    if (Objects.equals(titipanCoaId, coaPersediaanId)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "COA Titipan Nasabah tidak boleh sama dengan leaf Persediaan.");
    }
    requireSaldoTitipanCukup(loan.getId(), harga);
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        req.getUserPengajuId(), titipanCoaId, harga, BigDecimal.ZERO);
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        req.getUserPengajuId(), coaPersediaanId, BigDecimal.ZERO, harga);

    String kodeCabangPersediaan = requireKodeCabangPersediaan(live);
    String kodeCabangNorek = cabangTrxJurnalService.resolveKodeCabangNorek(loan);
    String ketUser = keteranganConvert(live);
    JournalEntry entry =
        cabangTrxJurnalService.postPenarikan(
            systemDateService.current(),
            JournalEventTypes.PERSEDIAAN_CONVERT,
            KET_CONVERT,
            ketUser,
            kodeCabangPersediaan,
            kodeCabangNorek,
            coaPersediaanId,
            titipanCoaId,
            harga,
            JournalEventTypes.SRC_PERSEDIAAN_CONVERT,
            live.getId(),
            loan.getId(),
            req.getUserPengajuId(),
            req.getAssigneeUserId());
    if (entry == null) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal posting jurnal Persediaan.");
    }

    ContractBalance balance = requireBalance(loan.getId());
    balance.setSaldoTitipan(balance.getSaldoTitipan().subtract(harga));
    balance.touchUpdatedAt();
    balanceRepository.save(balance);
    return entry;
  }

  private void requireSaldoTitipanCukup(Long loanContractId, BigDecimal harga) {
    ContractBalance balance = requireBalance(loanContractId);
    if (harga == null || balance.getSaldoTitipan().compareTo(harga) < 0) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Saldo titipan tidak mencukupi. Saldo: "
              + balance.getSaldoTitipan().toPlainString()
              + ", nominal: "
              + (harga == null ? "0" : harga.toPlainString())
              + ".");
    }
  }

  private ContractBalance requireBalance(Long loanContractId) {
    return balanceRepository
        .findById(loanContractId)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.CONFLICT, "Saldo titipan belum tersedia untuk kredit ini."));
  }

  private static String requireKodeCabangPersediaan(TransaksiPersediaan live) {
    String kode = live.getKodeCabang() == null ? "" : live.getKodeCabang().trim();
    if (kode.isBlank()) {
      throw new ApiException(HttpStatus.CONFLICT, "Cabang Persediaan kosong.");
    }
    return kode;
  }

  private static String keteranganConvert(TransaksiPersediaan live) {
    return "Convert Persediaan #" + live.getId() + " → Agunan";
  }

  private void applyPengkinian(OtorisasiRequest req, JsonNode root) {
    Long persediaanId =
        root.path("persediaanId").isNumber()
            ? root.get("persediaanId").longValue()
            : req.getPersediaanId();
    TransaksiPersediaan live =
        persediaanRepository
            .findById(persediaanId)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Persediaan tidak ditemukan."));
    if (!PersediaanStatus.AKTIF.equals(live.getStatus())) {
      throw new ApiException(HttpStatus.CONFLICT, "Persediaan tidak lagi AKTIF.");
    }

    BigDecimal hargaLama = live.getHarga();
    JsonNode perubahan = root.get("perubahan");
    if (perubahan != null && perubahan.isArray()) {
      for (JsonNode row : perubahan) {
        applyScalar(live, text(row, "field"), text(row, "sesudah"));
      }
    }

    JsonNode hapus = root.get("hapusFotoIds");
    if (hapus != null && hapus.isArray()) {
      for (JsonNode n : hapus) {
        if (!n.isNumber()) {
          continue;
        }
        long fotoId = n.longValue();
        fotoRepository
            .findById(fotoId)
            .ifPresent(
                f -> {
                  if (Objects.equals(f.getPersediaanId(), live.getId())) {
                    fileStorage.deleteFotoFile(f.getFilePath());
                    fotoRepository.delete(f);
                  }
                });
      }
    }

    JsonNode staged = root.get("fotoStaged");
    if (staged != null && staged.isArray()) {
      int urutan = (int) fotoRepository.countByPersediaanId(live.getId());
      for (JsonNode n : staged) {
        String path = n.isTextual() ? n.asText() : text(n, "path");
        String original =
            n.isTextual() ? null : blankToNull(text(n, "originalFilename"));
        if (path == null || path.isBlank()) {
          continue;
        }
        TransaksiPersediaanFoto foto = new TransaksiPersediaanFoto();
        foto.setPersediaanId(live.getId());
        foto.setFilePath(path);
        foto.setOriginalFilename(original);
        foto.setUrutan(urutan++);
        fotoRepository.save(foto);
      }
    }

    live.touchUpdatedAt();
    persediaanRepository.save(live);

    BigDecimal hargaBaru = live.getHarga();
    BigDecimal delta = hargaBaru.subtract(hargaLama);
    Long journalEntryId = null;
    if (delta.compareTo(BigDecimal.ZERO) != 0) {
      JournalEntry adjust =
          postAdjust(live, delta, req.getUserPengajuId(), req.getAssigneeUserId());
      journalEntryId = adjust == null ? null : adjust.getId();
    }
    boolean fotoBerubah = fotoBerubah(root);
    persediaanJejakService.catatPengkinian(
        live,
        hargaLama,
        hargaBaru,
        perubahan,
        fotoBerubah,
        journalEntryId,
        req.getUserPengajuId());
  }

  private static boolean fotoBerubah(JsonNode root) {
    JsonNode hapus = root.get("hapusFotoIds");
    if (hapus != null && hapus.isArray() && hapus.size() > 0) {
      return true;
    }
    JsonNode staged = root.get("fotoStaged");
    return staged != null && staged.isArray() && staged.size() > 0;
  }

  @Transactional
  public void discardStaged(OtorisasiRequest req) {
    if (req == null || req.getSnapshotRingkas() == null || req.getSnapshotRingkas().isBlank()) {
      return;
    }
    try {
      JsonNode root = objectMapper.readTree(req.getSnapshotRingkas());
      JsonNode staged = root.get("fotoStaged");
      if (staged == null || !staged.isArray()) {
        return;
      }
      for (JsonNode n : staged) {
        String path = n.isTextual() ? n.asText() : text(n, "path");
        if (path != null && !path.isBlank()) {
          fileStorage.deleteFotoFile(path);
        }
      }
    } catch (Exception ignored) {
      // Jangan gagalkan Tolak/Revisi/Cabut karena cleanup foto.
    }
  }

  private JournalEntry postAdjust(
      TransaksiPersediaan live, BigDecimal delta, Long createdBy, Long authorizedBy) {
    BigDecimal amount = delta.abs();
    Long debetId;
    Long kreditId;
    if (delta.compareTo(BigDecimal.ZERO) > 0) {
      debetId = live.getCoaDebetId();
      kreditId = live.getCoaKreditId();
    } else {
      debetId = live.getCoaKreditId();
      kreditId = live.getCoaDebetId();
    }
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        createdBy, debetId, amount, BigDecimal.ZERO);
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        createdBy, kreditId, BigDecimal.ZERO, amount);
    JournalEntry entry =
        jurnalService.postPair(
            systemDateService.current(),
            JournalEventTypes.PERSEDIAAN_ADJUST,
            KET_ADJUST,
            "Δ harga Persediaan #" + live.getId(),
            debetId,
            kreditId,
            amount,
            JournalEventTypes.SRC_PERSEDIAAN_ADJUST,
            live.getId(),
            null,
            null,
            createdBy,
            authorizedBy,
            false);
    if (entry == null || entry.getId() == null) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal posting jurnal Persediaan.");
    }
    return entry;
  }

  private void collectPerubahan(
      TransaksiPersediaan live,
      UpdatePersediaanRequest request,
      BigDecimal hargaBaru,
      ArrayNode out) {
    addMoney(out, "harga", "Harga", live.getHarga(), hargaBaru);
    if (PersediaanJenis.LAINNYA.name().equals(live.getJenis())) {
      String nama =
          request.nama() == null ? live.getNama() : trimToNull(request.nama());
      if (nama == null) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Nama wajib diisi.");
      }
      Integer qty =
          request.kuantitas() == null ? live.getKuantitas() : request.kuantitas();
      if (qty == null || qty < 1) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Kuantitas wajib diisi (minimal 1).");
      }
      addText(out, "nama", "Nama", live.getNama(), nama);
      addText(out, "kuantitas", "Kuantitas", str(live.getKuantitas()), str(qty));
      addText(
          out,
          "keterangan",
          "Keterangan",
          live.getKeterangan(),
          request.keterangan() == null ? live.getKeterangan() : trimToNull(request.keterangan()));
      return;
    }
    addText(
        out,
        "jenisKendaraan",
        "Jenis Kendaraan",
        live.getJenisKendaraan(),
        request.jenisKendaraan() == null
            ? live.getJenisKendaraan()
            : trimToNull(request.jenisKendaraan()));
    addText(
        out,
        "merk",
        "Merk",
        live.getMerk(),
        request.merk() == null ? live.getMerk() : trimToNull(request.merk()));
    addText(
        out,
        "tipe",
        "Tipe",
        live.getTipe(),
        request.tipe() == null ? live.getTipe() : trimToNull(request.tipe()));
    addText(
        out,
        "tahunPembuatan",
        "Tahun",
        str(live.getTahunPembuatan()),
        request.tahunPembuatan() == null
            ? str(live.getTahunPembuatan())
            : str(request.tahunPembuatan()));
    addText(
        out,
        "nomorPolisi",
        "No. Polisi",
        live.getNomorPolisi(),
        request.nomorPolisi() == null
            ? live.getNomorPolisi()
            : trimToNull(request.nomorPolisi()));
    addText(
        out,
        "nomorMesin",
        "No. Mesin",
        live.getNomorMesin(),
        request.nomorMesin() == null
            ? live.getNomorMesin()
            : trimToNull(request.nomorMesin()));
    addText(
        out,
        "nomorRangka",
        "No. Rangka",
        live.getNomorRangka(),
        request.nomorRangka() == null
            ? live.getNomorRangka()
            : trimToNull(request.nomorRangka()));
    addText(
        out,
        "warna",
        "Warna",
        live.getWarna(),
        request.warna() == null ? live.getWarna() : trimToNull(request.warna()));
    addText(
        out,
        "stnkNomor",
        "STNK Nomor",
        live.getStnkNomor(),
        request.stnkNomor() == null
            ? live.getStnkNomor()
            : trimToNull(request.stnkNomor()));
    addText(
        out,
        "stnkBerlakuMulai",
        "STNK Mulai",
        str(live.getStnkBerlakuMulai()),
        request.stnkBerlakuMulai() == null
            ? str(live.getStnkBerlakuMulai())
            : str(request.stnkBerlakuMulai()));
    addText(
        out,
        "stnkBerlakuSampai",
        "STNK s.d.",
        str(live.getStnkBerlakuSampai()),
        request.stnkBerlakuSampai() == null
            ? str(live.getStnkBerlakuSampai())
            : str(request.stnkBerlakuSampai()));
    addText(
        out,
        "bpkbAtasNama",
        "BPKB Atas Nama",
        live.getBpkbAtasNama(),
        request.bpkbAtasNama() == null
            ? live.getBpkbAtasNama()
            : trimToNull(request.bpkbAtasNama()));
    addText(
        out,
        "bpkbNomor",
        "BPKB Nomor",
        live.getBpkbNomor(),
        request.bpkbNomor() == null
            ? live.getBpkbNomor()
            : trimToNull(request.bpkbNomor()));
    addText(
        out,
        "bpkbTanggalDikeluarkan",
        "BPKB Tanggal",
        str(live.getBpkbTanggalDikeluarkan()),
        request.bpkbTanggalDikeluarkan() == null
            ? str(live.getBpkbTanggalDikeluarkan())
            : str(request.bpkbTanggalDikeluarkan()));
    addText(
        out,
        "bpkbPemilik",
        "BPKB Pemilik",
        live.getBpkbPemilik(),
        request.bpkbPemilik() == null
            ? live.getBpkbPemilik()
            : trimToNull(request.bpkbPemilik()));
    addText(
        out,
        "keterangan",
        "Keterangan",
        live.getKeterangan(),
        request.keterangan() == null
            ? live.getKeterangan()
            : trimToNull(request.keterangan()));
  }

  private void applyScalar(TransaksiPersediaan live, String field, String sesudah) {
    if (field == null || field.isBlank()) {
      return;
    }
    switch (field) {
      case "harga" -> live.setHarga(new BigDecimal(sesudah));
      case "nama" -> live.setNama(blankToNull(sesudah));
      case "kuantitas" -> live.setKuantitas(sesudah == null || sesudah.isBlank() ? null : Integer.valueOf(sesudah));
      case "keterangan" -> live.setKeterangan(blankToNull(sesudah));
      case "jenisKendaraan" -> live.setJenisKendaraan(blankToNull(sesudah));
      case "merk" -> live.setMerk(blankToNull(sesudah));
      case "tipe" -> live.setTipe(blankToNull(sesudah));
      case "tahunPembuatan" ->
          live.setTahunPembuatan(sesudah == null || sesudah.isBlank() ? null : Integer.valueOf(sesudah));
      case "nomorPolisi" -> live.setNomorPolisi(blankToNull(sesudah));
      case "nomorMesin" -> live.setNomorMesin(blankToNull(sesudah));
      case "nomorRangka" -> live.setNomorRangka(blankToNull(sesudah));
      case "warna" -> live.setWarna(blankToNull(sesudah));
      case "stnkNomor" -> live.setStnkNomor(blankToNull(sesudah));
      case "stnkBerlakuMulai" -> live.setStnkBerlakuMulai(parseDate(sesudah));
      case "stnkBerlakuSampai" -> live.setStnkBerlakuSampai(parseDate(sesudah));
      case "bpkbAtasNama" -> live.setBpkbAtasNama(blankToNull(sesudah));
      case "bpkbNomor" -> live.setBpkbNomor(blankToNull(sesudah));
      case "bpkbTanggalDikeluarkan" -> live.setBpkbTanggalDikeluarkan(parseDate(sesudah));
      case "bpkbPemilik" -> live.setBpkbPemilik(blankToNull(sesudah));
      default -> {
        // ignore unknown
      }
    }
  }

  private String writeSnapshot(
      TransaksiPersediaan live,
      BigDecimal hargaBaru,
      ArrayNode perubahan,
      List<Long> hapusFotoIds,
      List<StagedFoto> stagedFotos) {
    ObjectNode root = objectMapper.createObjectNode();
    root.put("jenis", HakOtorisasiCodes.OTOR_PERSEDIAAN);
    root.put("subjek", SUBJEK);
    root.put("persediaanId", live.getId());
    root.put("tab", live.getJenis());
    root.put("label", labelOf(live));
    root.put("coaDebetId", live.getCoaDebetId());
    root.put("coaKreditId", live.getCoaKreditId());
    root.put("hargaLama", live.getHarga());
    root.put("hargaBaru", hargaBaru);
    root.set("perubahan", perubahan);
    ArrayNode hapus = objectMapper.createArrayNode();
    for (Long id : hapusFotoIds) {
      hapus.add(id);
    }
    root.set("hapusFotoIds", hapus);
    ArrayNode staged = objectMapper.createArrayNode();
    for (StagedFoto s : stagedFotos) {
      if (s == null || s.path() == null || s.path().isBlank()) {
        continue;
      }
      ObjectNode row = objectMapper.createObjectNode();
      row.put("path", s.path());
      if (s.originalFilename() != null && !s.originalFilename().isBlank()) {
        row.put("originalFilename", s.originalFilename());
      }
      staged.add(row);
    }
    root.set("fotoStaged", staged);
    try {
      return objectMapper.writeValueAsString(root);
    } catch (Exception e) {
      throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menulis snapshot pengkinian.");
    }
  }

  private void writeKeputusanSnapshot(
      OtorisasiRequest req, Long pengajuId, Long otorId, String catatan) {
    OtorisasiSnapshot snap = new OtorisasiSnapshot();
    snap.setOtorisasiRequestId(req.getId());
    snap.setKeputusan(OtorisasiKeputusan.SETUJU);
    snap.setUserPengajuId(pengajuId);
    snap.setUserOtorId(otorId);
    snap.setCatatan(catatan);
    snap.setPayloadJson(req.getSnapshotRingkas() != null ? req.getSnapshotRingkas() : "{}");
    snapshotRepository.save(snap);
  }

  private UserAccount requireAssignee(Long assigneeId, UserAccount pengaju) {
    if (assigneeId == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Pilih petugas otorisasi.");
    }
    if (pengaju != null && assigneeId.equals(pengaju.getId())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Pengaju tidak boleh menjadi tukang otor.");
    }
    boolean ok =
        kandidatService.listKandidat(HakOtorisasiCodes.OTOR_PERSEDIAAN).stream()
            .anyMatch(k -> k.userId().equals(assigneeId));
    if (!ok) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "User bukan kandidat otorisasi Persediaan.");
    }
    return userAccountRepository
        .findById(assigneeId)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User otorisasi tidak ditemukan."));
  }

  private String normalizeJalur(String jalur) {
    String v = jalur == null ? "" : jalur.trim().toUpperCase();
    if (!OtorisasiJalur.REMOTE.equals(v) && !OtorisasiJalur.MEJA.equals(v)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Jalur otorisasi wajib REMOTE atau MEJA.");
    }
    return v;
  }

  private JsonNode readRequired(OtorisasiRequest req) {
    try {
      if (req.getSnapshotRingkas() == null || req.getSnapshotRingkas().isBlank()) {
        throw new ApiException(HttpStatus.CONFLICT, "Snapshot pengkinian kosong.");
      }
      return objectMapper.readTree(req.getSnapshotRingkas());
    } catch (ApiException e) {
      throw e;
    } catch (Exception e) {
      throw new ApiException(HttpStatus.CONFLICT, "Snapshot pengkinian tidak valid.");
    }
  }

  private void addText(ArrayNode out, String field, String label, String sebelum, String sesudah) {
    String a = sebelum == null ? "" : sebelum;
    String b = sesudah == null ? "" : sesudah;
    if (Objects.equals(a, b)) {
      return;
    }
    ObjectNode row = objectMapper.createObjectNode();
    row.put("field", field);
    row.put("label", label);
    row.put("sebelum", a);
    row.put("sesudah", b);
    out.add(row);
  }

  private void addMoney(
      ArrayNode out, String field, String label, BigDecimal sebelum, BigDecimal sesudah) {
    if (sebelum != null && sesudah != null && sebelum.compareTo(sesudah) == 0) {
      return;
    }
    if (sebelum == null && sesudah == null) {
      return;
    }
    ObjectNode row = objectMapper.createObjectNode();
    row.put("field", field);
    row.put("label", label);
    row.put("sebelum", sebelum == null ? "" : sebelum.toPlainString());
    row.put("sesudah", sesudah == null ? "" : sesudah.toPlainString());
    out.add(row);
  }

  private static String labelOf(TransaksiPersediaan live) {
    if (PersediaanJenis.LAINNYA.name().equals(live.getJenis())) {
      return live.getNama() == null ? "Persediaan #" + live.getId() : live.getNama();
    }
    String s =
        String.join(
            " ",
            nullSafe(live.getJenisKendaraan()),
            nullSafe(live.getMerk()),
            nullSafe(live.getTipe()),
            nullSafe(live.getNomorPolisi()));
    String t = s.trim();
    return t.isEmpty() ? "Persediaan #" + live.getId() : t;
  }

  private static String text(JsonNode node, String field) {
    if (node == null || !node.has(field) || node.get(field).isNull()) {
      return "";
    }
    return node.get(field).asText("");
  }

  private static String str(Object v) {
    return v == null ? "" : String.valueOf(v);
  }

  private static String nullSafe(String v) {
    return v == null ? "" : v;
  }

  private static String trimToNull(String v) {
    if (v == null) {
      return null;
    }
    String t = v.trim();
    return t.isEmpty() ? null : t;
  }

  private static String blankToNull(String v) {
    if (v == null || v.isBlank()) {
      return null;
    }
    return v.trim();
  }

  private static LocalDate parseDate(String raw) {
    if (raw == null || raw.isBlank()) {
      return null;
    }
    return LocalDate.parse(raw.trim());
  }
}
