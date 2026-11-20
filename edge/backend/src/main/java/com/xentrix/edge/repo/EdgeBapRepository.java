package com.xentrix.edge.repo;

import com.xentrix.edge.domain.EdgeBap;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EdgeBapRepository extends JpaRepository<EdgeBap, Long> {

  List<EdgeBap> findByCoreUserIdOrderBySubmittedAtDesc(Long coreUserId);

  Optional<EdgeBap> findByIdAndCoreUserId(Long id, Long coreUserId);

  List<EdgeBap> findBySyncStatusInOrderBySubmittedAtAsc(Collection<String> statuses);
}
