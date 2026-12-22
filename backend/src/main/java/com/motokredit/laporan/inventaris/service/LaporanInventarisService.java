package com.motokredit.laporan.inventaris.service;

import com.motokredit.access.service.LaporanScopeService;
import com.motokredit.accounting.service.JurnalAttributionHelper;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.inventaris.repo.LaporanInventarisRepository;
import com.motokredit.laporan.inventaris.web.dto.LaporanInventarisJadwalLineResponse;
import com.motokredit.laporan.inventaris.web.dto.LaporanInventarisJadwalResponse;
import com.motokredit.laporan.inventaris.web.dto.LaporanInventarisListItemResponse;
import com.motokredit.laporan.inventaris.web.dto.LaporanInventarisListResponse;
import com.motokredit.laporan.inventaris.web.dto.LaporanInventarisListRow;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.pembukuan.amor.AmorLineStatuses;
import com.motokredit.pembukuan.amor.AmorMulaiMode;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.amor.service.AmorFlatTransaksiSupport;
import com.motokredit.pembukuan.inventaris.domain.InventarisJenis;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventaris;
import com.motokredit.pembukuan.inventaris.domain.TransaksiInventarisAmorLine;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisAmorLineRepository;
import com.motokredit.pembukuan.inventaris.repo.TransaksiInventarisRepository;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LaporanInventarisService {

  private static final Set<String> STATUS_FILTER =
      Set.of(
          TransaksiAmorStatuses.MENUNGGU_OTOR,
          TransaksiAmorStatuses.AKTIF,
          TransaksiAmorStatuses.DITOLAK,
          TransaksiAmorStatuses.SELESAI);

  private final LaporanInventarisRepository laporanRepository;
  private final TransaksiInventarisRepository inventarisRepository;
  private final TransaksiInventarisAmorLineRepository amorLineRepository;
  private final ChartOfAccountRepository coaRepository;
  private final SystemDateService systemDateService;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final UserAccountRepository userAccountRepository;

  public LaporanInventarisService(
      LaporanInventarisRepository laporanRepository,
      TransaksiInventarisRepository inventarisRepository,
      TransaksiInventarisAmorLineRepository amorLineRepository,
      ChartOfAccountRepository coaRepository,
      SystemDateService systemDateService,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      UserAccountRepository userAccountRepository) {
    this.laporanRepository = laporanRepository;
    this.inventarisRepository = inventarisRepository;
    this.amorLineRepository = amorLineRepository;
    this.coaRepository = coaRepository;
    this.systemDateService = systemDateService;
    this.authorizedByResolver = authorizedByResolver;
    this.userAccountRepository = userAccountRepository;
  }

  /**
   * Layer 1: daftar dokumen Inventaris per jenis. Filter {@code tanggal_set <= posisi}. Default
   * posisi = tanggal sistem. Status blank = semua; filter membandingkan status as-of.
   *
   * @param posisi posisi tanggal (prioritas)
   * @param deprecatedTo bridge FE lama: dipakai sebagai posisi jika {@code posisi} null
   */
  @Transactional(readOnly = true)
  public LaporanInventarisListResponse list(
      LocalDate posisi,
      LocalDate deprecatedTo,
      String jenisRaw,
      String statusRaw,
      Long userId,
      String q,
      String cabangFilter,
      List<String> mlScope) {
    InventarisJenis jenis = InventarisJenis.fromCode(jenisRaw);
    LocalDate tanggalSistem = systemDateService.current();
    LocalDate posisiEfektif = posisi != null ? posisi : (deprecatedTo != null ? deprecatedTo : tanggalSistem);

    if (mlScope == null || mlScope.isEmpty()) {
      return new LaporanInventarisListResponse(
          tanggalSistem, posisiEfektif, jenis.name(), List.of());
    }

    List<String> creatorHomes = resolveCreatorHomes(cabangFilter, mlScope);

    String statusFilter = normalizeStatusFilter(statusRaw);
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    boolean qBlank = needle.isEmpty();
    String like = qBlank ? "%" : "%" + needle + "%";

    List<LaporanInventarisListRow> rows =
        laporanRepository.findList(
            posisiEfektif, jenis.name(), creatorHomes, userId, qBlank, like);

    Map<Long, List<TransaksiInventarisAmorLine>> linesById = loadAmorLines(rows);
    Map<Long, ChartOfAccount> coaById = loadCoaMap(rows);
    Map<Long, String> otorUsernameByRequestId = loadOtorUsernames(rows);

    List<LaporanInventarisListItemResponse> items = new ArrayList<>();
    for (LaporanInventarisListRow row : rows) {
      AsOfProgress asOf =
          AsOfProgress.compute(
              row.status(),
              row.tanggalPenyelesaian(),
              row.nominal(),
              linesById.getOrDefault(row.id(), List.of()),
              posisiEfektif,
              tanggalSistem);
      if (TransaksiAmorStatuses.REVERSED.equals(row.status())
          || TransaksiAmorStatuses.REVERSED.equals(asOf.statusAsOf())) {
        continue;
      }
      if (statusFilter != null && !statusFilter.equals(asOf.statusAsOf())) {
        continue;
      }
      items.add(toListItem(row, asOf, coaById, otorUsernameByRequestId));
    }

    return new LaporanInventarisListResponse(
        tanggalSistem, posisiEfektif, jenis.name(), items);
  }

  /**
   * Jadwal amor tersimpan (urutan no_bulan). 404 jika dokumen tidak ada. Ringkasan progress di
   * sini tetap dari baris POSTED tersimpan (bukan simulasi as-of).
   */
  @Transactional(readOnly = true)
  public LaporanInventarisJadwalResponse jadwal(Long id) {
    if (id == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Id inventaris wajib diisi.");
    }
    TransaksiInventaris header =
        inventarisRepository
            .findById(id)
            .orElseThrow(
                () ->
                    new ApiException(HttpStatus.NOT_FOUND, "Dokumen inventaris tidak ditemukan."));
    if (TransaksiAmorStatuses.REVERSED.equals(header.getStatus())) {
      throw new ApiException(
          HttpStatus.NOT_FOUND, "Dokumen inventaris sudah di-reversal dan tidak ditampilkan di laporan.");
    }

    List<TransaksiInventarisAmorLine> lines =
        amorLineRepository.findByTransaksiInventarisIdOrderByNoBulanAsc(id);
    Progress progress = Progress.fromStoredLines(header.getNominal(), lines);

    // HashSet: Pair 1 Debet sering = Pair 2 Kredit (pola amortisasi); Set.of menolak duplikat.
    Set<Long> coaIds = new HashSet<>();
    coaIds.add(header.getCoaPair1DebetId());
    coaIds.add(header.getCoaPair1KreditId());
    coaIds.add(header.getCoaPair2DebetId());
    coaIds.add(header.getCoaPair2KreditId());
    Map<Long, ChartOfAccount> coaById = loadCoaMapIds(coaIds);

    CoaSnapshot p1d = coaSnapshot(header.getCoaPair1DebetId(), coaById);
    CoaSnapshot p1k = coaSnapshot(header.getCoaPair1KreditId(), coaById);
    CoaSnapshot p2d = coaSnapshot(header.getCoaPair2DebetId(), coaById);
    CoaSnapshot p2k = coaSnapshot(header.getCoaPair2KreditId(), coaById);

    List<LaporanInventarisJadwalLineResponse> jadwal =
        lines.stream()
            .map(
                l ->
                    new LaporanInventarisJadwalLineResponse(
                        l.getId(),
                        l.getNoBulan(),
                        l.getTglJatuhTempo(),
                        l.getNominal(),
                        l.getStatus(),
                        l.getPostedAt(),
                        l.getJournalEntryId()))
            .toList();

    return new LaporanInventarisJadwalResponse(
        header.getId(),
        header.getNomorInventaris(),
        header.getJenis(),
        header.getTanggalSet(),
        header.getKeterangan(),
        header.getNominal(),
        header.getJangkaWaktuBulan(),
        AmorFlatTransaksiSupport.MODE_AMOR_FLAT,
        header.getAmorMulai(),
        amorMulaiLabel(header.getAmorMulai()),
        header.getStatus(),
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
        progress.jtoAwal(),
        progress.jtoAkhir(),
        progress.bulanKe(),
        progress.sudahDiamor(),
        progress.sisa(),
        jadwal);
  }

  private Map<Long, String> loadOtorUsernames(List<LaporanInventarisListRow> rows) {
    Set<Long> requestIds = new HashSet<>();
    for (LaporanInventarisListRow row : rows) {
      if (row.otorisasiRequestId() != null) {
        requestIds.add(row.otorisasiRequestId());
      }
    }
    if (requestIds.isEmpty()) {
      return Map.of();
    }
    Map<Long, Long> otorUserIdByRequest =
        authorizedByResolver.resolveAuthorizedByUserIds(requestIds);
    if (otorUserIdByRequest.isEmpty()) {
      return Map.of();
    }
    Set<Long> userIds = new HashSet<>(otorUserIdByRequest.values());
    Map<Long, String> usernameById = new HashMap<>();
    for (UserAccount u : userAccountRepository.findAllById(userIds)) {
      if (u.getId() != null && u.getUsername() != null && !u.getUsername().isBlank()) {
        usernameById.put(u.getId(), u.getUsername().trim());
      }
    }
    Map<Long, String> out = new HashMap<>();
    for (Map.Entry<Long, Long> e : otorUserIdByRequest.entrySet()) {
      String username = usernameById.get(e.getValue());
      out.put(
          e.getKey(),
          username == null || username.isBlank()
              ? JurnalAttributionHelper.OTOR_NONE
              : username);
    }
    return out;
  }

  private LaporanInventarisListItemResponse toListItem(
      LaporanInventarisListRow row,
      AsOfProgress asOf,
      Map<Long, ChartOfAccount> coaById,
      Map<Long, String> otorUsernameByRequestId) {
    CoaSnapshot p1d = coaSnapshot(row.coaPair1DebetId(), coaById);
    CoaSnapshot p1k = coaSnapshot(row.coaPair1KreditId(), coaById);
    CoaSnapshot p2d = coaSnapshot(row.coaPair2DebetId(), coaById);
    CoaSnapshot p2k = coaSnapshot(row.coaPair2KreditId(), coaById);

    String otorUsername = JurnalAttributionHelper.OTOR_NONE;
    if (row.userId() != null && row.otorisasiRequestId() != null) {
      String resolved = otorUsernameByRequestId.get(row.otorisasiRequestId());
      if (resolved != null && !resolved.isBlank()) {
        otorUsername = resolved;
      }
    }

    return new LaporanInventarisListItemResponse(
        row.id(),
        row.nomorInventaris(),
        row.jenis(),
        row.tanggalSet(),
        row.keterangan(),
        row.nominal(),
        row.jangkaWaktuBulan(),
        AmorFlatTransaksiSupport.MODE_AMOR_FLAT,
        row.amorMulai(),
        amorMulaiLabel(row.amorMulai()),
        asOf.jtoAwal(),
        asOf.jtoAkhir(),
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
        asOf.statusAsOf(),
        asOf.bulanKe(),
        asOf.sudahDiamor(),
        asOf.sisa(),
        asOf.susut(),
        asOf.susutAkhir(),
        row.userId(),
        row.userUsername(),
        row.userNama(),
        row.creatorHomeBranch(),
        otorUsername);
  }

  /** Home pembuat ∈ scope ML; mode {@code 000} = semua home dalam scope. */
  public static List<String> resolveCreatorHomes(String cabangFilter, List<String> mlScope) {
    if (cabangFilter == null || cabangFilter.isBlank()) {
      return List.copyOf(mlScope);
    }
    if (LaporanScopeService.KODE_KONSOL.equals(cabangFilter.trim())) {
      return List.copyOf(mlScope);
    }
    return List.of(cabangFilter.trim());
  }

  private Map<Long, List<TransaksiInventarisAmorLine>> loadAmorLines(
      List<LaporanInventarisListRow> rows) {
    if (rows.isEmpty()) {
      return Map.of();
    }
    List<Long> ids = rows.stream().map(LaporanInventarisListRow::id).toList();
    Map<Long, List<TransaksiInventarisAmorLine>> byId = new HashMap<>();
    for (TransaksiInventarisAmorLine line :
        amorLineRepository.findByTransaksiInventarisIdInOrderByNoBulanAsc(ids)) {
      byId.computeIfAbsent(line.getTransaksiInventarisId(), k -> new ArrayList<>()).add(line);
    }
    return byId;
  }

  private Map<Long, ChartOfAccount> loadCoaMap(List<LaporanInventarisListRow> rows) {
    Set<Long> ids = new HashSet<>();
    for (LaporanInventarisListRow row : rows) {
      ids.add(row.coaPair1DebetId());
      ids.add(row.coaPair1KreditId());
      ids.add(row.coaPair2DebetId());
      ids.add(row.coaPair2KreditId());
    }
    return loadCoaMapIds(ids);
  }

  private Map<Long, ChartOfAccount> loadCoaMapIds(Set<Long> ids) {
    Set<Long> clean = ids.stream().filter(id -> id != null).collect(Collectors.toSet());
    if (clean.isEmpty()) {
      return Map.of();
    }
    Map<Long, ChartOfAccount> map = new HashMap<>();
    for (ChartOfAccount c : coaRepository.findAllById(clean)) {
      map.put(c.getId(), c);
    }
    return map;
  }

  private static CoaSnapshot coaSnapshot(Long coaId, Map<Long, ChartOfAccount> coaById) {
    if (coaId == null) {
      return CoaSnapshot.EMPTY;
    }
    ChartOfAccount c = coaById.get(coaId);
    if (c == null) {
      return new CoaSnapshot(coaId, null, null);
    }
    return new CoaSnapshot(coaId, c.getKode(), c.getNama());
  }

  private static String normalizeStatusFilter(String statusRaw) {
    if (statusRaw == null || statusRaw.isBlank()) {
      return null;
    }
    String status = statusRaw.trim().toUpperCase(Locale.ROOT);
    if (!STATUS_FILTER.contains(status)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST,
          "Status tidak valid. Pilih MENUNGGU_OTOR, AKTIF, DITOLAK, SELESAI, atau kosongkan untuk semua.");
    }
    return status;
  }

  static String amorMulaiLabel(String code) {
    if (AmorMulaiMode.AKHIR_BULAN_INI.name().equals(code)) {
      return "Akhir bulan ini";
    }
    if (AmorMulaiMode.AKHIR_BULAN_BERIKUTNYA.name().equals(code)) {
      return "Akhir bulan berikutnya";
    }
    return code;
  }

  /**
   * Status header as-of posisi: penyelesaian yang sudah terjadi pada/ sebelum posisi → SELESAI;
   * header SELESAI dengan penyelesaian setelah posisi → masih AKTIF.
   */
  static String statusAsOf(String headerStatus, LocalDate tanggalPenyelesaian, LocalDate posisi) {
    if (TransaksiAmorStatuses.REVERSED.equals(headerStatus)) {
      return TransaksiAmorStatuses.REVERSED;
    }
    if (tanggalPenyelesaian != null) {
      if (!tanggalPenyelesaian.isAfter(posisi)) {
        return TransaksiAmorStatuses.SELESAI;
      }
      if (TransaksiAmorStatuses.SELESAI.equals(headerStatus)
          || TransaksiAmorStatuses.AKTIF.equals(headerStatus)) {
        return TransaksiAmorStatuses.AKTIF;
      }
    }
    return headerStatus;
  }

  /**
   * Progress list as-of posisi: susut/susutAkhir dari baris pertama/terakhir; akumulasi & sisa
   * mengikuti aturan past/today vs future projection + penyelesaian as-of.
   */
  record AsOfProgress(
      LocalDate jtoAwal,
      LocalDate jtoAkhir,
      int bulanKe,
      BigDecimal sudahDiamor,
      BigDecimal sisa,
      BigDecimal susut,
      BigDecimal susutAkhir,
      String statusAsOf) {

    static AsOfProgress empty(BigDecimal nominal, String statusAsOf) {
      BigDecimal n = nominal != null ? nominal : BigDecimal.ZERO;
      return new AsOfProgress(null, null, 0, BigDecimal.ZERO, n, null, null, statusAsOf);
    }

    static AsOfProgress compute(
        String headerStatus,
        LocalDate tanggalPenyelesaian,
        BigDecimal nominal,
        List<TransaksiInventarisAmorLine> lines,
        LocalDate posisi,
        LocalDate tanggalSistem) {
      String asOfStatus =
          LaporanInventarisService.statusAsOf(headerStatus, tanggalPenyelesaian, posisi);
      BigDecimal n = nominal != null ? nominal : BigDecimal.ZERO;

      if (TransaksiAmorStatuses.REVERSED.equals(asOfStatus)) {
        return new AsOfProgress(
            null, null, 0, BigDecimal.ZERO, BigDecimal.ZERO, null, null, asOfStatus);
      }

      if (lines == null || lines.isEmpty()) {
        if (TransaksiAmorStatuses.SELESAI.equals(asOfStatus)) {
          return new AsOfProgress(
              null, null, 0, n, BigDecimal.ZERO, null, null, asOfStatus);
        }
        return empty(n, asOfStatus);
      }

      LocalDate jtoAwal = null;
      LocalDate jtoAkhir = null;
      BigDecimal susut = null;
      BigDecimal susutAkhir = null;
      int minNo = Integer.MAX_VALUE;
      int maxNo = Integer.MIN_VALUE;

      boolean futureProjection = posisi.isAfter(tanggalSistem);
      int bulanKe = 0;
      BigDecimal sudah = BigDecimal.ZERO;

      for (TransaksiInventarisAmorLine line : lines) {
        LocalDate jt = line.getTglJatuhTempo();
        if (jt != null) {
          if (jtoAwal == null || jt.isBefore(jtoAwal)) {
            jtoAwal = jt;
          }
          if (jtoAkhir == null || jt.isAfter(jtoAkhir)) {
            jtoAkhir = jt;
          }
        }

        int no = line.getNoBulan();
        if (no < minNo) {
          minNo = no;
          susut = line.getNominal();
        }
        if (no > maxNo) {
          maxNo = no;
          susutAkhir = line.getNominal();
        }

        if (AmorLineStatuses.CANCELLED.equals(line.getStatus())) {
          continue;
        }
        if (jt == null || jt.isAfter(posisi)) {
          continue;
        }
        boolean count;
        if (futureProjection) {
          count =
              AmorLineStatuses.POSTED.equals(line.getStatus())
                  || AmorLineStatuses.PENDING.equals(line.getStatus());
        } else {
          count = AmorLineStatuses.POSTED.equals(line.getStatus());
        }
        if (count) {
          bulanKe++;
          if (line.getNominal() != null) {
            sudah = sudah.add(line.getNominal());
          }
        }
      }

      if (TransaksiAmorStatuses.SELESAI.equals(asOfStatus)) {
        return new AsOfProgress(
            jtoAwal, jtoAkhir, bulanKe, n, BigDecimal.ZERO, susut, susutAkhir, asOfStatus);
      }

      return new AsOfProgress(
          jtoAwal, jtoAkhir, bulanKe, sudah, n.subtract(sudah), susut, susutAkhir, asOfStatus);
    }
  }

  /**
   * Progress dari baris amor tersimpan (jadwal modal): bulanKe = count POSTED; sudahDiamor = sum
   * POSTED; sisa = nominal − sudahDiamor.
   */
  record Progress(
      LocalDate jtoAwal, LocalDate jtoAkhir, int bulanKe, BigDecimal sudahDiamor, BigDecimal sisa) {

    static Progress empty(BigDecimal nominal) {
      BigDecimal n = nominal != null ? nominal : BigDecimal.ZERO;
      return new Progress(null, null, 0, BigDecimal.ZERO, n);
    }

    /** Digunakan juga oleh unit test — baca status/nominal tersimpan, tidak recompute jadwal. */
    static Progress fromStoredLines(
        BigDecimal nominal, List<TransaksiInventarisAmorLine> lines) {
      if (lines == null || lines.isEmpty()) {
        return empty(nominal);
      }
      LocalDate jtoAwal = null;
      LocalDate jtoAkhir = null;
      int bulanKe = 0;
      BigDecimal sudah = BigDecimal.ZERO;
      for (TransaksiInventarisAmorLine line : lines) {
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
            sudah = sudah.add(line.getNominal());
          }
        }
      }
      BigDecimal n = nominal != null ? nominal : BigDecimal.ZERO;
      return new Progress(jtoAwal, jtoAkhir, bulanKe, sudah, n.subtract(sudah));
    }
  }

  private record CoaSnapshot(Long id, String kode, String nama) {
    static final CoaSnapshot EMPTY = new CoaSnapshot(null, null, null);
  }
}
