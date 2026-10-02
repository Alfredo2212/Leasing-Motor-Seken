package com.motokredit.audit.logging;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.LoggingEvent;
import ch.qos.logback.core.encoder.LayoutWrappingEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BackendAuditLogbackSmokeTest {

  @TempDir Path tempDir;

  @Test
  void writesDailyBackendFileWithMasking() throws Exception {
    Path auditRoot = tempDir.resolve("audit").toAbsolutePath().normalize();

    LoggerContext ctx = new LoggerContext();

    MaskingPatternLayout layout = new MaskingPatternLayout();
    layout.setContext(ctx);
    layout.setPattern("%d{yyyy-MM-dd HH:mm:ss.SSS} | level=%level | logger=%logger | msg=%msg%n%ex");
    layout.start();

    LayoutWrappingEncoder<ILoggingEvent> encoder = new LayoutWrappingEncoder<>();
    encoder.setContext(ctx);
    encoder.setCharset(StandardCharsets.UTF_8);
    encoder.setLayout(layout);
    encoder.start();

    DailyAuditBackendAppender appender = new DailyAuditBackendAppender();
    appender.setContext(ctx);
    appender.setName("AUDIT_BACKEND");
    appender.setAuditBase(auditRoot.toString());
    appender.setEncoder(encoder);
    appender.start();
    assertTrue(appender.isStarted(), "appender failed to start");

    Logger logger = ctx.getLogger("smoke.AuditBackend");
    appender.doAppend(
        new LoggingEvent(
            Logger.class.getName(),
            logger,
            Level.INFO,
            "phase4 smoke password=should-hide",
            null,
            null));
    appender.doAppend(
        new LoggingEvent(
            Logger.class.getName(), logger, Level.WARN, "phase4 warn line", null, null));

    appender.stop();

    Path file = auditRoot.resolve("backend").resolve(LocalDate.now() + ".txt");
    assertTrue(Files.isRegularFile(file), "missing " + file);

    String content = Files.readString(file);
    assertTrue(
        content.contains(" | level=INFO | logger=smoke.AuditBackend | msg="),
        () -> "unexpected content (" + content.length() + " bytes):\n[" + content + "]");
    assertTrue(content.contains("level=WARN"), () -> "unexpected content:\n[" + content + "]");
    assertTrue(content.contains("password=***"), () -> "unexpected content:\n[" + content + "]");
    assertFalse(content.contains("should-hide"), () -> "unexpected content:\n[" + content + "]");
  }
}
