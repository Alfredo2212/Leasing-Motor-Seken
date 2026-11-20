package com.motokredit.bap.repo;

import com.motokredit.bap.domain.BapNomorCounter;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BapNomorCounterRepository extends JpaRepository<BapNomorCounter, Integer> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select c from BapNomorCounter c where c.tahun = :tahun")
  Optional<BapNomorCounter> lockByTahun(@Param("tahun") int tahun);
}
