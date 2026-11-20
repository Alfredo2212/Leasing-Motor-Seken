package com.motokredit.otorisasi.repo;

import com.motokredit.otorisasi.domain.OtorisasiEdgeSync;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtorisasiEdgeSyncRepository extends JpaRepository<OtorisasiEdgeSync, Long> {

  List<OtorisasiEdgeSync> findByStateIn(Collection<String> states);

  boolean existsByRequestId(Long requestId);
}
