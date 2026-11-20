package com.xentrix.edge.repo;

import com.xentrix.edge.domain.EdgeCollectorPantau;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EdgeCollectorPantauRepository extends JpaRepository<EdgeCollectorPantau, Long> {

  List<EdgeCollectorPantau> findByModeOrderByNamaAscNorekAsc(String mode);
}
