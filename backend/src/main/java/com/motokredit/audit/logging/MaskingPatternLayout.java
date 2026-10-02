package com.motokredit.audit.logging;

import ch.qos.logback.classic.PatternLayout;
import ch.qos.logback.classic.spi.ILoggingEvent;
import com.motokredit.audit.service.InterfaceAuditService;
import java.util.regex.Pattern;

/**
 * PatternLayout untuk Audit / Log Backend: format baris + best-effort masking nilai sensitif.
 *
 * <p>Tidak menjanjikan masking sempurna; pola utama password/token/secret/Bearer/bcrypt.
 */
public class MaskingPatternLayout extends PatternLayout {

  private static final Pattern BCRYPT =
      Pattern.compile("\\$2[aby]?\\$\\d{2}\\$[./A-Za-z0-9]{53}");

  @Override
  public String doLayout(ILoggingEvent event) {
    String formatted = super.doLayout(event);
    if (formatted == null || formatted.isEmpty()) {
      return formatted;
    }
    String masked = InterfaceAuditService.maskSensitive(formatted);
    return BCRYPT.matcher(masked).replaceAll("***");
  }
}
