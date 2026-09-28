package com.motokredit.eod.repo;

import com.motokredit.eod.domain.EodRun;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EodRunRepository extends JpaRepository<EodRun, Long> {

  boolean existsByBusinessDateAndStatus(LocalDate businessDate, String status);

  Optional<EodRun> findFirstByOrderByStartedAtDesc();
}
