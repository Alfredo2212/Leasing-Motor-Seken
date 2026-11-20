package com.xentrix.edge.repo;

import com.xentrix.edge.domain.EdgeAbsensi;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EdgeAbsensiRepository extends JpaRepository<EdgeAbsensi, Long> {

  Optional<EdgeAbsensi> findByCoreUserIdAndTanggal(Long coreUserId, LocalDate tanggal);

  List<EdgeAbsensi> findBySyncStatusInOrderByUpdatedAtAsc(List<String> statuses);
}
