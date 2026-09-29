package com.motokredit.master.kredit.repo;

import com.motokredit.master.kredit.domain.MasterKreditJenisBiaya;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MasterKreditJenisBiayaRepository
    extends JpaRepository<MasterKreditJenisBiaya, Long> {

  List<MasterKreditJenisBiaya> findAllByOrderByNamaAsc();

  List<MasterKreditJenisBiaya> findByAktifTrueOrderByNamaAsc();

  @Query(
      "SELECT CASE WHEN COUNT(j) > 0 THEN true ELSE false END FROM MasterKreditJenisBiaya j "
          + "WHERE lower(trim(j.nama)) = lower(trim(:nama)) "
          + "AND (:excludeId IS NULL OR j.id <> :excludeId)")
  boolean existsByNamaIgnoreCase(
      @Param("nama") String nama, @Param("excludeId") Long excludeId);
}
