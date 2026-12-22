package com.motokredit.laporan.bdd.service;

import com.motokredit.accounting.service.JurnalAttributionHelper;
import com.motokredit.laporan.inventaris.service.LaporanInventarisService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.bdd.repo.LaporanBddRepository;
import com.motokredit.laporan.bdd.web.dto.LaporanBddJadwalLineResponse;
import com.motokredit.laporan.bdd.web.dto.LaporanBddJadwalResponse;
import com.motokredit.laporan.bdd.web.dto.LaporanBddListItemResponse;
import com.motokredit.laporan.bdd.web.dto.LaporanBddListResponse;
import com.motokredit.laporan.bdd.web.dto.LaporanBddListRow;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.pembukuan.amor.AmorLineStatuses;
import com.motokredit.pembukuan.amor.AmorMulaiMode;
import com.motokredit.pembukuan.amor.TransaksiAmorStatuses;
import com.motokredit.pembukuan.amor.service.AmorFlatTransaksiSupport;
import com.motokredit.pembukuan.bdd.domain.TransaksiBdd;
import com.motokredit.pembukuan.bdd.domain.TransaksiBddAmorLine;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddAmorLineRepository;
import com.motokredit.pembukuan.bdd.repo.TransaksiBddRepository;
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
public class LaporanBddService {

  private static final Set<String> STATUS_FILTER =
      Set.of(
          TransaksiAmorStatuses.MENUNGGU_OTOR,
          TransaksiAmorStatuses.AKTIF,
          TransaksiAmorStatuses.DITOLAK,
          TransaksiAmorStatuses.SELESAI);

  private final LaporanBddRepository laporanRepository;
  private final TransaksiBddRepository bddRepository;
  private final TransaksiBddAmorLineRepository amorLineRepository;
  private final ChartOfAccountRepository coaRepository;
  private final SystemDateService systemDateService;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final UserAccountRepository userAccountRepository;

  public LaporanBddService(
      LaporanBddRepository laporanRepository,
      TransaksiBddRepository bddRepository,
      TransaksiBddAmorLineRepository amorLineRepository,
      ChartOfAccountRepository coaRepository,
      SystemDateService systemDateService,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      UserAccountRepository userAccountRepository) {
    this.laporanRepository = laporanRepository;
    this.bddRepository = bddRepository;
    this.amorLineRepository = amorLineRepository;
    this.coaRepository = coaRepository;
    this.systemDateService = systemDateService;
    this.authorizedByResolver = authorizedByResolver;
    this.userAccountRepository = userAccountRepository;
  }

  /**
   * Layer 1: daftar dokumen BDD. Filter {@code tanggal_set <= posisi}. Default posisi = tanggal
   * sistem. Status blank = semua; filter membandingkan status as-of ({@code tanggal_selesai}).
   *
   * <p>Completion as-of bersifat otoritatif lewat {@code tanggal_selesai}: proyeksi future hanya
   * mempengaruhi jumlah (akumulasi/sisa), bukan status SELESAI palsu sebelum EOD flip.
   */
  @Transactional(readOnly = true)
  public LaporanBddListResponse list(
      LocalDate posisi,
      String statusRaw,
      Long userId,
      String q,
      String cabangFilter,
      List<String> mlScope) {
    LocalDate tanggalSistem = systemDateService.current();
    LocalDate posisiEfektif = posisi != null ? posisi : tanggalSistem;

    if (mlScope == null || mlScope.isEmpty()) {
      return new LaporanBddListResponse(tanggalSistem, posisiEfektif, List.of());
    }

    List<String> creatorHomes =
        LaporanInventarisService.resolveCreatorHomes(cabangFilter, mlScope);

    String statusFilter = normalizeStatusFilter(statusRaw);
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    boolean qBlank = needle.isEmpty();
    String like = qBlank ? "%" : "%" + needle + "%";

    List<LaporanBddListRow> rows =
        laporanRepository.findList(posisiEfektif, creatorHomes, userId, qBlank, like);

    Map<Long, List<TransaksiBddAmorLine>> linesById = loadAmorLines(rows);
    Map<Long, ChartOfAccount> coaById = loadCoaMap(rows);
    Map<Long, String> otorUsernameByRequestId = loadOtorUsernames(rows);

    List<LaporanBddListItemResponse> items = new ArrayList<>();
    for (LaporanBddListRow row : rows) {
      AsOfProgress asOf =
          AsOfProgress.compute(
              row.status(),
              row.tanggalSelesai(),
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

    return new LaporanBddListResponse(tanggalSistem, posisiEfektif, items);
  }

  /**
   * Jadwal amor tersimpan (urutan no_bulan). 404 jika dokumen tidak ada. Ringkasan progress di
   * sini tetap dari baris POSTED tersimpan (bukan simulasi as-of).
   */
  @Transactional(readOnly = true)
  public LaporanBddJadwalResponse jadwal(Long id) {
    if (id == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Id BDD wajib diisi.");
    }
    TransaksiBdd header =
        bddRepository
            .findById(id)
            .orElseThrow(
                () -> new ApiException(HttpStatus.NOT_FOUND, "Dokumen BDD tidak ditemukan."));
    if (TransaksiAmorStatuses.REVERSED.equals(header.getStatus())) {
      throw new ApiException(
          HttpStatus.NOT_FOUND, "Dokumen BDD sudah di-reversal dan tidak ditampilkan di laporan.");
    }

    List<TransaksiBddAmorLine> lines =
        amorLineRepository.findByTransaksiBddIdOrderByNoBulanAsc(id);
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

    List<LaporanBddJadwalLineResponse> jadwal =
        lines.stream()
            .map(
                l ->
                    new LaporanBddJadwalLineResponse(
                        l.getId(),
                        l.getNoBulan(),
                        l.getTglJatuhTempo(),
                        l.getNominal(),
                        l.getStatus(),
                        l.getPostedAt(),
                        l.getJournalEntryId()))
            .toList();

    return new LaporanBddJadwalResponse(
        header.getId(),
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

  private Map<Long, String> loadOtorUsernames(List<LaporanBddListRow> rows) {
    Set<Long> requestIds = new HashSet<>();
    for (LaporanBddListRow row : rows) {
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

  private LaporanBddListItemResponse toListItem(
      LaporanBddListRow row,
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

    return new LaporanBddListItemResponse(
        row.id(),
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

  private Map<Long, List<TransaksiBddAmorLine>> loadAmorLines(List<LaporanBddListRow> rows) {
    if (rows.isEmpty()) {
      return Map.of();
    }
    List<Long> ids = rows.stream().map(LaporanBddListRow::id).toList();
    Map<Long, List<TransaksiBddAmorLine>> byId = new HashMap<>();
    for (TransaksiBddAmorLine line :
        amorLineRepository.findByTransaksiBddIdInOrderByNoBulanAsc(ids)) {
      byId.computeIfAbsent(line.getTransaksiBddId(), k -> new ArrayList<>()).add(line);
    }
    return byId;
  }

  private Map<Long, ChartOfAccount> loadCoaMap(List<LaporanBddListRow> rows) {
    Set<Long> ids = new HashSet<>();
    for (LaporanBddListRow row : rows) {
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
   * Status header as-of posisi. Otoritatif: {@code tanggal_selesai}. Jika header sudah SELESAI
   * tetapi {@code tanggal_selesai} null (edge backfill), pakai {@code maxJtoFallback}.
   */
  static String statusAsOf(
      String headerStatus,
      LocalDate tanggalSelesai,
      LocalDate posisi,
      LocalDate maxJtoFallback) {
    if (TransaksiAmorStatuses.REVERSED.equals(headerStatus)) {
      return TransaksiAmorStatuses.REVERSED;
    }
    LocalDate selesaiDate = tanggalSelesai;
    if (selesaiDate == null
        && TransaksiAmorStatuses.SELESAI.equals(headerStatus)
        && maxJtoFallback != null) {
      selesaiDate = maxJtoFallback;
    }
    if (selesaiDate != null) {
      if (!selesaiDate.isAfter(posisi)) {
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
   * mengikuti aturan past/today vs future projection + selesai as-of. Tidak ada residu Rp1 —
   * Σ jadwal = nominal.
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
        LocalDate tanggalSelesai,
        BigDecimal nominal,
        List<TransaksiBddAmorLine> lines,
        LocalDate posisi,
        LocalDate tanggalSistem) {
      BigDecimal n = nominal != null ? nominal : BigDecimal.ZERO;

      if (TransaksiAmorStatuses.REVERSED.equals(headerStatus)) {
        return new AsOfProgress(
            null, null, 0, BigDecimal.ZERO, BigDecimal.ZERO, null, null, TransaksiAmorStatuses.REVERSED);
      }

      if (lines == null || lines.isEmpty()) {
        String asOfStatus = LaporanBddService.statusAsOf(headerStatus, tanggalSelesai, posisi, null);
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

      for (TransaksiBddAmorLine line : lines) {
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

      String asOfStatus =
          LaporanBddService.statusAsOf(headerStatus, tanggalSelesai, posisi, jtoAkhir);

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
    static Progress fromStoredLines(BigDecimal nominal, List<TransaksiBddAmorLine> lines) {
      if (lines == null || lines.isEmpty()) {
        return empty(nominal);
      }
      LocalDate jtoAwal = null;
      LocalDate jtoAkhir = null;
      int bulanKe = 0;
      BigDecimal sudah = BigDecimal.ZERO;
      for (TransaksiBddAmorLine line : lines) {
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
