package com.xentrix.edge.repo;

import com.xentrix.edge.domain.EdgeBapFile;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EdgeBapFileRepository extends JpaRepository<EdgeBapFile, Long> {

  List<EdgeBapFile> findByBap_IdOrderByIdAsc(Long bapId);
}
