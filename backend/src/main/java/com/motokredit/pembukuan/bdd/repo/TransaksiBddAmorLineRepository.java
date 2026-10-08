package com.motokredit.pembukuan.bdd.repo;

import com.motokredit.pembukuan.bdd.domain.TransaksiBddAmorLine;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransaksiBddAmorLineRepository extends JpaRepository<TransaksiBddAmorLine, Long> {

  List<TransaksiBddAmorLine> findByTransaksiBddIdOrderByNoBulanAsc(Long transaksiBddId);

  List<TransaksiBddAmorLine> findByTransaksiBddIdInOrderByNoBulanAsc(
      Collection<Long> transaksiBddIds);

  List<TransaksiBddAmorLine> findByTglJatuhTempoAndStatusOrderByIdAsc(
      LocalDate tglJatuhTempo, String status);

  /** Sisa baris jadwal belum ter-post (untuk flip header → SELESAI setelah amor terakhir). */
  boolean existsByTransaksiBddIdAndStatus(Long transaksiBddId, String status);
}
