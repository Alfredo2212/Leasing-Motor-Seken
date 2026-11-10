package com.motokredit.backup.service;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Menjalankan proses {@code psql} untuk restore SQL (diabstraksi agar unit test bisa mock).
 */
@FunctionalInterface
interface PsqlRunner {

  /**
   * Jalankan perintah restore; kembalikan exit code.
   *
   * @param stderrOut diisi isi stderr (boleh kosong); stdout diabaikan kecuali digabung runner
   */
  int run(List<String> command, Map<String, String> environment, StringBuilder stderrOut)
      throws IOException, InterruptedException;
}
