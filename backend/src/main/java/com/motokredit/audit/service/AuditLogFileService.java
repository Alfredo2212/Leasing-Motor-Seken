package com.motokredit.audit.service;

import com.motokredit.audit.AuditLogKind;
import com.motokredit.audit.web.dto.AuditLogContentResponse;
import com.motokredit.common.web.ApiException;
import com.motokredit.debitur.config.FileStorageProperties;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Append-only audit log ke file harian UTF-8.
 *
 * <p>Layout: {@code {base}/{kind}/yyyy-MM-dd.txt}. Tanggal = {@link LocalDate#now()} (zona default
 * JVM; aplikasi memakai Asia/Jakarta via Hibernate JDBC).
 *
 * <p>GET viewer memuat seluruh file jika ≤ {@link #MAX_INLINE_BYTES}; jika lebih besar mengembalikan
 * tail byte terakhir (truncated=true). Unduh penuh selalu via {@link #download(AuditLogKind,
 * LocalDate)}.
 */
@Service
public class AuditLogFileService {

  /** Batas respons JSON inline (~512 KiB). File lebih besar → tail saja; unduh penuh tetap tersedia. */
  public static final long MAX_INLINE_BYTES = 512L * 1024;

  private static final DateTimeFormatter DAY = DateTimeFormatter.ISO_LOCAL_DATE;

  private final Path root;
  private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

  public AuditLogFileService(FileStorageProperties properties) {
    this.root = Paths.get(properties.getFileStoragePathAudit()).toAbsolutePath().normalize();
  }

  public Path resolveFile(AuditLogKind kind, LocalDate date) {
    return root.resolve(kind.folder()).resolve(DAY.format(date) + ".txt");
  }

  /** Thread-safe append satu baris (menambah newline jika belum ada). Membuat folder/file bila perlu. */
  public void appendLine(AuditLogKind kind, String line) {
    if (line == null) {
      return;
    }
    String normalized = line.endsWith("\n") ? line : line + "\n";
    LocalDate today = LocalDate.now();
    Path file = resolveFile(kind, today);
    ReentrantLock lock = locks.computeIfAbsent(file.toString(), ignored -> new ReentrantLock());
    lock.lock();
    try {
      Files.createDirectories(file.getParent());
      Files.writeString(
          file,
          normalized,
          StandardCharsets.UTF_8,
          StandardOpenOption.CREATE,
          StandardOpenOption.APPEND);
    } catch (IOException e) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Gagal menulis audit log: " + kind.folder());
    } finally {
      lock.unlock();
    }
  }

  public AuditLogContentResponse readFile(AuditLogKind kind, LocalDate date) {
    Path file = resolveFile(kind, date);
    if (!Files.isRegularFile(file)) {
      return new AuditLogContentResponse(
          kind.folder(), DAY.format(date), false, 0L, false, "", null);
    }
    try {
      long size = Files.size(file);
      if (size <= MAX_INLINE_BYTES) {
        String content = Files.readString(file, StandardCharsets.UTF_8);
        return new AuditLogContentResponse(
            kind.folder(), DAY.format(date), true, size, false, content, null);
      }
      String tail = readUtf8Tail(file, MAX_INLINE_BYTES);
      String note =
          "File terlalu besar ("
              + size
              + " byte). Menampilkan "
              + MAX_INLINE_BYTES
              + " byte terakhir. Gunakan Unduh untuk file lengkap.";
      return new AuditLogContentResponse(
          kind.folder(), DAY.format(date), true, size, true, tail, note);
    } catch (IOException e) {
      throw new ApiException(
          HttpStatus.INTERNAL_SERVER_ERROR, "Gagal membaca audit log: " + kind.folder());
    }
  }

  public Resource download(AuditLogKind kind, LocalDate date) {
    Path file = resolveFile(kind, date);
    if (!Files.isRegularFile(file)) {
      throw new ApiException(
          HttpStatus.NOT_FOUND,
          "File audit tidak ditemukan untuk tanggal " + DAY.format(date) + ".");
    }
    return new FileSystemResource(file);
  }

  public static LocalDate parseDate(String raw) {
    if (raw == null || raw.isBlank()) {
      return LocalDate.now();
    }
    try {
      return LocalDate.parse(raw.trim(), DAY);
    } catch (DateTimeParseException e) {
      throw new ApiException(
          HttpStatus.BAD_REQUEST, "Format tanggal tidak valid. Gunakan YYYY-MM-DD.");
    }
  }

  private static String readUtf8Tail(Path file, long maxBytes) throws IOException {
    long size = Files.size(file);
    long start = Math.max(0L, size - maxBytes);
    try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
      raf.seek(start);
      int len = (int) (size - start);
      byte[] buf = new byte[len];
      raf.readFully(buf);
      // Jika mulai di tengah multibyte UTF-8, skip byte tidak valid di awal
      int offset = 0;
      if (start > 0) {
        while (offset < buf.length && (buf[offset] & 0xC0) == 0x80) {
          offset++;
        }
      }
      CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder();
      decoder.onMalformedInput(CodingErrorAction.REPLACE);
      decoder.onUnmappableCharacter(CodingErrorAction.REPLACE);
      try {
        return decoder.decode(ByteBuffer.wrap(buf, offset, buf.length - offset)).toString();
      } catch (CharacterCodingException e) {
        return new String(buf, offset, buf.length - offset, StandardCharsets.UTF_8);
      }
    }
  }
}
