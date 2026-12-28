package com.motokredit.scoring.repo;

import com.motokredit.scoring.domain.ScoringNomorCounter;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScoringNomorCounterRepository
    extends JpaRepository<ScoringNomorCounter, Integer> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select c from ScoringNomorCounter c where c.tahun = :tahun")
  Optional<ScoringNomorCounter> lockByTahun(@Param("tahun") int tahun);
}
