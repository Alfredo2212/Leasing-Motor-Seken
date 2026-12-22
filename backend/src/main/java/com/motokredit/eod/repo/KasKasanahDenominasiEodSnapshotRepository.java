package com.motokredit.eod.repo;

import com.motokredit.eod.domain.KasKasanahDenominasiEodSnapshot;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KasKasanahDenominasiEodSnapshotRepository
    extends JpaRepository<KasKasanahDenominasiEodSnapshot, Long> {

  List<KasKasanahDenominasiEodSnapshot> findByBusinessDateAndKodeCabangOrderByPecahanDesc(
      LocalDate businessDate, String kodeCabang);

  List<KasKasanahDenominasiEodSnapshot> findByBusinessDateAndKodeCabangInOrderByPecahanDesc(
      LocalDate businessDate, List<String> kodeCabang);

  boolean existsByBusinessDate(LocalDate businessDate);
}
