package com.motokredit.collector.service;

import com.motokredit.access.MenuCodes;
import com.motokredit.access.service.MenuAccessService;
import com.motokredit.auth.domain.UserAccount;
import com.motokredit.collector.domain.CollectorFeedback;
import com.motokredit.collector.repo.CollectorFeedbackRepository;
import com.motokredit.collector.web.dto.CollectorSubmitterOption;
import com.motokredit.collector.web.dto.LaporanCollectorDetailItem;
import com.motokredit.collector.web.dto.LaporanCollectorDetailResponse;
import com.motokredit.collector.web.dto.LaporanCollectorListItem;
import com.motokredit.common.web.ApiException;
import com.motokredit.edge.EdgeFeatureGate;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LaporanCollectorService {

  private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");

  private final CollectorFeedbackRepository feedbackRepository;
  private final CollectorFeedbackStorage storage;
  private final MenuAccessService menuAccessService;
  private final EdgeFeatureGate edgeFeatureGate;
  private final LaporanCollectorExportWriter exportWriter;

  public LaporanCollectorService(
      CollectorFeedbackRepository feedbackRepository,
      CollectorFeedbackStorage storage,
      MenuAccessService menuAccessService,
      EdgeFeatureGate edgeFeatureGate,
      LaporanCollectorExportWriter exportWriter) {
    this.feedbackRepository = feedbackRepository;
    this.storage = storage;
    this.menuAccessService = menuAccessService;
    this.edgeFeatureGate = edgeFeatureGate;
    this.exportWriter = exportWriter;
  }

  @Transactional(readOnly = true)
  public List<LaporanCollectorListItem> list(
      UserAccount user, String q, LocalDate from, LocalDate to, Long submitterId) {
    requireAccess(user);
    return aggregate(filter(q, from, to, submitterId));
  }

  @Transactional(readOnly = true)
  public LaporanCollectorDetailResponse detail(UserAccount user, String cif) {
    requireAccess(user);
    List<CollectorFeedback> rows = feedbackRepository.findByCifOrderBySubmittedAtDesc(cif);
    if (rows.isEmpty()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Belum ada feedback Collector untuk CIF ini.");
    }
    List<LaporanCollectorDetailItem> items =
        rows.stream().map(LaporanCollectorService::toDetail).toList();
    return new LaporanCollectorDetailResponse(cif, rows.get(0).getDebtorNama(), items);
  }

  @Transactional(readOnly = true)
  public List<CollectorSubmitterOption> submitters(UserAccount user) {
    requireAccess(user);
    Map<Long, String> unique = new LinkedHashMap<>();
    for (CollectorFeedback row : feedbackRepository.findAllByOrderBySubmittedAtDesc()) {
      unique.putIfAbsent(row.getSubmitterUserId(), row.getSubmitterName());
    }
    List<CollectorSubmitterOption> out = new ArrayList<>();
    unique.forEach((id, name) -> out.add(new CollectorSubmitterOption(id, name)));
    out.sort(Comparator.comparing(CollectorSubmitterOption::name, String.CASE_INSENSITIVE_ORDER));
    return out;
  }

  @Transactional(readOnly = true)
  public byte[] exportExcel(
      UserAccount user, String q, LocalDate from, LocalDate to, Long submitterId) {
    requireAccess(user);
    return exportWriter.excelList(aggregate(filter(q, from, to, submitterId)));
  }

  @Transactional(readOnly = true)
  public byte[] exportPdfList(
      UserAccount user, String q, LocalDate from, LocalDate to, Long submitterId) {
    requireAccess(user);
    List<CollectorFeedback> matching = filter(q, from, to, submitterId);
    List<CollectorFeedback> all = feedbackRepository.findAllByOrderBySubmittedAtDesc();
    return exportWriter.pdfList(pdfRowsForMatchingCifs(matching, all));
  }

  @Transactional(readOnly = true)
  public byte[] exportPdfDetail(UserAccount user, String cif) {
    requireAccess(user);
    List<CollectorFeedback> rows = feedbackRepository.findByCifOrderBySubmittedAtDesc(cif);
    if (rows.isEmpty()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Belum ada feedback Collector untuk CIF ini.");
    }
    return exportWriter.pdfDetail(cif, rows.get(0).getDebtorNama(), rows);
  }

  @Transactional(readOnly = true)
  public byte[] foto(UserAccount user, long id) {
    requireAccess(user);
    CollectorFeedback row =
        feedbackRepository
            .findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Feedback tidak ditemukan."));
    if (row.getFotoPath() == null || row.getFotoPath().isBlank()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Feedback ini tidak punya foto.");
    }
    try {
      byte[] data = storage.read(row.getFotoPath());
      if (data == null || data.length == 0) {
        throw new ApiException(HttpStatus.NOT_FOUND, "Foto feedback tidak ditemukan.");
      }
      return data;
    } catch (IOException ex) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Foto feedback tidak bisa dibaca.");
    }
  }

  private List<CollectorFeedback> filter(String q, LocalDate from, LocalDate to, Long submitterId) {
    List<CollectorFeedback> rows = feedbackRepository.findAllByOrderBySubmittedAtDesc();
    String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
    Instant fromInst = from == null ? null : from.atStartOfDay(WIB).toInstant();
    Instant toInst = to == null ? null : to.plusDays(1).atStartOfDay(WIB).toInstant();
    List<CollectorFeedback> out = new ArrayList<>();
    for (CollectorFeedback row : rows) {
      if (submitterId != null && row.getSubmitterUserId() != submitterId) {
        continue;
      }
      if (fromInst != null && row.getSubmittedAt().isBefore(fromInst)) {
        continue;
      }
      if (toInst != null && !row.getSubmittedAt().isBefore(toInst)) {
        continue;
      }
      if (!needle.isEmpty()) {
        String hay =
            (nullToEmpty(row.getCif()) + " " + nullToEmpty(row.getDebtorNama())).toLowerCase(Locale.ROOT);
        if (!hay.contains(needle)) {
          continue;
        }
      }
      out.add(row);
    }
    return out;
  }

  /** PDF list: semua feedback CIF yang lolos filter list, bukan hanya baris yang match. */
  static List<CollectorFeedback> pdfRowsForMatchingCifs(
      List<CollectorFeedback> matching, List<CollectorFeedback> all) {
    if (matching == null || matching.isEmpty() || all == null || all.isEmpty()) {
      return List.of();
    }
    Set<String> cifs = new LinkedHashSet<>();
    for (CollectorFeedback row : matching) {
      if (row.getCif() != null && !row.getCif().isBlank()) {
        cifs.add(row.getCif());
      }
    }
    List<CollectorFeedback> out = new ArrayList<>();
    for (CollectorFeedback row : all) {
      if (row.getCif() != null && cifs.contains(row.getCif())) {
        out.add(row);
      }
    }
    out.sort(Comparator.comparing(CollectorFeedback::getSubmittedAt).reversed());
    return out;
  }

  private static List<LaporanCollectorListItem> aggregate(List<CollectorFeedback> rows) {
    Map<String, List<CollectorFeedback>> byCif = new LinkedHashMap<>();
    for (CollectorFeedback row : rows) {
      byCif.computeIfAbsent(row.getCif(), key -> new ArrayList<>()).add(row);
    }
    List<LaporanCollectorListItem> out = new ArrayList<>();
    for (List<CollectorFeedback> group : byCif.values()) {
      group.sort(Comparator.comparing(CollectorFeedback::getSubmittedAt).reversed());
      CollectorFeedback last = group.get(0);
      int telepon = 0;
      int kunjungan = 0;
      int sp = 0;
      for (CollectorFeedback row : group) {
        switch (row.getJenis()) {
          case CollectorFeedback.TELEPON -> telepon++;
          case CollectorFeedback.KUNJUNGAN -> kunjungan++;
          case CollectorFeedback.SP -> sp++;
          default -> {
            // ignore
          }
        }
      }
      out.add(
          new LaporanCollectorListItem(
              last.getCif(),
              last.getDebtorNama(),
              telepon,
              kunjungan,
              sp,
              last.getJenis(),
              last.getKeterangan(),
              last.getSubmittedAt(),
              last.getSubmitterName()));
    }
    out.sort(
        Comparator.comparing(LaporanCollectorListItem::lastSubmittedAt, Comparator.nullsLast(Comparator.naturalOrder()))
            .reversed());
    return out;
  }

  private static LaporanCollectorDetailItem toDetail(CollectorFeedback row) {
    return new LaporanCollectorDetailItem(
        row.getId(),
        row.getJenis(),
        row.getKeterangan(),
        row.getSubmittedAt(),
        row.getSubmitterName(),
        row.getFotoPath() != null && !row.getFotoPath().isBlank());
  }

  private void requireAccess(UserAccount user) {
    edgeFeatureGate.requireEdgeLicensed();
    menuAccessService.requireMenu(user, MenuCodes.LAPORAN_COLLECTOR);
  }

  private static String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
