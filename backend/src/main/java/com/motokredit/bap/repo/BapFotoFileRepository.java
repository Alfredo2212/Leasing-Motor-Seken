package com.motokredit.bap.repo;

import com.motokredit.bap.domain.BapFotoFile;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BapFotoFileRepository extends JpaRepository<BapFotoFile, Long> {

  List<BapFotoFile> findByBapIdOrderByFolderLabelAscIdAsc(Long bapId);

  @Query(
      """
      select f from BapFotoFile f, BapRecord b
      where f.bapId = b.id
        and b.submittedAt >= :from
        and f.hardOverride = false
      order by b.submittedAt desc, f.id desc
      """)
  List<BapFotoFile> findTrainCandidates(@Param("from") Instant from);
}
