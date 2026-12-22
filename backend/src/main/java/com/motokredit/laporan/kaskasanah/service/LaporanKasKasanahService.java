package com.motokredit.laporan.kaskasanah.service;

import com.motokredit.accounting.service.JurnalAttributionHelper;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.KasKasanahDenominasiEodSnapshot;
import com.motokredit.eod.repo.KasKasanahDenominasiEodSnapshotRepository;
import com.motokredit.eod.service.SystemDateService;
import com.motokredit.laporan.inventaris.service.LaporanInventarisService;
import com.motokredit.laporan.kaskasanah.repo.LaporanKasKasanahRepository;
import com.motokredit.laporan.kaskasanah.web.dto.LaporanKasKasanahDenominasiItemResponse;
import com.motokredit.laporan.kaskasanah.web.dto.LaporanKasKasanahListItemResponse;
import com.motokredit.laporan.kaskasanah.web.dto.LaporanKasKasanahListResponse;
import com.motokredit.laporan.kaskasanah.web.dto.LaporanKasKasanahListRow;
import com.motokredit.laporan.kaskasanah.web.dto.LaporanKasKasanahPosisiHarianResponse;
import com.motokredit.otorisasi.service.OtorisasiAuthorizedByResolver;
import com.motokredit.transaksi.domain.KasKasanahDenominasi;
import com.motokredit.transaksi.domain.TransaksiKasKasanah;
import com.motokredit.transaksi.domain.TransaksiKasKasanahDenominasi;
import com.motokredit.transaksi.repo.KasKasanahDenominasiRepository;
import com.motokredit.transaksi.repo.TransaksiKasKasanahDenominasiRepository;
import com.motokredit.transaksi.service.KasKasanahDenominasiStokService;
import com.motokredit.transaksi.web.dto.KasKasanahDenominasiQtyResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LaporanKasKasanahService {

  public static final String MSG_SNAPSHOT_TIDAK_ADA = "Snapshot denominasi tidak ada.";

  public static final String SUMBER_LIVE = "LIVE";
  public static final String SUMBER_SNAPSHOT = "SNAPSHOT";
  public static final String SUMBER_MISSING = "MISSING";

  private static final List<String> LIST_STATUSES =
      List.of(TransaksiKasKasanah.STATUS_POSTED, TransaksiKasKasanah.STATUS_REVERSED);

  private final LaporanKasKasanahRepository laporanRepository;
  private final TransaksiKasKasanahDenominasiRepository transaksiDenominasiRepository;
  private final KasKasanahDenominasiRepository denominasiRepository;
  private final KasKasanahDenominasiEodSnapshotRepository snapshotRepository;
  private final KasKasanahDenominasiStokService stokService;
  private final SystemDateService systemDateService;
  private final OtorisasiAuthorizedByResolver authorizedByResolver;
  private final UserAccountRepository userAccountRepository;

  public LaporanKasKasanahService(
      LaporanKasKasanahRepository laporanRepository,
      TransaksiKasKasanahDenominasiRepository transaksiDenominasiRepository,
      KasKasanahDenominasiRepository denominasiRepository,
      KasKasanahDenominasiEodSnapshotRepository snapshotRepository,
      KasKasanahDenominasiStokService stokService,
      SystemDateService systemDateService,
      OtorisasiAuthorizedByResolver authorizedByResolver,
      UserAccountRepository userAccountRepository) {
    this.laporanRepository = laporanRepository;
    this.transaksiDenominasiRepository = transaksiDenominasiRepository;
    this.denominasiRepository = denominasiRepository;
    this.snapshotRepository = snapshotRepository;
    this.stokService = stokService;
    this.systemDateService = systemDateService;
    this.authorizedByResolver = authorizedByResolver;
    this.userAccountRepository = userAccountRepository;
  }

  @Transactional(readOnly = true)
  public LaporanKasKasanahListResponse list(
      LocalDate fromRaw, LocalDate toRaw, String cabangFilter, List<String> mlScope) {
    LocalDate tanggalSistem = systemDateService.current();
    LocalDate from = fromRaw != null ? fromRaw : tanggalSistem;
    LocalDate to = toRaw != null ? toRaw : tanggalSistem;
    if (from.isAfter(to)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Rentang tanggal tidak valid.");
    }

    String cabangLabel = cabangFilter == null ? "" : cabangFilter.trim();
    if (mlScope == null || mlScope.isEmpty()) {
      return new LaporanKasKasanahListResponse(
          tanggalSistem.toString(),
          from.toString(),
          to.toString(),
          cabangLabel,
          List.of(),
          List.of());
    }

    List<String> creatorHomes =
        LaporanInventarisService.resolveCreatorHomes(cabangFilter, mlScope);

    List<LaporanKasKasanahListRow> rows =
        laporanRepository.findList(from, to, LIST_STATUSES, creatorHomes);
    Map<Long, List<LaporanKasKasanahDenominasiItemResponse>> denomByTrx =
        loadDenominasiByTransaksi(rows);
    Map<Long, String> otorUsernameByRequestId = loadOtorUsernames(rows);

    List<LaporanKasKasanahListItemResponse> items = new ArrayList<>(rows.size());
    for (LaporanKasKasanahListRow row : rows) {
      items.add(toItem(row, denomByTrx, otorUsernameByRequestId));
    }

    List<LaporanKasKasanahPosisiHarianResponse> posisi =
        buildPosisiHarian(from, to, tanggalSistem, creatorHomes);

    return new LaporanKasKasanahListResponse(
        tanggalSistem.toString(),
        from.toString(),
        to.toString(),
        cabangLabel,
        items,
        posisi);
  }

  private List<LaporanKasKasanahPosisiHarianResponse> buildPosisiHarian(
      LocalDate from, LocalDate to, LocalDate tanggalSistem, List<String> cabangs) {
    List<LaporanKasKasanahPosisiHarianResponse> out = new ArrayList<>();
    for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
      out.add(posisiUntukTanggal(d, tanggalSistem, cabangs));
    }
    return out;
  }

  private LaporanKasKasanahPosisiHarianResponse posisiUntukTanggal(
      LocalDate tanggal, LocalDate tanggalSistem, List<String> cabangs) {
    if (tanggal.equals(tanggalSistem)) {
      return posisiLive(tanggal, cabangs);
    }
    if (tanggal.isAfter(tanggalSistem) || !snapshotRepository.existsByBusinessDate(tanggal)) {
      return new LaporanKasKasanahPosisiHarianResponse(
          tanggal.toString(), SUMBER_MISSING, MSG_SNAPSHOT_TIDAK_ADA, BigDecimal.ZERO, List.of());
    }
    return posisiSnapshot(tanggal, cabangs);
  }

  private LaporanKasKasanahPosisiHarianResponse posisiLive(LocalDate tanggal, List<String> cabangs) {
    Map<Integer, Integer> qtyByPecahan = new TreeMap<>(java.util.Collections.reverseOrder());
    for (KasKasanahDenominasi pecahan : denominasiRepository.findAllByOrderByNilaiDesc()) {
      qtyByPecahan.put(pecahan.getNilai(), 0);
    }
    for (String kode : cabangs) {
      for (KasKasanahDenominasiQtyResponse row : stokService.bacaQtyCabang(kode)) {
        qtyByPecahan.merge(row.nilai(), row.qty(), Integer::sum);
      }
    }
    return toPosisi(tanggal, SUMBER_LIVE, null, qtyByPecahan);
  }

  private LaporanKasKasanahPosisiHarianResponse posisiSnapshot(
      LocalDate tanggal, List<String> cabangs) {
    Map<Integer, Integer> qtyByPecahan = new TreeMap<>(java.util.Collections.reverseOrder());
    for (KasKasanahDenominasi pecahan : denominasiRepository.findAllByOrderByNilaiDesc()) {
      qtyByPecahan.put(pecahan.getNilai(), 0);
    }
    List<KasKasanahDenominasiEodSnapshot> snaps =
        snapshotRepository.findByBusinessDateAndKodeCabangInOrderByPecahanDesc(tanggal, cabangs);
    for (KasKasanahDenominasiEodSnapshot snap : snaps) {
      if (snap == null) {
        continue;
      }
      qtyByPecahan.merge(snap.getPecahan(), snap.getQty(), Integer::sum);
    }
    return toPosisi(tanggal, SUMBER_SNAPSHOT, null, qtyByPecahan);
  }

  private static LaporanKasKasanahPosisiHarianResponse toPosisi(
      LocalDate tanggal,
      String sumber,
      String warning,
      Map<Integer, Integer> qtyByPecahan) {
    List<LaporanKasKasanahDenominasiItemResponse> pecahan = new ArrayList<>();
    BigDecimal total = BigDecimal.ZERO;
    for (Map.Entry<Integer, Integer> e : qtyByPecahan.entrySet()) {
      int nilai = e.getKey();
      int qty = e.getValue() == null ? 0 : e.getValue();
      pecahan.add(new LaporanKasKasanahDenominasiItemResponse(nilai, qty));
      total = total.add(BigDecimal.valueOf(nilai).multiply(BigDecimal.valueOf(qty)));
    }
    return new LaporanKasKasanahPosisiHarianResponse(
        tanggal.toString(), sumber, warning, total, pecahan);
  }

  private Map<Long, List<LaporanKasKasanahDenominasiItemResponse>> loadDenominasiByTransaksi(
      List<LaporanKasKasanahListRow> rows) {
    if (rows.isEmpty()) {
      return Map.of();
    }
    List<Long> ids = rows.stream().map(LaporanKasKasanahListRow::id).toList();
    Map<Long, List<LaporanKasKasanahDenominasiItemResponse>> byId = new HashMap<>();
    for (TransaksiKasKasanahDenominasi line :
        transaksiDenominasiRepository.findByTransaksiIdInOrderByPecahanDesc(ids)) {
      byId.computeIfAbsent(line.getTransaksiId(), k -> new ArrayList<>())
          .add(new LaporanKasKasanahDenominasiItemResponse(line.getPecahan(), line.getQty()));
    }
    return byId;
  }

  private Map<Long, String> loadOtorUsernames(List<LaporanKasKasanahListRow> rows) {
    Set<Long> requestIds = new HashSet<>();
    for (LaporanKasKasanahListRow row : rows) {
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

  private static LaporanKasKasanahListItemResponse toItem(
      LaporanKasKasanahListRow row,
      Map<Long, List<LaporanKasKasanahDenominasiItemResponse>> denomByTrx,
      Map<Long, String> otorUsernameByRequestId) {
    String otorUsername = JurnalAttributionHelper.OTOR_NONE;
    if (row.otorisasiRequestId() != null) {
      String resolved = otorUsernameByRequestId.get(row.otorisasiRequestId());
      if (resolved != null && !resolved.isBlank()) {
        otorUsername = resolved;
      }
    }
    return new LaporanKasKasanahListItemResponse(
        row.id(),
        row.kodeTransaksi(),
        row.tanggalTransaksi() == null ? null : row.tanggalTransaksi().toString(),
        row.createdAt() == null ? null : row.createdAt().toString(),
        row.jenis(),
        jenisLabel(row.jenis()),
        row.txnCode(),
        row.nominal(),
        row.keterangan(),
        row.status(),
        row.kodeCabang(),
        row.userTransaksiId(),
        row.userUsername(),
        row.userNama(),
        otorUsername,
        denomByTrx.getOrDefault(row.id(), List.of()));
  }

  private static String jenisLabel(String jenis) {
    if (TransaksiKasKasanah.JENIS_PENERIMAAN.equals(jenis)) {
      return "Penerimaan";
    }
    if (TransaksiKasKasanah.JENIS_PENGEMBALIAN.equals(jenis)) {
      return "Pengembalian";
    }
    return jenis == null ? "" : jenis;
  }
}
