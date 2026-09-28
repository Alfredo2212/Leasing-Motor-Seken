package com.motokredit.eod.repo;

import com.motokredit.eod.domain.AutoDebetAllocation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AutoDebetAllocationRepository extends JpaRepository<AutoDebetAllocation, Long> {

  List<AutoDebetAllocation> findByEodRunIdOrderByIdAsc(Long eodRunId);
}
