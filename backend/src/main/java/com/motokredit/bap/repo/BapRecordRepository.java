package com.motokredit.bap.repo;

import com.motokredit.bap.domain.BapRecord;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface BapRecordRepository
    extends JpaRepository<BapRecord, Long>, JpaSpecificationExecutor<BapRecord> {

  Optional<BapRecord> findByBapEdgeId(Long bapEdgeId);

  @Query("select distinct r.coreUserId from BapRecord r")
  List<Long> findDistinctSubmitterIds();

  List<BapRecord> findBySubmittedAtGreaterThanEqualAndSubmittedAtLessThanEqual(
      Instant from, Instant to);
}
