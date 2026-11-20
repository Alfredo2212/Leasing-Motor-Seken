package com.motokredit.debitur.repo;

import com.motokredit.debitur.domain.Debitur;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DebiturRepository extends JpaRepository<Debitur, Long> {

  Optional<Debitur> findByNik(String nik);

  Optional<Debitur> findByCif(String cif);

  boolean existsByNik(String nik);

  Optional<Debitur> findByNikAndIdNot(String nik, Long id);

  List<Debitur> findAllByOrderByCreatedAtDesc();

  /**
   * Lookup untuk Module 3 (pilih nasabah). {@code aktifOnly=true} → hanya aktif.
   * q kosong → semua (terfilter aktif); cocok CIF / NIK / nama (contains, case-insensitive).
   */
  @Query("""
      SELECT d FROM Debitur d
      WHERE (:aktifOnly = false OR d.aktif = true)
        AND d.status = 'COMPLETE'
        AND (
          :qBlank = true
          OR LOWER(d.cif) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(d.nik) LIKE LOWER(CONCAT('%', :q, '%'))
          OR LOWER(d.namaLengkap) LIKE LOWER(CONCAT('%', :q, '%'))
        )
      ORDER BY d.namaLengkap ASC, d.cif ASC
      """)
  List<Debitur> lookup(
      @Param("q") String q,
      @Param("qBlank") boolean qBlank,
      @Param("aktifOnly") boolean aktifOnly);
}
