package com.xentrix.edge.repo;

import com.xentrix.edge.domain.EdgeDenahTitik;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EdgeDenahTitikRepository extends JpaRepository<EdgeDenahTitik, Long> {

  Optional<EdgeDenahTitik> findByRef(String ref);

  List<EdgeDenahTitik> findByCifOrderByIdAsc(String cif);
}
