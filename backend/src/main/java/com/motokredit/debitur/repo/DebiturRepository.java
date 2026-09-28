package com.motokredit.debitur.repo;

import com.motokredit.debitur.domain.Debitur;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DebiturRepository extends JpaRepository<Debitur, Long> {

  Optional<Debitur> findByNik(String nik);

  boolean existsByNik(String nik);

  Optional<Debitur> findByNikAndIdNot(String nik, Long id);

  List<Debitur> findAllByOrderByCreatedAtDesc();
}
