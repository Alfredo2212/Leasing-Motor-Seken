package com.motokredit.laporan.bdd.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.bdd.repo.LaporanBddRepository;
import com.motokredit.laporan.bdd.web.dto.LaporanBddJadwalLineResponse;
import com.motokredit.laporan.bdd.web.dto.LaporanBddJadwalResponse;
import com.motokredit.laporan.bdd.web.dto.LaporanBddListItemResponse;
import com.motokredit.laporan.bdd.web.dto.LaporanBddListResponse;
import com.motokredit.laporan.bdd.web.dto.LaporanBddListRow;
import com.motokredit.laporan.bdd.web.dto.LaporanBddProgressRow;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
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
          TransaksiAmorStatuses.DITOLAK);

  private final LaporanBddRepository laporanRepository;
  private final TransaksiBddRepository bddRepository;
  private final TransaksiBddAmorLineRepository amorLineRepository;
  private final ChartOfAccountRepository coaRepository;
  private final SystemDateService systemDateService;

  public LaporanBddService(
      LaporanBddRepository laporanRepository,
      TransaksiBddRepository bddRepository,
      TransaksiBddAmorLineRepository amorLineRepository,
      ChartOfAccountRepository coaRepository,
      SystemDateService systemDateService) {
    this.laporanRepository = laporanRepository;
    this.bddRepository = bddRepository;
    this.amorLineRepository = amorLineRepository;
    this.coaRepository = coaRepository;
    this.systemDateService = systemDateService;
  }

  /**
   * Layer 1: daftar dokumen BDD. Default {@code from}/{@code to} = tanggal sistem. Status blank =
   * semua; default AKTIF ditangani FE.
   */
  @Transactional(readOnly = true)
  public LaporanBddListResponse list(
      LocalDate from, LocalDate to, String statusRaw, Long userId, String q) {
    LocalDate tanggalSistem = systemDateService.current();
    LocalDate rangeFrom = from != null ? from : tanggalSistem;
    LocalDate rangeTo = to != null ? to : tanggalSistem;
    if (rangeFrom.isAfter(rangeTo)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Tanggal dari tidak boleh setelah tanggal sampai.");
    }

    String status = normalizeStatusFilter(statusRaw);
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    boolean qBlank = needle.isEmpty();
    String like = qBlank ? "%" : "%" + needle + "%";

    List<LaporanBddListRow> rows =
        laporanRepository.findList(rangeFrom, rangeTo, status, userId, qBlank, like);

    Map<Long, LaporanBddProgressRow> progressById = loadProgress(rows);
    Map<Long, ChartOfAccount> coaById = loadCoaMap(rows);

    List<LaporanBddListItemResponse> items =
        rows.stream().map(row -> toListItem(row, progressById.get(row.id()), coaById)).toList();

    return new LaporanBddListResponse(tanggalSistem, rangeFrom, rangeTo, items);
  }

  /**
   * Jadwal amor tersimpan (urutan no_bulan). 404 jika dokumen tidak ada.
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

    List<TransaksiBddAmorLine> lines =
        amorLineRepository.findByTransaksiBddIdOrderByNoBulanAsc(id);
    Progress progress = Progress.fromStoredLines(header.getNominal(), lines);

    Map<Long, ChartOfAccount> coaById =
        loadCoaMapIds(
            Set.of(
                header.getCoaPair1DebetId(),
                header.getCoaPair1KreditId(),
                header.getCoaPair2DebetId(),
                header.getCoaPair2KreditId()));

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

  private LaporanBddListItemResponse toListItem(
      LaporanBddListRow row,
      LaporanBddProgressRow progress,
      Map<Long, ChartOfAccount> coaById) {
    Progress p =
        progress == null
            ? Progress.empty(row.nominal())
            : Progress.fromAggregate(row.nominal(), progress);

    CoaSnapshot p1d = coaSnapshot(row.coaPair1DebetId(), coaById);
    CoaSnapshot p1k = coaSnapshot(row.coaPair1KreditId(), coaById);
    CoaSnapshot p2d = coaSnapshot(row.coaPair2DebetId(), coaById);
    CoaSnapshot p2k = coaSnapshot(row.coaPair2KreditId(), coaById);

    return new LaporanBddListItemResponse(
        row.id(),
        row.tanggalSet(),
        row.keterangan(),
        row.nominal(),
        row.jangkaWaktuBulan(),
        AmorFlatTransaksiSupport.MODE_AMOR_FLAT,
        row.amorMulai(),
        amorMulaiLabel(row.amorMulai()),
        p.jtoAwal(),
        p.jtoAkhir(),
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
        row.status(),
        p.bulanKe(),
        p.sudahDiamor(),
        p.sisa(),
        row.userId(),
        row.userUsername(),
        row.userNama());
  }

  private Map<Long, LaporanBddProgressRow> loadProgress(List<LaporanBddListRow> rows) {
    if (rows.isEmpty()) {
      return Map.of();
    }
    List<Long> ids = rows.stream().map(LaporanBddListRow::id).toList();
    return laporanRepository.findProgressByBddIds(ids).stream()
        .collect(Collectors.toMap(LaporanBddProgressRow::transaksiBddId, Function.identity()));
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
          "Status tidak valid. Pilih MENUNGGU_OTOR, AKTIF, DITOLAK, atau kosongkan untuk semua.");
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
   * Progress dari baris amor tersimpan: bulanKe = count POSTED; sudahDiamor = sum POSTED; sisa =
   * nominal − sudahDiamor.
   */
  record Progress(
      LocalDate jtoAwal, LocalDate jtoAkhir, int bulanKe, BigDecimal sudahDiamor, BigDecimal sisa) {

    static Progress empty(BigDecimal nominal) {
      BigDecimal n = nominal != null ? nominal : BigDecimal.ZERO;
      return new Progress(null, null, 0, BigDecimal.ZERO, n);
    }

    static Progress fromAggregate(BigDecimal nominal, LaporanBddProgressRow row) {
      BigDecimal n = nominal != null ? nominal : BigDecimal.ZERO;
      BigDecimal sudah = row.sudahDiamor() != null ? row.sudahDiamor() : BigDecimal.ZERO;
      return new Progress(
          row.jtoAwal(), row.jtoAkhir(), (int) row.bulanKe(), sudah, n.subtract(sudah));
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
