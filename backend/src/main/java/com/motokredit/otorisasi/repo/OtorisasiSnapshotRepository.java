package com.motokredit.otorisasi.repo;

import com.motokredit.otorisasi.domain.OtorisasiSnapshot;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtorisasiSnapshotRepository extends JpaRepository<OtorisasiSnapshot, Long> {

  List<OtorisasiSnapshot> findByOtorisasiRequestIdOrderByCreatedAtAsc(Long otorisasiRequestId);
}
