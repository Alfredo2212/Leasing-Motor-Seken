package com.xentrix.edge.repo;

import com.xentrix.edge.domain.EdgeOtorisasiPending;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EdgeOtorisasiPendingRepository extends JpaRepository<EdgeOtorisasiPending, Long> {

  List<EdgeOtorisasiPending> findByAssigneeUserIdAndLocalStatusInOrderByCreatedAtCoreAsc(
      long assigneeUserId, List<String> statuses);

  List<EdgeOtorisasiPending> findByLocalStatusOrderByDecidedAtAsc(String localStatus);
}
