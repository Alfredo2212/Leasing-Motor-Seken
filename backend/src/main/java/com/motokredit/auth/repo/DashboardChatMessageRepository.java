package com.motokredit.auth.repo;

import com.motokredit.auth.domain.DashboardChatMessage;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DashboardChatMessageRepository extends JpaRepository<DashboardChatMessage, Long> {

  @Query(
      """
      SELECT m FROM DashboardChatMessage m
      WHERE m.deletedAt IS NULL
        AND m.createdAt >= :since
      ORDER BY m.createdAt ASC, m.id ASC
      """)
  List<DashboardChatMessage> findVisibleSince(@Param("since") Instant since);
}
