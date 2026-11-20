package com.xentrix.edge.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xentrix.edge.domain.EdgeCollectorFeedback;
import com.xentrix.edge.repo.EdgeCollectorFeedbackRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class EdgeCollectorFeedbackExportServiceTest {

  @Test
  void retainLatestHapusSyncedLamaKecualiLatest() {
    EdgeCollectorFeedbackRepository repository = mock(EdgeCollectorFeedbackRepository.class);
    EdgeCollectorFeedback lama = row(1L, "CIF1", Instant.parse("2026-01-01T00:00:00Z"), true);
    EdgeCollectorFeedback baru = row(2L, "CIF1", Instant.parse("2026-02-01T00:00:00Z"), true);
    when(repository.findAll()).thenReturn(List.of(lama, baru));
    EdgeCollectorFeedbackExportService service = new EdgeCollectorFeedbackExportService(repository);
    service.retainLatestPerCif();
    verify(repository).delete(lama);
    verify(repository, never()).delete(baru);
  }

  @Test
  void retainLatestTidakHapusYangBelumDiPull() {
    EdgeCollectorFeedbackRepository repository = mock(EdgeCollectorFeedbackRepository.class);
    EdgeCollectorFeedback lamaUnsynced = row(1L, "CIF1", Instant.parse("2026-01-01T00:00:00Z"), false);
    EdgeCollectorFeedback baru = row(2L, "CIF1", Instant.parse("2026-02-01T00:00:00Z"), true);
    when(repository.findAll()).thenReturn(List.of(lamaUnsynced, baru));
    EdgeCollectorFeedbackExportService service = new EdgeCollectorFeedbackExportService(repository);
    service.retainLatestPerCif();
    verify(repository, never()).delete(lamaUnsynced);
    verify(repository, never()).delete(baru);
  }

  private static EdgeCollectorFeedback row(long id, String cif, Instant at, boolean synced) {
    EdgeCollectorFeedback feedback = new EdgeCollectorFeedback();
    try {
      var field = EdgeCollectorFeedback.class.getDeclaredField("id");
      field.setAccessible(true);
      field.set(feedback, id);
    } catch (ReflectiveOperationException ex) {
      throw new IllegalStateException(ex);
    }
    feedback.setCif(cif);
    feedback.setSubmittedAt(at);
    feedback.setSynced(synced);
    return feedback;
  }
}
