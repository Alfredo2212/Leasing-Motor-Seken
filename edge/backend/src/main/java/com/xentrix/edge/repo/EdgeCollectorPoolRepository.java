package com.xentrix.edge.repo;

import com.xentrix.edge.domain.EdgeCollectorPool;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EdgeCollectorPoolRepository extends JpaRepository<EdgeCollectorPool, String> {

  List<EdgeCollectorPool> findAllByOrderByNamaAsc();
}
