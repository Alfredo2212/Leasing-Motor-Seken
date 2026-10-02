package com.motokredit.audit.logging;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.LoggingEvent;
import org.junit.jupiter.api.Test;

class MaskingPatternLayoutTest {

  @Test
  void formatsAgreedBackendLineAndMasksSensitiveValues() {
    LoggerContext context = new LoggerContext();
    Logger logger = context.getLogger("com.motokredit.test.BackendAudit");

    MaskingPatternLayout layout = new MaskingPatternLayout();
    layout.setContext(context);
    layout.setPattern("%d{yyyy-MM-dd HH:mm:ss.SSS} | level=%level | logger=%logger | msg=%msg%n%ex");
    layout.start();

    LoggingEvent event =
        new LoggingEvent(
            Logger.class.getName(),
            logger,
            Level.INFO,
            "login password=super-secret token=abc123",
            null,
            null);

    String line = layout.doLayout(event);
    layout.stop();

    assertTrue(line.contains(" | level=INFO | logger=com.motokredit.test.BackendAudit | msg="));
    assertTrue(line.contains("password=***"));
    assertTrue(line.contains("token=***"));
    assertFalse(line.contains("super-secret"));
    assertFalse(line.contains("abc123"));
  }
}
