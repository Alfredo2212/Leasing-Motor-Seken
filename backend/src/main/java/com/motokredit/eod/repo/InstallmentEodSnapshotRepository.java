package com.motokredit.eod.repo;

import com.motokredit.eod.domain.InstallmentEodSnapshot;
import java.time.LocalDate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstallmentEodSnapshotRepository
    extends JpaRepository<InstallmentEodSnapshot, Long> {

  boolean existsByBusinessDate(LocalDate businessDate);
}
