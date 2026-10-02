package com.motokredit.audit.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import ch.qos.logback.core.encoder.Encoder;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Append-only harian ke {@code {auditBase}/backend/yyyy-MM-dd.txt}.
 *
 * <p>Custom appender (bukan {@code RollingFileAppender} + {@code %d}) agar path absolut Windows
 * ({@code C:/...}) aman. Tidak menghapus file lama. Tanggal = {@link LocalDate#now()} (zona
 * default JVM), selaras {@code AuditLogFileService}.
 *
 * <p>Error I/O dilaporkan via Logback StatusManager ({@code addError}) — tidak lewat SLF4J agar
 * tidak rekursif.
 */
public class DailyAuditBackendAppender extends AppenderBase<ILoggingEvent> {

  private static final DateTimeFormatter DAY = DateTimeFormatter.ISO_LOCAL_DATE;

  private String auditBase = "./data/audit";
  private Encoder<ILoggingEvent> encoder;
  private final Object lock = new Object();
  private String currentDay;
  private OutputStream outputStream;

  public void setAuditBase(String auditBase) {
    if (auditBase != null && !auditBase.isBlank()) {
      this.auditBase = auditBase.trim();
    }
  }

  public String getAuditBase() {
    return auditBase;
  }

  public void setEncoder(Encoder<ILoggingEvent> encoder) {
    this.encoder = encoder;
  }

  public Encoder<ILoggingEvent> getEncoder() {
    return encoder;
  }

  @Override
  public void start() {
    if (encoder == null) {
      addError("Encoder belum diset pada DailyAuditBackendAppender [" + getName() + "]");
      return;
    }
    if (encoder.getContext() == null && getContext() != null) {
      encoder.setContext(getContext());
    }
    if (!encoder.isStarted()) {
      encoder.start();
    }
    try {
      openForToday();
    } catch (IOException e) {
      addError("Gagal membuka file audit backend: " + e.getMessage(), e);
      return;
    }
    super.start();
  }

  @Override
  public void stop() {
    synchronized (lock) {
      closeStream();
      currentDay = null;
    }
    // Encoder di-stop oleh lifecycle Logback (nested component), bukan di sini.
    super.stop();
  }

  @Override
  protected void append(ILoggingEvent event) {
    if (!isStarted() || event == null) {
      return;
    }
    byte[] bytes;
    try {
      bytes = encoder.encode(event);
    } catch (RuntimeException e) {
      addError("Gagal encode event audit backend", e);
      return;
    }
    if (bytes == null || bytes.length == 0) {
      return;
    }
    synchronized (lock) {
      try {
        ensureTodayOpen();
        outputStream.write(bytes);
        outputStream.flush();
      } catch (IOException e) {
        addError("Gagal menulis audit backend: " + e.getMessage(), e);
      }
    }
  }

  private void ensureTodayOpen() throws IOException {
    String today = DAY.format(LocalDate.now());
    if (today.equals(currentDay) && outputStream != null) {
      return;
    }
    openForToday();
  }

  private void openForToday() throws IOException {
    String today = DAY.format(LocalDate.now());
    Path file =
        Paths.get(auditBase).toAbsolutePath().normalize().resolve("backend").resolve(today + ".txt");
    Files.createDirectories(file.getParent());
    closeStream();
    outputStream =
        new BufferedOutputStream(
            Files.newOutputStream(file, StandardOpenOption.CREATE, StandardOpenOption.APPEND),
            8192);
    currentDay = today;
  }

  private void closeStream() {
    if (outputStream == null) {
      return;
    }
    try {
      outputStream.flush();
    } catch (IOException ignored) {
      // best-effort
    }
    try {
      outputStream.close();
    } catch (IOException e) {
      addWarn("Gagal menutup file audit backend");
    }
    outputStream = null;
  }
}
