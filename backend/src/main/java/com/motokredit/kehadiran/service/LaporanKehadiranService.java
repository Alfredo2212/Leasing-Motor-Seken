package com.motokredit.kehadiran.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.AccountStatus;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.auth.repo.UserAccountRepository;
import com.motokredit.common.web.ApiException;
import com.motokredit.kehadiran.domain.AbsensiRecord;
import com.motokredit.kehadiran.domain.KehadiranPoint;
import com.motokredit.kehadiran.repo.AbsensiRecordRepository;
import com.motokredit.kehadiran.repo.KehadiranPointRepository;
import com.motokredit.kehadiran.service.KehadiranCompliance.Result;
import com.motokredit.kehadiran.web.dto.LaporanKehadiranResponse;
import com.motokredit.kehadiran.web.dto.LaporanKehadiranRowResponse;
import com.motokredit.laporan.common.LaporanKehadiranCabangSupport;
import com.motokredit.master.parameter.service.ParameterService;
import java.time.LocalDate;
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
public class LaporanKehadiranService {

  private final MenuAccessService menuAccessService;
  private final AbsensiRecordRepository absensiRecordRepository;
  private final KehadiranPointRepository kehadiranPointRepository;
  private final UserAccountRepository userAccountRepository;
  private final ParameterService parameterService;

  public LaporanKehadiranService(
      MenuAccessService menuAccessService,
      AbsensiRecordRepository absensiRecordRepository,
      KehadiranPointRepository kehadiranPointRepository,
      UserAccountRepository userAccountRepository,
      ParameterService parameterService) {
    this.menuAccessService = menuAccessService;
    this.absensiRecordRepository = absensiRecordRepository;
    this.kehadiranPointRepository = kehadiranPointRepository;
    this.userAccountRepository = userAccountRepository;
    this.parameterService = parameterService;
  }

  @Transactional(readOnly = true)
  public LaporanKehadiranResponse query(
      UserAccount actor,
      LocalDate from,
      LocalDate to,
      String mode,
      Long userIdFilter,
      String cabangFilter,
      List<String> mlScope) {
    menuAccessService.requireMenu(actor, MenuCodes.LAPORAN_KEHADIRAN);
    if (mlScope == null || mlScope.isEmpty()) {
      return new LaporanKehadiranResponse(List.of());
    }
    if (from == null || to == null || to.isBefore(from)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Rentang tanggal tidak valid.");
    }
    boolean hariKerjaOnly = !"kalender".equalsIgnoreCase(mode);

    Map<String, KehadiranPoint> points = new HashMap<>();
    for (KehadiranPoint p : kehadiranPointRepository.findAll()) {
      points.put(p.getKodeCabang(), p);
    }

    List<AbsensiRecord> records =
        absensiRecordRepository.findByTanggalBetweenOrderByTanggalAscCoreUserIdAsc(from, to);
    Map<Long, UserAccount> users = new HashMap<>();
    Set<Long> userIds = new HashSet<>();
    for (UserAccount u : userAccountRepository.findAll()) {
      users.put(u.getId(), u);
      // Spek §2.9: tidak absen sama sekali tetap BERMASALAH — inklusi staf Edge aktif.
      if (u.isAksesEdge() && u.getAccountStatus() == AccountStatus.ACTIVE) {
        userIds.add(u.getId());
      }
    }
    for (AbsensiRecord r : records) {
      userIds.add(r.getCoreUserId());
    }
    if (userIdFilter != null) {
      userIds.clear();
      userIds.add(userIdFilter);
    }

    Map<String, AbsensiRecord> byKey = new HashMap<>();
    for (AbsensiRecord r : records) {
      if (userIdFilter != null && !userIdFilter.equals(r.getCoreUserId())) continue;
      byKey.put(r.getCoreUserId() + "|" + r.getTanggal(), r);
    }

    List<LaporanKehadiranRowResponse> rows = new ArrayList<>();
    for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
      boolean libur = parameterService.isLibur(d);
      if (hariKerjaOnly && libur) continue;
      for (Long uid : userIds.stream().sorted().toList()) {
        AbsensiRecord record = byKey.get(uid + "|" + d);
        // Di mode kalender + libur: tetap tampil apa adanya tanpa paksa bermasalah warna,
        // tapi keterangan tetap dari evaluate dengan isLibur=false agar jam/appeal terlihat.
        Result result =
            KehadiranCompliance.evaluate(record, d, false, false, points);
        if (!LaporanKehadiranCabangSupport.matchesTitikAbsen(record, cabangFilter, mlScope)) {
          continue;
        }
        UserAccount u = users.get(uid);
        rows.add(
            new LaporanKehadiranRowResponse(
                d,
                uid,
                u == null ? String.valueOf(uid) : u.getUsername(),
                u == null ? "" : u.getFullName(),
                result.jamDisplay(),
                record == null ? null : record.getKodeCabangMasuk(),
                record == null ? null : record.getKodeCabangPulang(),
                result.keteranganKind().name(),
                result.keteranganText()));
      }
    }
    return new LaporanKehadiranResponse(rows);
  }
}
