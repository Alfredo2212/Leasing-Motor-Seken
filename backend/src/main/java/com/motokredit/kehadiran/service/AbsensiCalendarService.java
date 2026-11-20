package com.motokredit.kehadiran.service;

import com.motokredit.auth.domain.UserAccount;
import com.motokredit.common.web.ApiException;
import com.motokredit.kehadiran.domain.AbsensiRecord;
import com.motokredit.kehadiran.domain.KehadiranPoint;
import com.motokredit.kehadiran.repo.AbsensiRecordRepository;
import com.motokredit.kehadiran.repo.KehadiranPointRepository;
import com.motokredit.kehadiran.service.KehadiranCompliance.Result;
import com.motokredit.kehadiran.web.dto.AbsensiAppealMutationResponse;
import com.motokredit.kehadiran.web.dto.CalendarAbsensiItemResponse;
import com.motokredit.kehadiran.web.dto.CalendarAbsensiResponse;
import com.motokredit.kehadiran.web.dto.UpdateAbsensiAppealRequest;
import com.motokredit.master.parameter.service.ParameterService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AbsensiCalendarService {

  private final AbsensiRecordRepository absensiRecordRepository;
  private final KehadiranPointRepository kehadiranPointRepository;
  private final ParameterService parameterService;

  public AbsensiCalendarService(
      AbsensiRecordRepository absensiRecordRepository,
      KehadiranPointRepository kehadiranPointRepository,
      ParameterService parameterService) {
    this.absensiRecordRepository = absensiRecordRepository;
    this.kehadiranPointRepository = kehadiranPointRepository;
    this.parameterService = parameterService;
  }

  @Transactional(readOnly = true)
  public CalendarAbsensiResponse listMine(UserAccount user, LocalDate from, LocalDate to) {
    if (from == null || to == null || to.isBefore(from)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Rentang tanggal tidak valid.");
    }
    Map<String, KehadiranPoint> points = loadPoints();
    Map<LocalDate, AbsensiRecord> byDate = new HashMap<>();
    for (AbsensiRecord r :
        absensiRecordRepository.findByCoreUserIdAndTanggalBetweenOrderByTanggalAsc(
            user.getId(), from, to)) {
      byDate.put(r.getTanggal(), r);
    }
    LocalDate today = LocalDate.now(KehadiranCompliance.ZONE_WIB);
    List<CalendarAbsensiItemResponse> days = new ArrayList<>();
    for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
      AbsensiRecord record = byDate.get(d);
      boolean libur = parameterService.isLibur(d);
      boolean isToday = d.equals(today);
      // Warna hanya hari kerja lewat; absensi boleh kosong di hari lewat → tetap evaluate
      if (libur || isToday || d.isAfter(today)) {
        days.add(
            new CalendarAbsensiItemResponse(
                d,
                KehadiranCompliance.formatJam(record),
                "NONE",
                false,
                record != null && notBlank(record.getAppealText()),
                record == null ? null : record.getAppealText()));
        continue;
      }
      // Hanya warnai bila hari kerja lewat (ada atau tidak ada record)
      Result result = KehadiranCompliance.evaluate(record, d, false, false, points);
      days.add(
          new CalendarAbsensiItemResponse(
              d,
              result.jamDisplay(),
              result.color().name(),
              result.bermasalah(),
              result.keteranganKind() == KehadiranCompliance.KeteranganKind.APPEAL,
              record == null ? null : record.getAppealText()));
    }
    return new CalendarAbsensiResponse(days);
  }

  @Transactional
  public AbsensiAppealMutationResponse saveAppeal(
      UserAccount user, LocalDate date, UpdateAbsensiAppealRequest request) {
    LocalDate today = LocalDate.now(KehadiranCompliance.ZONE_WIB);
    if (date == null || !date.isBefore(today)) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Appeal hanya untuk hari kerja yang sudah lewat.");
    }
    if (parameterService.isLibur(date)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Hari libur tidak memakai warna/appeal.");
    }
    Map<String, KehadiranPoint> points = loadPoints();
    AbsensiRecord record =
        absensiRecordRepository
            .findByCoreUserIdAndTanggal(user.getId(), date)
            .orElseGet(() -> new AbsensiRecord(user.getId(), date));
    Result before = KehadiranCompliance.evaluate(record, date, false, false, points);
    // Double-click sel merah: bermasalah tanpa appeal. Izinkan juga update appeal kuning.
    if (!before.bermasalah()) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Appeal hanya untuk tanggal bermasalah (sel merah).");
    }
    record.setAppealText(request.appealText().trim());
    AbsensiRecord saved = absensiRecordRepository.save(record);
    Result after = KehadiranCompliance.evaluate(saved, date, false, false, points);
    return new AbsensiAppealMutationResponse(
        "Appeal absensi disimpan.",
        new CalendarAbsensiItemResponse(
            date,
            after.jamDisplay(),
            after.color().name(),
            after.bermasalah(),
            true,
            saved.getAppealText()));
  }

  private Map<String, KehadiranPoint> loadPoints() {
    Map<String, KehadiranPoint> map = new HashMap<>();
    for (KehadiranPoint p : kehadiranPointRepository.findAll()) {
      map.put(p.getKodeCabang(), p);
    }
    return map;
  }

  private static boolean notBlank(String s) {
    return s != null && !s.trim().isEmpty();
  }
}
