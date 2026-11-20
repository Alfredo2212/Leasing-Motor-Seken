package com.motokredit.laporan.persediaan.service;

import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.persediaan.web.dto.LaporanPersediaanListItemResponse;
import com.motokredit.laporan.persediaan.web.dto.LaporanPersediaanListResponse;
import com.motokredit.master.coa.domain.ChartOfAccount;
import com.motokredit.master.coa.repo.ChartOfAccountRepository;
import com.motokredit.pembukuan.persediaan.domain.PersediaanJenis;
import com.motokredit.pembukuan.persediaan.domain.PersediaanStatus;
import com.motokredit.pembukuan.persediaan.domain.TransaksiPersediaan;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanFotoRepository;
import com.motokredit.pembukuan.persediaan.repo.TransaksiPersediaanRepository;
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

  private final TransaksiPersediaanRepository persediaanRepository;
  private final TransaksiPersediaanFotoRepository fotoRepository;
  private final ChartOfAccountRepository coaRepository;
  private final UserAccountRepository userAccountRepository;
  private final SystemDateService systemDateService;

  public LaporanPersediaanService(
      TransaksiPersediaanRepository persediaanRepository,
      TransaksiPersediaanFotoRepository fotoRepository,
      ChartOfAccountRepository coaRepository,
      UserAccountRepository userAccountRepository,
      SystemDateService systemDateService) {
    this.persediaanRepository = persediaanRepository;
    this.fotoRepository = fotoRepository;
    this.coaRepository = coaRepository;
    this.userAccountRepository = userAccountRepository;
    this.systemDateService = systemDateService;
  }

  @Transactional(readOnly = true)
  public LaporanPersediaanListResponse list(String jenisRaw, String statusRaw) {
    PersediaanJenis jenis = PersediaanJenis.fromCode(jenisRaw);
    String statusFilter = normalizeStatus(statusRaw);
    List<TransaksiPersediaan> rows;
    if (statusFilter == null) {
      rows = persediaanRepository.findByJenisOrderByIdDesc(jenis.name());
    } else {
      rows = persediaanRepository.findByJenisAndStatusOrderByIdDesc(jenis.name(), statusFilter);
    }

    Set<Long> coaIds = new HashSet<>();
    Set<Long> userIds = new HashSet<>();
    for (TransaksiPersediaan row : rows) {
      if (row.getCoaDebetId() != null) {
        coaIds.add(row.getCoaDebetId());
      }
      if (row.getCoaKreditId() != null) {
        coaIds.add(row.getCoaKreditId());
      }
      if (row.getUserTransaksiId() != null) {
        userIds.add(row.getUserTransaksiId());
      }
    }
    Map<Long, String> coaLabels = loadCoaLabels(coaIds);
    Map<Long, UserAccount> users = loadUsers(userIds);

    List<LaporanPersediaanListItemResponse> items = new ArrayList<>(rows.size());
    for (TransaksiPersediaan row : rows) {
      int fotoCount = (int) fotoRepository.countByPersediaanId(row.getId());
      UserAccount user = users.get(row.getUserTransaksiId());
      items.add(
          new LaporanPersediaanListItemResponse(
              row.getId(),
              row.getJenis(),
              row.getStatus(),
              row.getHarga(),
              row.getTanggalSet(),
              ringkasan(row),
              row.getKodeCabang(),
              row.getCoaDebetId(),
              coaLabels.get(row.getCoaDebetId()),
              row.getCoaKreditId(),
              coaLabels.get(row.getCoaKreditId()),
              row.getUserTransaksiId(),
              user == null ? null : user.getUsername(),
              user == null ? null : user.getFullName(),
              fotoCount));
    }
    return new LaporanPersediaanListResponse(
        systemDateService.current().toString(),
        jenis.name(),
        statusFilter == null ? "SEMUA" : statusFilter,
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

  private Map<Long, UserAccount> loadUsers(Set<Long> ids) {
    Map<Long, UserAccount> out = new HashMap<>();
    if (ids.isEmpty()) {
      return out;
    }
    for (UserAccount u : userAccountRepository.findAllById(ids)) {
      out.put(u.getId(), u);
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
    if (PersediaanStatus.AKTIF.equals(t) || PersediaanStatus.DIPINDAHKAN_AGUNAN.equals(t)) {
      return t;
    }
    throw new ApiException(HttpStatus.BAD_REQUEST, "Status filter tidak dikenal.");
  }

  private static String ringkasan(TransaksiPersediaan row) {
    if (PersediaanJenis.LAINNYA.name().equals(row.getJenis())) {
      return row.getNama() == null ? "—" : row.getNama();
    }
    String joined =
        String.join(
            " ",
            nullToEmpty(row.getJenisKendaraan()),
            nullToEmpty(row.getMerk()),
            nullToEmpty(row.getTipe()),
            nullToEmpty(row.getNomorPolisi()));
    String trimmed = joined.trim();
    return trimmed.isEmpty() ? "Kendaraan #" + row.getId() : trimmed;
  }

  private static String nullToEmpty(String value) {
    return value == null ? "" : value.trim();
  }
}
