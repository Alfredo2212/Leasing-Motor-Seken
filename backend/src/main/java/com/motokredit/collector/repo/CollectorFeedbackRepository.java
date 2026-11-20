package com.motokredit.collector.repo;

import com.motokredit.collector.domain.CollectorFeedback;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CollectorFeedbackRepository extends JpaRepository<CollectorFeedback, Long> {

  boolean existsByEdgeFeedbackId(long edgeFeedbackId);

  List<CollectorFeedback> findByCifOrderBySubmittedAtDesc(String cif);

  List<CollectorFeedback> findAllByOrderBySubmittedAtDesc();

  List<CollectorFeedback> findBySubmittedAtGreaterThanEqualAndSubmittedAtLessThanEqualOrderBySubmittedAtDesc(
      Instant from, Instant to);
}
