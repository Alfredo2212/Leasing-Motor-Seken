package com.motokredit.backup.service;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;

/**
 * Menjalankan proses {@code pg_dump} (diabstraksi agar unit test bisa mock Process).
 */
@FunctionalInterface
interface PgDumpRunner {

  /**
   * Jalankan perintah dump; salin stdout ke {@code stdoutSink}; kembalikan exit code.
   *
   * @param stderrOut diisi isi stderr (boleh kosong)
   */
  int run(
      List<String> command,
      Map<String, String> environment,
      OutputStream stdoutSink,
      StringBuilder stderrOut)
      throws IOException, InterruptedException;
}
