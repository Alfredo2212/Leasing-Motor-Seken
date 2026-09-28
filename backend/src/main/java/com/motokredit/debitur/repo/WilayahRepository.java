package com.motokredit.debitur.repo;

import com.motokredit.debitur.domain.Wilayah;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WilayahRepository extends JpaRepository<Wilayah, Long> {

  List<Wilayah> findByLevelAndAktifTrueOrderByNamaAsc(short level);

  List<Wilayah> findByParent_IdAndAktifTrueOrderByNamaAsc(Long parentId);
}
