package com.motokredit.laporan.persediaan.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.inventaris.service.LaporanInventarisService;
import com.motokredit.laporan.persediaan.repo.LaporanPersediaanRepository;
import com.motokredit.laporan.persediaan.web.dto.LaporanPersediaanListItemResponse;
import com.motokredit.laporan.persediaan.web.dto.LaporanPersediaanListResponse;
import com.motokredit.laporan.persediaan.web.dto.LaporanPersediaanListRow;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.pembukuan.persediaan.domain.PersediaanJenis;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanFotoRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LaporanPersediaanService {

  private final LaporanPersediaanRepository laporanRepository;
  private final TransaksiPersediaanFotoRepository fotoRepository;
  private final ChartOfAccountRepository coaRepository;
  private final SystemDateService systemDateService;

  public LaporanPersediaanService(
      LaporanPersediaanRepository laporanRepository,
      TransaksiPersediaanFotoRepository fotoRepository,
      ChartOfAccountRepository coaRepository,
      SystemDateService systemDateService) {
    this.laporanRepository = laporanRepository;
    this.fotoRepository = fotoRepository;
    this.coaRepository = coaRepository;
    this.systemDateService = systemDateService;
  }

  @Transactional(readOnly = true)
  public LaporanPersediaanListResponse list(
      String jenisRaw, String statusRaw, String cabangFilter, List<String> mlScope) {
    PersediaanJenis jenis = PersediaanJenis.fromCode(jenisRaw);
    if (mlScope == null || mlScope.isEmpty()) {
      return new LaporanPersediaanListResponse(
          systemDateService.current().toString(),
          jenis.name(),
          statusLabelForResponse(statusRaw),
          List.of());
    }

    List<String> creatorHomes =
        LaporanInventarisService.resolveCreatorHomes(cabangFilter, mlScope);
    String statusFilter = normalizeStatus(statusRaw);

    List<LaporanPersediaanListRow> rows =
        laporanRepository.findList(jenis.name(), creatorHomes, statusFilter);

    Set<Long> coaIds = new HashSet<>();
    for (LaporanPersediaanListRow row : rows) {
      if (row.coaDebetId() != null) {
        coaIds.add(row.coaDebetId());
      }
      if (row.coaKreditId() != null) {
        coaIds.add(row.coaKreditId());
      }
    }
    Map<Long, String> coaLabels = loadCoaLabels(coaIds);

    List<LaporanPersediaanListItemResponse> items = new ArrayList<>(rows.size());
    for (LaporanPersediaanListRow row : rows) {
      int fotoCount = (int) fotoRepository.countByPersediaanId(row.id());
      items.add(
          new LaporanPersediaanListItemResponse(
              row.id(),
              row.jenis(),
              row.status(),
              row.harga(),
              row.tanggalSet(),
              ringkasan(row),
              row.creatorHomeBranch(),
              row.coaDebetId(),
              coaLabels.get(row.coaDebetId()),
              row.coaKreditId(),
              coaLabels.get(row.coaKreditId()),
              row.userTransaksiId(),
              row.userUsername(),
              row.userNama(),
              fotoCount));
    }
    return new LaporanPersediaanListResponse(
        systemDateService.current().toString(),
        jenis.name(),
        statusLabelForResponse(statusRaw),
        items);
  }

  private Map<Long, String> loadCoaLabels(Set<Long> ids) {
    Map<Long, String> out = new HashMap<>();
    if (ids.isEmpty()) {
      return out;
    }
    for (ChartOfAccount c : coaRepository.findAllById(ids)) {
      out.put(c.getId(), c.getKode() + " — " + c.getNama());
    }
    return out;
  }

  /** null = semua status. */
  private static String normalizeStatus(String statusRaw) {
    if (statusRaw == null || statusRaw.isBlank()) {
      return PersediaanStatus.AKTIF;
    }
    String t = statusRaw.trim().toUpperCase();
    if ("SEMUA".equals(t) || "*".equals(t)) {
      return null;
    }
    if (PersediaanStatus.AKTIF.equals(t)
        || PersediaanStatus.DIPINDAHKAN_AGUNAN.equals(t)
        || PersediaanStatus.TERJUAL.equals(t)
        || PersediaanStatus.REVERSED.equals(t)) {
      return t;
    }
    throw new ApiException(HttpStatus.BAD_REQUEST, "Status filter tidak dikenal.");
  }

  private static String statusLabelForResponse(String statusRaw) {
    String normalized = normalizeStatus(statusRaw);
    return normalized == null ? "SEMUA" : normalized;
  }

  private static String ringkasan(LaporanPersediaanListRow row) {
    if (PersediaanJenis.LAINNYA.name().equals(row.jenis())) {
      String nama = row.nama() == null || row.nama().isBlank() ? "—" : row.nama().trim();
      if (row.kuantitas() != null && row.kuantitas() > 0) {
        return nama + " (" + row.kuantitas() + ")";
      }
      return nama;
    }
    String joined =
        String.join(
            " ",
            nullToEmpty(row.jenisKendaraan()),
            nullToEmpty(row.merk()),
            nullToEmpty(row.tipe()),
            nullToEmpty(row.nomorPolisi()));
    String trimmed = joined.trim();
    return trimmed.isEmpty() ? "Kendaraan #" + row.id() : trimmed;
  }

  private static String nullToEmpty(String value) {
    return value == null ? "" : value.trim();
  }
}