package com.motokredit.backup.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

/** Runner default: {@link ProcessBuilder} + environment (mis. {@code PGPASSWORD}). */
@Component
class ProcessBuilderPsqlRunner implements PsqlRunner {

  @Override
  public int run(
      List<String> command, Map<String, String> environment, StringBuilder stderrOut)
      throws IOException, InterruptedException {
    ProcessBuilder pb = new ProcessBuilder(command);
    pb.redirectErrorStream(false);
    if (environment != null && !environment.isEmpty()) {
      pb.environment().putAll(environment);
    }

    Process process = pb.start();
    ExecutorService pump = Executors.newFixedThreadPool(2);
    try {
      // stdin tidak dipakai (SQL lewat -f); tutup agar psql tidak menunggu input.
      OutputStream stdin = process.getOutputStream();
      stdin.close();

      Future<?> stdoutDrain =
          pump.submit(
              () -> {
                try (InputStream in = process.getInputStream()) {
                  in.transferTo(OutputStream.nullOutputStream());
                } catch (IOException ex) {
                  throw new UncheckedIOException(ex);
                }
              });
      Future<?> stderrCopy =
          pump.submit(
              () -> {
                try {
                  readAll(process.getErrorStream(), stderrOut);
                } catch (IOException ex) {
                  throw new UncheckedIOException(ex);
                }
              });

      int exit = process.waitFor();
      try {
        stdoutDrain.get(5, TimeUnit.MINUTES);
        stderrCopy.get(30, TimeUnit.SECONDS);
      } catch (InterruptedException ex) {
        process.destroyForcibly();
        Thread.currentThread().interrupt();
        throw ex;
      } catch (Exception ex) {
        process.destroyForcibly();
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
        if (cause instanceof UncheckedIOException uio) {
          throw uio.getCause();
        }
        if (cause instanceof IOException io) {
          throw io;
        }
        throw new IOException("Gagal menunggu proses psql: " + cause.getMessage(), cause);
      }
      return exit;
    } catch (InterruptedException ex) {
      process.destroyForcibly();
      Thread.currentThread().interrupt();
      throw ex;
    } finally {
      pump.shutdownNow();
    }
  }

  private static void readAll(InputStream in, StringBuilder into) throws IOException {
    byte[] buf = in.readAllBytes();
    if (buf.length > 0) {
      into.append(new String(buf, StandardCharsets.UTF_8));
    }
  }
}
