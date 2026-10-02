package com.motokredit.audit.service;

import com.motokredit.audit.AuditLogKind;
import com.motokredit.auth.audit.SecurityAuditService;
import com.motokredit.auth.security.AppUserDetails;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;
import net.ttddyy.dsproxy.ExecutionInfo;
import net.ttddyy.dsproxy.QueryInfo;
import net.ttddyy.dsproxy.listener.QueryExecutionListener;
import net.ttddyy.dsproxy.proxy.ParameterSetOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Menulis setiap SQL (termasuk SELECT) ke file audit database harian.
 *
 * <p>Format: {@code ts | user=... | ip=... | sql=... | params=[...]}
 *
 * <p>Append ke disk dilakukan oleh satu worker async ({@code audit-database-writer}) agar thread
 * request/JDBC tidak diblokir I/O. Urutan antar event dijaga FIFO selama antrian tidak penuh; jika
 * penuh, event terbaru di-drop (bukan memblokir SQL).
 *
 * <p>Anti-rekursi: writer hanya menulis filesystem via {@link AuditLogFileService} (tanpa DB). Error
 * tulis digigit di worker agar tidak memicu SQL tambahan.
 */
@Service
public class DatabaseAuditService implements QueryExecutionListener {

  private static final Logger log = LoggerFactory.getLogger(DatabaseAuditService.class);

  private static final DateTimeFormatter TS =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

  private static final int MAX_SQL_CHARS = 4000;
  private static final int MAX_PARAM_CHARS = 500;
  private static final int QUEUE_CAPACITY = 10_000;

  /** Literal sensitif di SQL inline: password='...' → password=*** */
  private static final Pattern SQL_SENSITIVE_LITERAL =
      Pattern.compile(
          "(?i)\\b(password\\w*|passwd|pwd|secret\\w*|token\\w*|authorization|api[_-]?key|"
              + "refresh[_-]?token|access[_-]?token)\\s*=\\s*'[^']*'");

  private static final Pattern SQL_SENSITIVE_LITERAL_DQ =
      Pattern.compile(
          "(?i)\\b(password\\w*|passwd|pwd|secret\\w*|token\\w*|authorization|api[_-]?key|"
              + "refresh[_-]?token|access[_-]?token)\\s*=\\s*\"[^\"]*\"");

  private static final Pattern BCRYPT =
      Pattern.compile("\\$2[aby]?\\$\\d{2}\\$[./A-Za-z0-9]{53}");

  private static final Pattern SENSITIVE_SQL_HINT =
      Pattern.compile(
          "(?i)\\b(password\\w*|passwd|pwd|secret\\w*|token\\w*|authorization|api[_-]?key|"
              + "refresh[_-]?token|access[_-]?token|password_hash)\\b");

  private final AuditLogFileService auditLogFileService;
  private final LinkedBlockingQueue<String> queue = new LinkedBlockingQueue<>(QUEUE_CAPACITY);
  private final AtomicBoolean running = new AtomicBoolean(false);
  private Thread worker;

  public DatabaseAuditService(AuditLogFileService auditLogFileService) {
    this.auditLogFileService = auditLogFileService;
  }

  @PostConstruct
  void startWorker() {
    if (!running.compareAndSet(false, true)) {
      return;
    }
    worker =
        new Thread(this::drainLoop, "audit-database-writer");
    worker.setDaemon(true);
    worker.start();
  }

  @PreDestroy
  void stopWorker() {
    running.set(false);
    if (worker != null) {
      worker.interrupt();
      try {
        worker.join(TimeUnit.SECONDS.toMillis(2));
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }
    // Best-effort flush sisa antrian (tanpa memblokir lama)
    String leftover;
    int flushed = 0;
    while (flushed < 1000 && (leftover = queue.poll()) != null) {
      writeQuiet(leftover);
      flushed++;
    }
  }

  @Override
  public void beforeQuery(ExecutionInfo execInfo, List<QueryInfo> queryInfoList) {
    // no-op — catat setelah eksekusi agar params batch lengkap
  }

  @Override
  public void afterQuery(ExecutionInfo execInfo, List<QueryInfo> queryInfoList) {
    if (queryInfoList == null || queryInfoList.isEmpty()) {
      return;
    }
    // Tangkap user/IP di thread pemanggil (RequestContext / SecurityContext)
    String username = resolveUsername();
    String ip = resolveIp();
    String ts = LocalDateTime.now().format(TS);

    for (QueryInfo info : queryInfoList) {
      if (info == null || info.getQuery() == null || info.getQuery().isBlank()) {
        continue;
      }
      List<List<ParameterSetOperation>> paramSets = info.getParametersList();
      if (paramSets == null || paramSets.isEmpty()) {
        enqueueLine(ts, username, ip, info.getQuery(), List.of());
        continue;
      }
      for (List<ParameterSetOperation> ops : paramSets) {
        enqueueLine(ts, username, ip, info.getQuery(), extractParamValues(ops));
      }
    }
  }

  void enqueueLine(
      String ts, String username, String ip, String rawSql, List<Object> rawParams) {
    try {
      String sql = maskSql(compact(rawSql, MAX_SQL_CHARS));
      boolean sensitiveSql = SENSITIVE_SQL_HINT.matcher(rawSql).find();
      String params = formatParams(rawParams, sensitiveSql);
      String line =
          ts
              + " | user="
              + username
              + " | ip="
              + ip
              + " | sql="
              + sql
              + " | params="
              + params;
      if (!queue.offer(line)) {
        // Antrian penuh: jangan blokir JDBC; drop event terbaru
        log.warn("Antrian audit database penuh; satu event SQL di-drop");
      }
    } catch (Exception e) {
      // Jangan pernah gagalkan query karena audit
      log.debug("Gagal menyusun baris audit database: {}", e.toString());
    }
  }

  private void drainLoop() {
    while (running.get() || !queue.isEmpty()) {
      try {
        String line = queue.poll(500, TimeUnit.MILLISECONDS);
        if (line != null) {
          writeQuiet(line);
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        break;
      }
    }
  }

  private void writeQuiet(String line) {
    try {
      auditLogFileService.appendLine(AuditLogKind.DATABASE, line);
    } catch (Exception e) {
      // Anti-rekursi / stabilitas: jangan lempar ke layer JDBC / jangan tulis DB
      log.warn("Gagal menulis audit database ke file: {}", e.toString());
    }
  }

  static List<Object> extractParamValues(List<ParameterSetOperation> ops) {
    if (ops == null || ops.isEmpty()) {
      return List.of();
    }
    Map<Integer, Object> byIndex = new TreeMap<>();
    for (ParameterSetOperation op : ops) {
      if (op == null || op.getArgs() == null || op.getArgs().length == 0) {
        continue;
      }
      Object[] args = op.getArgs();
      if (!(args[0] instanceof Integer idx)) {
        continue;
      }
      // setNull(index[, sqlType]) → null; setX(index, value, ...) → value
      Object value = args.length >= 2 ? args[1] : null;
      if (op.getMethod() != null
          && "setNull".equals(op.getMethod().getName())) {
        value = null;
      }
      byIndex.put(idx, value);
    }
    return new ArrayList<>(byIndex.values());
  }

  private static String formatParams(List<Object> rawParams, boolean sensitiveSql) {
    if (rawParams == null || rawParams.isEmpty()) {
      return "[]";
    }
    StringBuilder sb = new StringBuilder("[");
    for (int i = 0; i < rawParams.size(); i++) {
      if (i > 0) {
        sb.append(", ");
      }
      sb.append(maskParam(rawParams.get(i), sensitiveSql));
    }
    sb.append(']');
    return sb.toString();
  }

  private static String maskParam(Object value, boolean sensitiveSql) {
    if (value == null) {
      return "null";
    }
    if (value instanceof byte[] bytes) {
      return sensitiveSql ? "***" : ("byte[" + bytes.length + "]");
    }
    // SQL menyentuh kolom sensitif → mask semua non-angka (termasuk password pendek)
    if (sensitiveSql && !(value instanceof Number) && !(value instanceof Boolean)) {
      return "***";
    }
    String s = compact(String.valueOf(value), MAX_PARAM_CHARS);
    s = InterfaceAuditService.maskSensitive(s);
    s = BCRYPT.matcher(s).replaceAll("***");
    return s;
  }

  static String maskSql(String sql) {
    if (sql == null || sql.isEmpty()) {
      return sql == null ? "" : sql;
    }
    String out = SQL_SENSITIVE_LITERAL.matcher(sql).replaceAll("$1=***");
    out = SQL_SENSITIVE_LITERAL_DQ.matcher(out).replaceAll("$1=***");
    out = InterfaceAuditService.maskSensitive(out);
    out = BCRYPT.matcher(out).replaceAll("***");
    return out;
  }

  private static String resolveUsername() {
    try {
      Authentication auth = SecurityContextHolder.getContext().getAuthentication();
      if (auth == null || !auth.isAuthenticated()) {
        return "-";
      }
      Object principal = auth.getPrincipal();
      if (principal instanceof AppUserDetails details) {
        String u = details.getUsername();
        return u == null || u.isBlank() ? "-" : compact(u, 64);
      }
      if (principal instanceof String s
          && !s.isBlank()
          && !"anonymousUser".equalsIgnoreCase(s)) {
        return compact(s, 64);
      }
      return "-";
    } catch (Exception e) {
      return "-";
    }
  }

  private static String resolveIp() {
    try {
      String ip = SecurityAuditService.resolveClientIp();
      if (ip == null || ip.isBlank()) {
        return "-";
      }
      return compact(ip, 64);
    } catch (Exception e) {
      return "-";
    }
  }

  private static String compact(String raw, int max) {
    if (raw == null) {
      return "";
    }
    String s = raw.replace('\n', ' ').replace('\r', ' ').trim();
    s = s.replace('|', '/');
    if (s.length() > max) {
      return s.substring(0, max);
    }
    return s;
  }
}
