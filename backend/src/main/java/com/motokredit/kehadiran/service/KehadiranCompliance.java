package com.motokredit.kehadiran.service;

import com.motokredit.kehadiran.domain.AbsensiRecord;
import com.motokredit.kehadiran.domain.KehadiranPoint;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Map;

/** Status kepatuhan absensi vs jam titik match (EDGE §2.9). */
public final class KehadiranCompliance {

  public static final ZoneId ZONE_WIB = ZoneId.of("Asia/Jakarta");

  public enum Color {
    NONE,
    GREEN,
    RED,
    YELLOW
  }

  public enum KeteranganKind {
    OK,
    APPEAL,
    BERMASALAH,
    EMPTY
  }

  public record Result(
      Color color,
      KeteranganKind keteranganKind,
      String keteranganText,
      boolean bermasalah,
      String jamDisplay) {}

  private KehadiranCompliance() {}

  public static Result evaluate(
      AbsensiRecord record,
      LocalDate tanggal,
      boolean isLibur,
      boolean isToday,
      Map<String, KehadiranPoint> pointsByKode) {
    String jamDisplay = formatJam(record);
    if (isLibur || isToday) {
      return new Result(Color.NONE, KeteranganKind.EMPTY, "", false, jamDisplay);
    }

    boolean bermasalah = isBermasalah(record, pointsByKode);
    String appeal = record == null ? null : blankToNull(record.getAppealText());
    if (!bermasalah) {
      return new Result(Color.GREEN, KeteranganKind.OK, "OK", false, jamDisplay);
    }
    if (appeal != null) {
      return new Result(Color.YELLOW, KeteranganKind.APPEAL, appeal, true, jamDisplay);
    }
    return new Result(Color.RED, KeteranganKind.BERMASALAH, "BERMASALAH", true, jamDisplay);
  }

  public static boolean isBermasalah(
      AbsensiRecord record, Map<String, KehadiranPoint> pointsByKode) {
    if (record == null || record.getMasukAt() == null) {
      return true;
    }
    LocalTime masuk = LocalTime.ofInstant(record.getMasukAt(), ZONE_WIB);
    KehadiranPoint masukPoint =
        pointsByKode.get(
            record.getKodeCabangMasuk() == null ? "" : record.getKodeCabangMasuk());
    LocalTime jamMasuk =
        masukPoint != null ? masukPoint.getJamMasuk() : LocalTime.of(8, 0);
    if (masuk.isAfter(jamMasuk)) {
      return true;
    }
    if (record.getPulangAt() == null) {
      return true;
    }
    LocalTime pulang = LocalTime.ofInstant(record.getPulangAt(), ZONE_WIB);
    KehadiranPoint pulangPoint =
        pointsByKode.get(
            record.getKodeCabangPulang() == null ? "" : record.getKodeCabangPulang());
    LocalTime jamPulang =
        pulangPoint != null ? pulangPoint.getJamPulang() : LocalTime.of(17, 0);
    return pulang.isBefore(jamPulang);
  }

  public static String formatJam(AbsensiRecord record) {
    if (record == null) {
      return "- -";
    }
    String masuk =
        record.getMasukAt() == null
            ? "-"
            : LocalTime.ofInstant(record.getMasukAt(), ZONE_WIB).toString().substring(0, 5);
    String pulang =
        record.getPulangAt() == null
            ? "-"
            : LocalTime.ofInstant(record.getPulangAt(), ZONE_WIB).toString().substring(0, 5);
    return masuk + " - " + pulang;
  }

  private static String blankToNull(String s) {
    if (s == null) return null;
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }
}
