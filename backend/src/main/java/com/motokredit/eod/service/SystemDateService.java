package com.motokredit.eod.service;

import com.motokredit.common.web.ApiException;
import com.motokredit.eod.domain.SystemBusinessDate;
import com.motokredit.eod.repo.SystemBusinessDateRepository;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tanggal sistem bisnis (bukan kalender server mentah). Dipakai teller, aktivasi, EOD/SOD.
 *
 * <p>Status hari: OPEN (transaksi boleh) / CLOSED (setelah EOD; wajib Start of Day).
 */
@Service
public class SystemDateService {

  private static final short SINGLETON_ID = 1;

  public static final String MSG_DAY_CLOSED =
      "Hari operasional belum dibuka. Lakukan Start of Day terlebih dahulu.";

  public static final String MSG_EOD_BUSY =
      "End of Day sedang berjalan. Transaksi sementara diblokir.";

  private final SystemBusinessDateRepository repository;

  /** Blokir mutasi konkuren selama cascade EOD (termasuk jendela OPEN singkat di hari libur). */
  private final AtomicBoolean eodBusy = new AtomicBoolean(false);

  public SystemDateService(SystemBusinessDateRepository repository) {
    this.repository = repository;
  }

  /** Ambil kunci cascade; false jika EOD lain sedang berjalan. */
  public boolean tryBeginEodBusy() {
    return eodBusy.compareAndSet(false, true);
  }

  public void endEodBusy() {
    eodBusy.set(false);
  }

  public boolean isEodBusy() {
    return eodBusy.get();
  }

  @Transactional(readOnly = true)
  public LocalDate current() {
    return requireRow().getBusinessDate();
  }

  @Transactional(readOnly = true)
  public String dayStatus() {
    return requireRow().getDayStatus();
  }

  @Transactional(readOnly = true)
  public boolean isOpen() {
    return SystemBusinessDate.DAY_OPEN.equals(dayStatus());
  }

  @Transactional(readOnly = true)
  public DaySnapshot snapshot() {
    SystemBusinessDate row = requireRow();
    return new DaySnapshot(row.getBusinessDate(), row.getDayStatus());
  }

  /**
   * Tolak mutasi transaksi/jurnal jika hari CLOSED, atau jika cascade EOD sedang berjalan
   * (hari bisa sebentar OPEN di tanggal libur).
   */
  @Transactional(readOnly = true)
  public void requireOpen() {
    if (isEodBusy()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_EOD_BUSY);
    }
    if (!isOpen()) {
      throw new ApiException(HttpStatus.CONFLICT, MSG_DAY_CLOSED);
    }
  }

  /**
   * Maju D → D+1 dan tutup hari (CLOSED) setelah EOD sukses. Transaksi baru menunggu SOD.
   */
  @Transactional
  public LocalDate advanceOneDayAndClose() {
    SystemBusinessDate row = requireRow();
    LocalDate next = row.getBusinessDate().plusDays(1);
    row.setBusinessDate(next);
    row.setDayStatus(SystemBusinessDate.DAY_CLOSED);
    row.touchUpdatedAt();
    repository.save(row);
    return next;
  }

  /** Start of Day — buka hari (CLOSED → OPEN). Tanggal tidak berubah. */
  @Transactional
  public LocalDate openDay() {
    SystemBusinessDate row = requireRow();
    if (SystemBusinessDate.DAY_OPEN.equals(row.getDayStatus())) {
      throw new ApiException(
          HttpStatus.CONFLICT, "Hari sudah dibuka. Start of Day tidak perlu diulang.");
    }
    row.setDayStatus(SystemBusinessDate.DAY_OPEN);
    row.touchUpdatedAt();
    repository.save(row);
    return row.getBusinessDate();
  }

  private SystemBusinessDate requireRow() {
    return repository
        .findById(SINGLETON_ID)
        .orElseThrow(
            () ->
                new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Tanggal sistem belum diinisialisasi. Jalankan migrasi V22."));
  }

  public record DaySnapshot(LocalDate tanggalSistem, String dayStatus) {}
}
