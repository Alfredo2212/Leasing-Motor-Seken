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
import com.motokredit.accounting.service.CabangTrxJurnalService;
import com.motokredit.accounting.service.JurnalPreviewHelper;
import com.motokredit.accounting.service.JurnalService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.password.PasswordAuthGuard;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.master.coa.web.dto.CoaNodeResponse;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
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
import com.motokredit.pembukuan.inventaris.domain.InventarisPenyelesaianJejak;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventarisAmorLine;
import com.motokredit.pembukuan.inventaris.repo.InventarisPenyelesaianJejakRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisAmorLineRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisRepository;
import com.motokredit.pembukuan.inventaris.web.dto.CreateInventarisRequest;
import com.motokredit.pembukuan.inventaris.web.dto.InventarisIndukResponse;
import com.motokredit.pembukuan.inventaris.web.dto.InventarisMutationResponse;
import com.motokredit.pembukuan.inventaris.web.dto.InventarisPengaturanJadwalRow;
import com.motokredit.pembukuan.inventaris.web.dto.InventarisPengaturanResponse;
import com.motokredit.pembukuan.inventaris.web.dto.InventarisPreviewRequest;
import com.motokredit.pembukuan.inventaris.web.dto.SettleInventarisRequest;
import com.motokredit.pembukuan.inventaris.web.dto.TransaksiInventarisResponse;
import com.motokredit.printvalidasi.PrintValidasiHeader;
import com.motokredit.printvalidasi.PrintValidasiService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transaksi Inventaris — create/otorisasi + Pair 1 jurnal + nomor INV; Pair 2 via EOD; penyelesaian
 * langsung (tanpa otor) → SELESAI.
 *
 * <p>PHASE 13.12 — tag {@code kode_cabang} = home pengaju via {@link CabangTrxJurnalService}.
 */
@Service
public class TransaksiInventarisService {

  private static final String KET_SISTEM_PAIR1 = "Inventaris Pair 1";
  private static final String KET_SISTEM_SETTLE_PAIR2 = "Inventaris penyelesaian Pair 2";
  private static final String KET_SISTEM_SETTLE = "Inventaris penyelesaian";

  private final AmorFlatTransaksiSupport amorSupport;
  private final TransaksiInventarisRepository inventarisRepository;
  private final TransaksiInventarisAmorLineRepository amorLineRepository;
  private final InventarisPenyelesaianJejakRepository penyelesaianJejakRepository;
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
  private final ChartOfAccountRepository coaRepository;
  private final CabangTrxJurnalService cabangTrxJurnalService;
  private final PrintValidasiService printValidasiService;

  @PersistenceContext private EntityManager entityManager;

  public TransaksiInventarisService(
      AmorFlatTransaksiSupport amorSupport,
      TransaksiInventarisRepository inventarisRepository,
      TransaksiInventarisAmorLineRepository amorLineRepository,
      InventarisPenyelesaianJejakRepository penyelesaianJejakRepository,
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
      ChartOfAccountRepository coaRepository,
      CabangTrxJurnalService cabangTrxJurnalService,
      PrintValidasiService printValidasiService) {
    this.amorSupport = amorSupport;
    this.inventarisRepository = inventarisRepository;
    this.amorLineRepository = amorLineRepository;
    this.penyelesaianJejakRepository = penyelesaianJejakRepository;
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
    this.coaRepository = coaRepository;
    this.cabangTrxJurnalService = cabangTrxJurnalService;
    this.printValidasiService = printValidasiService;
  }

  @Transactional(readOnly = true)
  public InventarisIndukResponse indukStatus() {
    return new InventarisIndukResponse(
        amorSupport.isIndukLengkap(InventarisJenis.BERWUJUD.toMasterJenis()),
        amorSupport.isIndukLengkap(InventarisJenis.TIDAK_BERWUJUD.toMasterJenis()));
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

  /**
   * Lookup inventaris AKTIF by nomor untuk mode pengaturan UI. Tidak mengubah data / jurnal.
   *
   * <p>Jenis harus cocok tab aktif; selain AKTIF ditolak dengan pesan Indonesia.
   */
  @Transactional(readOnly = true)
  public InventarisPengaturanResponse getByNomorForPengaturan(String nomorRaw, String jenisRaw) {
    InventarisJenis expectedJenis = InventarisJenis.fromCode(jenisRaw);
    String nomor = normalizeNomorInventaris(nomorRaw);

    TransaksiInventaris header =
        inventarisRepository
            .findByNomorInventaris(nomor)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Nomor inventaris tidak ditemukan."));

    InventarisJenis actualJenis = InventarisJenis.fromCode(header.getJenis());
    if (actualJenis != expectedJenis) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Nomor inventaris ini berjenis "
              + jenisLabelId(actualJenis)
              + ", tidak sesuai tab "
              + jenisLabelId(expectedJenis)
              + " yang aktif.");
    }

    if (!TransaksiAmorStatuses.AKTIF.equals(header.getStatus())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Hanya inventaris berstatus AKTIF yang dapat diatur/diselesaikan. Status saat ini: "
              + header.getStatus()
              + ".");
    }

    List<TransaksiInventarisAmorLine> lines =
        amorLineRepository.findByTransaksiInventarisIdOrderByNoBulanAsc(header.getId());

    BigDecimal penyisihan =
        AmorFlatTransaksiSupport.penyisihanAsetAktif(actualJenis.toMasterJenis());
    BigDecimal totalJadwal = BigDecimal.ZERO;
    BigDecimal sudahDiamor = BigDecimal.ZERO;
    int bulanKe = 0;
    LocalDate jtoAwal = null;
    LocalDate jtoAkhir = null;
    for (TransaksiInventarisAmorLine line : lines) {
      if (line.getNominal() != null) {
        totalJadwal = totalJadwal.add(line.getNominal());
      }
      LocalDate jt = line.getTglJatuhTempo();
      if (jt != null) {
        if (jtoAwal == null || jt.isBefore(jtoAwal)) {
          jtoAwal = jt;
        }
        if (jtoAkhir == null || jt.isAfter(jtoAkhir)) {
          jtoAkhir = jt;
        }
      }
      if (AmorLineStatuses.POSTED.equals(line.getStatus())) {
        bulanKe++;
        if (line.getNominal() != null) {
          sudahDiamor = sudahDiamor.add(line.getNominal());
        }
      }
    }

    BigDecimal nominal = header.getNominal() != null ? header.getNominal() : BigDecimal.ZERO;
    BigDecimal expectedTotal = nominal.subtract(penyisihan);
    boolean seimbang = totalJadwal.compareTo(expectedTotal) == 0;
    BigDecimal sisa = nominal.subtract(sudahDiamor);

    // HashSet: Pair 1 Debet sering = Pair 2 Kredit (pola amortisasi); Set.of menolak duplikat.
    Set<Long> coaIds = new HashSet<>();
    coaIds.add(header.getCoaPair1DebetId());
    coaIds.add(header.getCoaPair1KreditId());
    coaIds.add(header.getCoaPair2DebetId());
    coaIds.add(header.getCoaPair2KreditId());
    Map<Long, ChartOfAccount> coaById = loadCoaMap(coaIds);
    CoaSnap p1d = coaSnap(header.getCoaPair1DebetId(), coaById);
    CoaSnap p1k = coaSnap(header.getCoaPair1KreditId(), coaById);
    CoaSnap p2d = coaSnap(header.getCoaPair2DebetId(), coaById);
    CoaSnap p2k = coaSnap(header.getCoaPair2KreditId(), coaById);

    List<InventarisPengaturanJadwalRow> jadwal =
        lines.stream()
            .map(
                l ->
                    new InventarisPengaturanJadwalRow(
                        l.getNoBulan(),
                        l.getTglJatuhTempo(),
                        l.getNominal(),
                        l.getStatus(),
                        l.getPostedAt(),
                        l.getJournalEntryId()))
            .toList();

    return new InventarisPengaturanResponse(
        header.getId(),
        header.getNomorInventaris(),
        header.getJenis(),
        header.getKeterangan(),
        header.getNominal(),
        header.getJangkaWaktuBulan(),
        header.getAmorMulai(),
        header.getTanggalSet(),
        header.getStatus(),
        AmorFlatTransaksiSupport.MODE_AMOR_FLAT,
        p1d.id(),
        p1d.kode(),
        p1d.nama(),
        p1k.id(),
        p1k.kode(),
        p1k.nama(),
        p2d.id(),
        p2d.kode(),
        p2d.nama(),
        p2k.id(),
        p2k.kode(),
        p2k.nama(),
        penyisihan,
        totalJadwal,
        seimbang,
        jtoAwal,
        jtoAkhir,
        bulanKe,
        sudahDiamor,
        sisa,
        jadwal);
  }

  private static String normalizeNomorInventaris(String nomorRaw) {
    if (nomorRaw == null || nomorRaw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nomor inventaris wajib diisi.");
    }
    return nomorRaw.trim().toUpperCase(Locale.ROOT);
  }

  private static String jenisLabelId(InventarisJenis jenis) {
    return jenis == InventarisJenis.BERWUJUD ? "Berwujud" : "Tidak Berwujud";
  }

  private Map<Long, ChartOfAccount> loadCoaMap(Set<Long> ids) {
    Map<Long, ChartOfAccount> map = new HashMap<>();
    if (ids == null || ids.isEmpty()) {
      return map;
    }
    List<Long> clean = ids.stream().filter(id -> id != null).distinct().toList();
    if (clean.isEmpty()) {
      return map;
    }
    for (ChartOfAccount coa : coaRepository.findAllById(clean)) {
      map.put(coa.getId(), coa);
    }
    return map;
  }

  private static CoaSnap coaSnap(Long id, Map<Long, ChartOfAccount> byId) {
    if (id == null) {
      return CoaSnap.EMPTY;
    }
    ChartOfAccount coa = byId.get(id);
    if (coa == null) {
      return new CoaSnap(id, null, null);
    }
    return new CoaSnap(id, coa.getKode(), coa.getNama());
  }

  private record CoaSnap(Long id, String kode, String nama) {
    static final CoaSnap EMPTY = new CoaSnap(null, null, null);
  }

  /**
   * Penyelesaian inventaris AKTIF — tanpa otorisasi.
   *
   * <ul>
   *   <li>businessDate &le; JTO akhir: Pair 2 catch-up = N − Σ POSTED Pair 2 (termasuk residual
   *       Rp1), lalu jurnal khusus Dr B / Cr X = N
   *   <li>businessDate &gt; JTO akhir: Pair 2 = Rp1, lalu Dr B / Cr X = N
   * </ul>
   *
   * Batalkan sisa baris PENDING → CANCELLED; header → SELESAI.
   */
  @Transactional
  public InventarisMutationResponse selesaikan(
      UserAccount teller, SettleInventarisRequest request) {
    if (teller == null || teller.getId() == null) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "User tidak valid.");
    }
    if (request == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Request penyelesaian wajib diisi.");
    }
    systemDateService.requireOpen();

    InventarisJenis expectedJenis = InventarisJenis.fromCode(request.jenis());
    String nomor = normalizeNomorInventaris(request.nomorInventaris());
    String ketSettle = normalizeKeteranganPenyelesaian(request.keteranganPenyelesaian());

    TransaksiInventaris header =
        inventarisRepository
            .findByNomorInventaris(nomor)
            .orElseThrow(
                () ->
                    new ApiException(
                        HttpStatus.NOT_FOUND, "Nomor inventaris tidak ditemukan."));

    InventarisJenis actualJenis = InventarisJenis.fromCode(header.getJenis());
    if (actualJenis != expectedJenis) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Nomor inventaris ini berjenis "
              + jenisLabelId(actualJenis)
              + ", tidak sesuai tab "
              + jenisLabelId(expectedJenis)
              + " yang aktif.");
    }

    if (TransaksiAmorStatuses.SELESAI.equals(header.getStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Inventaris "
              + nomor
              + " sudah diselesaikan (status SELESAI). Penyelesaian tidak dapat diulang.");
    }
    if (!TransaksiAmorStatuses.AKTIF.equals(header.getStatus())) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Hanya inventaris berstatus AKTIF yang dapat diselesaikan. Status saat ini: "
              + header.getStatus()
              + ".");
    }

    List<TransaksiInventarisAmorLine> lines =
        amorLineRepository.findByTransaksiInventarisIdOrderByNoBulanAsc(header.getId());
    if (lines.isEmpty()) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Inventaris " + nomor + " tidak punya jadwal amortisasi; tidak dapat diselesaikan.");
    }

    LocalDate jtoAkhir = null;
    BigDecimal postedPair2 = BigDecimal.ZERO;
    for (TransaksiInventarisAmorLine line : lines) {
      LocalDate jt = line.getTglJatuhTempo();
      if (jt != null && (jtoAkhir == null || jt.isAfter(jtoAkhir))) {
        jtoAkhir = jt;
      }
      if (AmorLineStatuses.POSTED.equals(line.getStatus()) && line.getNominal() != null) {
        postedPair2 = postedPair2.add(line.getNominal());
      }
    }
    if (jtoAkhir == null) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Inventaris " + nomor + " tidak punya tanggal JTO; tidak dapat diselesaikan.");
    }

    BigDecimal nominal = header.getNominal() != null ? header.getNominal() : BigDecimal.ZERO;
    if (nominal.compareTo(BigDecimal.ZERO) <= 0) {
      throw new ApiException(HttpStatus.CONFLICT, "Nominal inventaris tidak valid.");
    }

    LocalDate businessDate = systemDateService.current();
    BigDecimal pair2Amount =
        resolvePair2SettleAmount(businessDate, jtoAkhir, nominal, postedPair2);

    Long pair2Dr = header.getCoaPair2DebetId();
    Long pair2Cr = header.getCoaPair2KreditId();
    Long pair1Dr = header.getCoaPair1DebetId();
    Long userId = teller.getId();
    String homeCabang = resolveHomeCabang(teller);

    Long settlePair2JournalId = null;
    if (pair2Amount.compareTo(BigDecimal.ZERO) > 0) {
      gateSaldoPair(userId, pair2Dr, pair2Cr, pair2Amount);
      JournalEntry pair2Entry =
          jurnalService.postPair(
              businessDate,
              JournalEventTypes.INVENTARIS_SETTLE_PAIR2,
              KET_SISTEM_SETTLE_PAIR2 + " " + nomor,
              ketSettle,
              pair2Dr,
              pair2Cr,
              pair2Amount,
              JournalEventTypes.SRC_INVENTARIS_SETTLE_PAIR2,
              header.getId(),
              null,
              null,
              userId,
              null,
              false,
              homeCabang);
      if (pair2Entry == null || pair2Entry.getId() == null) {
        throw new ApiException(
            HttpStatus.CONFLICT,
            "Gagal posting jurnal Pair 2 penyelesaian Inventaris " + nomor + ".");
      }
      settlePair2JournalId = pair2Entry.getId();
    }

    // Dr B / Cr X = N (setelah Pair 2 settle terposting, jika ada).
    gateSaldoPair(userId, pair2Cr, pair1Dr, nominal);
    JournalEntry specialEntry =
        jurnalService.postPair(
            businessDate,
            JournalEventTypes.INVENTARIS_SETTLE,
            KET_SISTEM_SETTLE + " " + nomor,
            ketSettle,
            pair2Cr,
            pair1Dr,
            nominal,
            JournalEventTypes.SRC_INVENTARIS_SETTLE,
            header.getId(),
            null,
            null,
            userId,
            null,
            false,
            homeCabang);
    if (specialEntry == null || specialEntry.getId() == null) {
      throw new ApiException(
          HttpStatus.CONFLICT,
          "Gagal posting jurnal penyelesaian Inventaris " + nomor + ".");
    }

    int cancelled = 0;
    List<Long> cancelledIds = new ArrayList<>();
    for (TransaksiInventarisAmorLine line : lines) {
      if (AmorLineStatuses.PENDING.equals(line.getStatus())) {
        line.setStatus(AmorLineStatuses.CANCELLED);
        amorLineRepository.save(line);
        cancelled++;
        if (line.getId() != null) {
          cancelledIds.add(line.getId());
        }
      }
    }

    header.setStatus(TransaksiAmorStatuses.SELESAI);
    header.setKeteranganPenyelesaian(ketSettle);
    header.setTanggalPenyelesaian(businessDate);
    header.setSettlePair2JournalEntryId(settlePair2JournalId);
    header.setSettleSpecialJournalEntryId(specialEntry.getId());
    header.setUserPenyelesaianId(userId);
    header.touchUpdatedAt();
    TransaksiInventaris saved = inventarisRepository.save(header);

    InventarisPenyelesaianJejak jejak = new InventarisPenyelesaianJejak();
    jejak.setTransaksiInventarisId(saved.getId());
    jejak.setUserId(userId);
    jejak.setTanggal(businessDate);
    jejak.setCancelledLineIds(joinIds(cancelledIds));
    jejak.setSettlePair2JournalEntryId(settlePair2JournalId);
    jejak.setSettleSpecialJournalEntryId(specialEntry.getId());
    jejak.setReversed(false);
    penyelesaianJejakRepository.save(jejak);

    return InventarisMutationResponse.selesai(
        "Inventaris "
            + nomor
            + " berhasil diselesaikan. Status SELESAI. Baris jadwal dibatalkan: "
            + cancelled
            + ".",
        toResponse(saved),
        resolvePrintValidasiPenyelesaian(saved.getId()));
  }

  /**
   * Pair 2 amount on settlement: if businessDate &le; final JTO → N − posted; else residual Rp1.
   * Package-visible for unit tests.
   */
  static BigDecimal resolvePair2SettleAmount(
      LocalDate businessDate,
      LocalDate jtoAkhir,
      BigDecimal nominal,
      BigDecimal postedPair2) {
    BigDecimal n = nominal != null ? nominal : BigDecimal.ZERO;
    BigDecimal p = postedPair2 != null ? postedPair2 : BigDecimal.ZERO;
    if (businessDate == null || jtoAkhir == null) {
      throw new ApiException(HttpStatus.CONFLICT, "Tanggal penyelesaian / JTO tidak valid.");
    }
    if (!businessDate.isAfter(jtoAkhir)) {
      BigDecimal catchUp = n.subtract(p);
      if (catchUp.compareTo(BigDecimal.ZERO) < 0) {
        throw new ApiException(
            HttpStatus.CONFLICT,
            "Total Pair 2 terposting melebihi nominal; data inventaris tidak konsisten.");
      }
      return catchUp;
    }
    return BigDecimal.ONE;
  }

  private static String joinIds(List<Long> ids) {
    if (ids == null || ids.isEmpty()) {
      return "";
    }
    StringBuilder sb = new StringBuilder();
    for (Long id : ids) {
      if (id == null) {
        continue;
      }
      if (sb.length() > 0) {
        sb.append(',');
      }
      sb.append(id);
    }
    return sb.toString();
  }

  private static String normalizeKeteranganPenyelesaian(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Keterangan penyelesaian wajib diisi.");
    }
    String ket = raw.trim();
    if (ket.length() > 1000) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Keterangan penyelesaian maksimal 1000 karakter.");
    }
    return ket;
  }

  private void gateSaldoPair(Long userId, Long coaDebetId, Long coaKreditId, BigDecimal amount) {
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        userId, coaDebetId, amount, BigDecimal.ZERO);
    masterTransaksiService.requireSaldoTidakNegatifSetelahJurnal(
        userId, coaKreditId, BigDecimal.ZERO, amount);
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
          "Inventaris berhasil dicatat. Nomor: " + saved.nomorInventaris() + ".",
          saved,
          resolvePrintValidasiCreate(saved.id()));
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
        saved,
        resolvePrintValidasiCreate(saved.id()));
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
            false,
            previewHomeCabang(req.getUserPengajuId())));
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

    String homeCabang = resolveHomeCabangByUserId(userTransaksiId);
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
            false,
            homeCabang);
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
        r.getDecidedAt(),
        r.isViaEdge());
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

  /**
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan inventaris yang sudah
   * AKTIF.
   */
  private PrintValidasiHeader resolvePrintValidasiCreate(Long inventarisId) {
    if (printValidasiService == null || inventarisId == null) {
      return null;
    }
    try {
      return printValidasiService.resolveInventarisPosted(inventarisId);
    } catch (RuntimeException ex) {
      return null;
    }
  }

  /**
   * Header cetak bersifat opsional: gagal menyusun header tidak membatalkan penyelesaian yang sudah
   * SELESAI.
   */
  private PrintValidasiHeader resolvePrintValidasiPenyelesaian(Long inventarisId) {
    if (printValidasiService == null || inventarisId == null) {
      return null;
    }
    try {
      return printValidasiService.resolveInventarisPenyelesaianPosted(inventarisId);
    } catch (RuntimeException ex) {
      return null;
    }
  }
}
