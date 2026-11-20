package com.xentrix.edge.repo;

import com.xentrix.edge.domain.EdgeCollectorFeedback;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EdgeCollectorFeedbackRepository extends JpaRepository<EdgeCollectorFeedback, Long> {

  List<EdgeCollectorFeedback> findBySyncedFalseOrderBySubmittedAtAsc();

  List<EdgeCollectorFeedback> findByCifOrderBySubmittedAtDesc(String cif);
}
