package com.motokredit.collector.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.motokredit.collector.domain.CollectorFeedback;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class LaporanCollectorPdfRowsTest {

  @Test
  void pdfListSemuaFeedbackCifYangLolosFilter() {
    CollectorFeedback a1 = row("CIF-A", 1L, "2026-01-01T00:00:00Z");
    CollectorFeedback a2 = row("CIF-A", 2L, "2026-03-01T00:00:00Z");
    CollectorFeedback b1 = row("CIF-B", 2L, "2026-02-01T00:00:00Z");
    List<CollectorFeedback> matching = List.of(a1);
    List<CollectorFeedback> all = List.of(a2, b1, a1);

    List<CollectorFeedback> pdf = LaporanCollectorService.pdfRowsForMatchingCifs(matching, all);

    assertEquals(List.of(a2, a1), pdf);
  }

  @Test
  void pdfListKosongJikaTidakAdaCifLolos() {
    CollectorFeedback other = row("CIF-B", 2L, "2026-02-01T00:00:00Z");
    assertEquals(List.of(), LaporanCollectorService.pdfRowsForMatchingCifs(List.of(), List.of(other)));
  }

  private static CollectorFeedback row(String cif, long submitterId, String submittedAt) {
    CollectorFeedback feedback = new CollectorFeedback();
    feedback.setCif(cif);
    feedback.setSubmitterUserId(submitterId);
    feedback.setSubmittedAt(Instant.parse(submittedAt));
    return feedback;
  }
}
